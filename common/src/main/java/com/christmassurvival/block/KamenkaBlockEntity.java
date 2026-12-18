package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.thermal.BanyaManager;
import com.christmassurvival.thermal.BanyaRoom;
import com.christmassurvival.thermal.BanyaRules;
import com.christmassurvival.thermal.RoomScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Banya stove. Burning fuel slowly heats the stones; hot stones turn splashed water into steam of strength 1..3
 * (each splash adds a level and cools the stones a little). Stones keep their heat for a while after the fire
 * dies, so a banya can still be steamed on the embers. A splash at full steam bursts out scalding; a splash of
 * honey makes sweet, healing honey steam.
 *
 * <p>The stove heats the room it stands in (see {@link RoomScan}): the air of a sealed room climbs toward the stones'
 * heat and holds the steam; open a door or break a wall and the heat and steam pour out within seconds. The client
 * runs the same scan to fill the room with visible steam, condensation dripping from the ceiling, and steam
 * streaming out of any gap.
 */
public class KamenkaBlockEntity extends BlockEntity {
    private static final int MAX_FUEL = 14400;
    public static final int STEAM_PER_SPLASH = 600;
    public static final int MAX_STEAM_LEVEL = 3;
    private static final int MAX_STEAM = STEAM_PER_SPLASH * MAX_STEAM_LEVEL;
    /** Stones must be at least this hot (0..100) to make steam. */
    public static final int STEAM_MIN_STONE_HEAT = 25;
    private static final int SPLASH_STONE_COST = 8;

    private int fuelTicks = 0;
    private int cleanFuelTicks = 0;
    private int steamTicks = 0;
    private int stoneHeat = 0;
    private int honeyTicks = 0;
    /** Air temperature of the room (°C). */
    private float roomC = BanyaRules.AMBIENT_C;
    /** Smoke in the room (a black banya: no chimney on the stove), and whether this firing was black. */
    private float smoke;
    private boolean blackFired;
    private boolean chimney;
    private int sentSmoke = -1;
    /** Client-side: where this stove's smoke goes, refreshed now and then. */
    public com.christmassurvival.thermal.ChimneyTrace.Result fxTrace;
    public long fxTraceTick = Long.MIN_VALUE / 2;
    public RoomScan.Result fxSmokeRoom;
    public long fxSmokeScanTick = Long.MIN_VALUE / 2;
    /** The last scan of the room (server), or null while the stove is cold. */
    @Nullable
    private RoomScan.Result room;
    /** The room as it was when last sealed: while it leaks, still "the banya" (the new fill spills outdoors). */
    @Nullable
    private RoomScan.Result lastSealed;
    /** Where the sealed room broke open, while it leaks. */
    @Nullable
    private RoomScan.Leak breach;
    private int sentSteamLevel = -1;
    private boolean sentHoney;
    private static final int SCAN_EVERY = 20;

    /** Set by the client entrypoints: the visible steam in the room (null on a dedicated server). */
    @Nullable
    public static BlockEntityTicker<KamenkaBlockEntity> clientTicker;
    /** Client-side state for {@link #clientTicker}: the last scan of the room and when it was made. */
    @Nullable
    public RoomScan.Result fxRoom;
    @Nullable
    public RoomScan.Result fxLastSealed;
    @Nullable
    public RoomScan.Leak fxBreach;
    public long fxScanTick = Long.MIN_VALUE / 2;
    public float fxCarry;

    public enum Splash { COLD, STONES_HEATING, STEAM, BURST }

    public KamenkaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KAMENKA.get(), pos, state);
    }

    public boolean isLit() {
        return fuelTicks > 0;
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public void extendFuelTicks(int bonus) {
        if (bonus > 0 && fuelTicks > 0 && fuelTicks < MAX_FUEL) {
            fuelTicks = Math.min(MAX_FUEL, fuelTicks + bonus);
            setChanged();
        }
    }

    public boolean isSteaming() {
        return steamTicks > 0;
    }

    public int stoneHeat() {
        return stoneHeat;
    }

    /** 0 when there is no steam, else 1..3. */
    public int steamLevel() {
        return steamTicks <= 0 ? 0 : Math.min(MAX_STEAM_LEVEL, (steamTicks + STEAM_PER_SPLASH - 1) / STEAM_PER_SPLASH);
    }

    public boolean hasHoneySteam() {
        return honeyTicks > 0 && steamTicks > 0;
    }

    /** Air temperature of the room around the stove (°C). */
    public float roomC() {
        return roomC;
    }

    /** The stove's room as last scanned (server side), or null while it is cold. */
    @Nullable
    public RoomScan.Result room() {
        return room;
    }

    /**
     * The cells that count as the banya: the room itself while sealed; while it leaks, the room as it last was sealed
     * (the new fill runs out of the door into the yard, and the yard is not the banya).
     */
    @Nullable
    public RoomScan.Result heatRoom() {
        if (room == null) return null;
        return room.sealed() || lastSealed == null ? room : lastSealed;
    }

    /** Whether the room holds its steam; a stove that has not scanned yet counts as sealed. */
    public RoomScan.Seal seal() {
        return room == null ? RoomScan.Seal.SEALED : room.seal;
    }

    /** Hot enough to soak a venik in the water pan on the stones. */
    public float smoke() {
        return smoke;
    }

    /** Fired with no chimney this time: the stones keep their heat longer and the aired-out steam bites harder. */
    public boolean blackFired() {
        return blackFired;
    }

    public boolean hasChimney() {
        return chimney;
    }

    public boolean canSoakVenik() {
        return stoneHeat >= STEAM_MIN_STONE_HEAT;
    }

    public boolean addFuel(int ticks) {
        return addFuel(ticks, false);
    }

    public boolean addFuel(int ticks, boolean seasoned) {
        if (fuelTicks >= MAX_FUEL) return false;
        fuelTicks = Math.min(MAX_FUEL, fuelTicks + ticks);
        if (seasoned) cleanFuelTicks = Math.min(MAX_FUEL, cleanFuelTicks + ticks);
        syncState();
        return true;
    }

    public Splash splash(boolean honey) {
        if (stoneHeat < STEAM_MIN_STONE_HEAT) {
            return fuelTicks > 0 ? Splash.STONES_HEATING : Splash.COLD;
        }
        boolean burst = steamTicks > MAX_STEAM - STEAM_PER_SPLASH / 2;
        steamTicks = Math.min(MAX_STEAM, steamTicks + STEAM_PER_SPLASH);
        stoneHeat = Math.max(0, stoneHeat - SPLASH_STONE_COST);
        if (honey) honeyTicks = steamTicks;
        syncState();
        if (level instanceof ServerLevel sl) {
            double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 1.1, z = worldPosition.getZ() + 0.5;
            if (burst) {
                sl.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 0.8f);
                sl.sendParticles(BanyaManager.steamParticle(), x, y + 0.3, z, 14, 1.2, 0.6, 1.2, 0.06);
                BanyaManager.scaldNearby(sl, worldPosition, 3.5, 18f);
            } else {
                sl.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.9f, 1.15f);
                sl.sendParticles(BanyaManager.steamParticle(), x, y, z, 5 + 2 * steamLevel(), 0.35, 0.25, 0.35, 0.03);
            }
            if (honey) {
                sl.sendParticles(ParticleTypes.FALLING_HONEY, x, y + 0.4, z, 8, 0.4, 0.2, 0.4, 0.0);
            }
        }
        return burst ? Splash.BURST : Splash.STEAM;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, KamenkaBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        long time = sl.getGameTime();
        boolean dirty = false;
        if (be.fuelTicks > 0) {
            be.fuelTicks--;
            boolean hotClean = be.cleanFuelTicks > 0;
            if (be.cleanFuelTicks > 0) be.cleanFuelTicks--;
            if (com.christmassurvival.season.ChristmasSeason.isHardMode() && time % 2L == 0L && be.fuelTicks > 0) be.fuelTicks--;
            dirty = true;
            if (time % (hotClean ? 6L : 8L) == 0L && be.stoneHeat < 100) be.stoneHeat++;
        } else if (be.stoneHeat > 0 && time % BanyaRules.stoneCoolTicks(be.blackFired) == 0L) {
            be.stoneHeat--;
            dirty = true;
        }
        if (be.stoneHeat == 0 && be.fuelTicks == 0) be.blackFired = false;
        boolean active = be.fuelTicks > 0 || be.stoneHeat > 0 || be.steamTicks > 0 || be.roomC > BanyaRules.AMBIENT_C + 0.5f
                || be.smoke > 0f;
        if (active) {
            if (be.room == null || (time + (pos.asLong() & 15L)) % SCAN_EVERY == 0L) be.rescan(sl, pos);
            BanyaManager.trackStove(sl, pos);
            if (time % 10L == 0L) {
                float target = BanyaRules.roomTargetC(be.stoneHeat, be.room.seal);
                be.roomC = BanyaRules.stepRoomC(be.roomC, target, be.room.seal, be.room.volume(), 0.5f);
                if (be.roomC < BanyaRules.AMBIENT_C + 0.5f && target <= BanyaRules.AMBIENT_C) be.roomC = BanyaRules.AMBIENT_C;
                // White or black: smoke goes up the chimney, or into the room
                boolean burning = be.fuelTicks > 0;
                if (burning && !be.chimney) be.blackFired = true;
                be.smoke = BanyaRules.stepSmoke(be.smoke, burning, be.chimney, be.room.seal, 0.5f, be.cleanFuelTicks > 0);
                dirty = true;
            }
        } else if (be.room != null) {
            be.room = null;
            be.lastSealed = null;
            be.breach = null;
            be.roomC = BanyaRules.AMBIENT_C;
            be.smoke = 0f;
            BanyaManager.untrackStove(sl, pos);
        }
        if (be.honeyTicks > 0) be.honeyTicks--;
        if (be.steamTicks > 0) {
            int drain = BanyaRules.steamDrainPerTick(be.seal());
            be.steamTicks = Math.max(0, be.steamTicks - drain);
            be.honeyTicks = Math.max(0, be.honeyTicks - (drain - 1));
            dirty = true;
            if (time % 6L == 0L) {
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                        1 + be.steamLevel() / 2, 0.25, 0.15, 0.25, 0.015);
            }
            if (time % 50L == 0L && sl.random.nextInt(3) == 0) {
                sl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.18f, 1.7f + sl.random.nextFloat() * 0.2f);
            }
        }
        if (be.fuelTicks > 0 && time % 40L == 0L && sl.random.nextInt(3) == 0) {
            sl.playSound(null, pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, 0.9f);
        }
        boolean shouldLit = be.fuelTicks > 0;
        boolean shouldSteam = be.steamTicks > 0;
        if (state.getValue(KamenkaBlock.LIT) != shouldLit || state.getValue(KamenkaBlock.STEAMING) != shouldSteam) {
            sl.setBlock(pos, state.setValue(KamenkaBlock.LIT, shouldLit).setValue(KamenkaBlock.STEAMING, shouldSteam), Block.UPDATE_ALL);
            dirty = true;
        }
        if (dirty) be.setChanged();
        be.syncSteamToClients(sl, state);
    }

    /** Rescans the room; when a sealed, hot room springs a leak, the people inside hear and are told about it. */
    private void rescan(ServerLevel sl, BlockPos pos) {
        RoomScan.Result before = room;
        room = BanyaRoom.scan(sl, pos);
        com.christmassurvival.thermal.ChimneyTrace.Result smoke = ChimneyBlock.traceStove(sl, pos);
        chimney = smoke.draught().good;
        if (fuelTicks > 0) ChimneyBlock.warm(sl, smoke);
        else if (stoneHeat >= 40) ChimneyBlock.warmAtLeast(sl, smoke, 1);
        if (room.sealed()) {
            lastSealed = room;
            breach = null;
        } else {
            breach = lastSealed != null ? RoomScan.breach(lastSealed, room) : null;
        }
        if (before != null && before.sealed() && !room.sealed()
                && (steamTicks > 0 || roomC >= BanyaRules.WARM_ROOM_C)) {
            BanyaManager.roomLeaked(sl, pos, before, room, breach);
        }
    }

    /** The client draws the room's steam itself, so it needs the steam level (only sent when it changes). */
    private void syncSteamToClients(ServerLevel sl, BlockState state) {
        int lvl = steamLevel();
        boolean honey = hasHoneySteam();
        int smokeStep = Math.round(smoke / 10f);
        if (lvl != sentSteamLevel || honey != sentHoney || smokeStep != sentSmoke) {
            sentSteamLevel = lvl;
            sentHoney = honey;
            sentSmoke = smokeStep;
            sl.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, KamenkaBlockEntity be) {
        if (clientTicker != null) clientTicker.tick(level, pos, state, be);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel sl) BanyaManager.untrackStove(sl, worldPosition);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("steamTicks", steamTicks);
        tag.putInt("honeyTicks", honeyTicks);
        tag.putInt("stoneHeat", stoneHeat);
        tag.putFloat("roomC", roomC);
        tag.putFloat("smoke", smoke);
        tag.putBoolean("blackFired", blackFired);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void syncState() {
        setChanged();
        if (level != null) {
            BlockState st = getBlockState();
            boolean shouldLit = fuelTicks > 0;
            boolean shouldSteam = steamTicks > 0;
            if (st.getBlock() instanceof KamenkaBlock
                    && (st.getValue(KamenkaBlock.LIT) != shouldLit || st.getValue(KamenkaBlock.STEAMING) != shouldSteam)) {
                level.setBlock(worldPosition, st.setValue(KamenkaBlock.LIT, shouldLit).setValue(KamenkaBlock.STEAMING, shouldSteam), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuelTicks", fuelTicks);
        tag.putInt("cleanFuelTicks", cleanFuelTicks);
        tag.putInt("steamTicks", steamTicks);
        tag.putInt("stoneHeat", stoneHeat);
        tag.putInt("honeyTicks", honeyTicks);
        tag.putFloat("roomC", roomC);
        tag.putFloat("smoke", smoke);
        tag.putBoolean("blackFired", blackFired);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuelTicks = tag.getInt("fuelTicks");
        cleanFuelTicks = tag.getInt("cleanFuelTicks");
        steamTicks = tag.getInt("steamTicks");
        stoneHeat = tag.getInt("stoneHeat");
        honeyTicks = tag.getInt("honeyTicks");
        roomC = tag.contains("roomC") ? tag.getFloat("roomC") : BanyaRules.AMBIENT_C;
        smoke = tag.getFloat("smoke");
        blackFired = tag.getBoolean("blackFired");
        // Worlds saved before stone heat existed: a burning stove has hot stones
        if (!tag.contains("stoneHeat") && fuelTicks > 0) stoneHeat = 100;
    }
}

package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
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
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks active bobber visuals and passive Tip-Up (Zherlitsa) strike state for an {@link IceHoleBlock}.
 */
public class IceHoleBlockEntity extends BlockEntity {
    // Active rod bobber visual state (synced to clients)
    private boolean bobberActive = false;
    private boolean winding;

    public boolean isWinding() { return winding; }

    /** Observers only need transitions. Never save reeling input into the world. */
    public void setWinding(boolean value) {
        if (value == winding) return;
        winding = value;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    private boolean bobberBiting = false;
    private long jigPulseTick = 0L;
    private @Nullable java.util.UUID activeAnglerUuid = null;

    // Passive Tip-Up (Zherlitsa) state
    private FishingBait tipUpBait = FishingBait.NONE;
    private boolean tipUpFlagUp = false;
    private int tipUpCountdown = 0;
    private int tipUpEscapeTicks = 0;

    public IceHoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ICE_HOLE.get(), pos, state);
    }

    public boolean isBobberActive() { return bobberActive; }
    public boolean isBobberBiting() { return bobberBiting; }
    public long getJigPulseTick() { return jigPulseTick; }
    public @Nullable java.util.UUID getActiveAnglerUuid() { return activeAnglerUuid; }

    public FishingBait getTipUpBait() { return tipUpBait; }
    public boolean isTipUpFlagUp() { return tipUpFlagUp; }

    public void setBobberState(boolean active, boolean biting, long jigTick, @Nullable java.util.UUID anglerUuid) {
        java.util.UUID nextAngler = active ? anglerUuid : null;
        if (this.bobberActive == active && this.bobberBiting == biting && this.jigPulseTick == jigTick
                && java.util.Objects.equals(this.activeAnglerUuid, nextAngler)) return;
        winding = false;
        this.bobberActive = active;
        this.bobberBiting = biting;
        this.jigPulseTick = jigTick;
        this.activeAnglerUuid = nextAngler;
        sync();
    }

    public void armTipUp(Level level, FishingBait bait) {
        this.tipUpBait = bait != null ? bait : FishingBait.NONE;
        this.tipUpFlagUp = false;
        this.tipUpEscapeTicks = 0;
        int depth = IceHoleBlock.measureWaterDepth(level, worldPosition);
        this.tipUpCountdown = IceFishingRules.computeTipUpStrikeTicks(this.tipUpBait, depth, level.random.nextDouble());
        sync();
    }

    public void setTipUpBait(Level level, FishingBait bait) {
        this.tipUpBait = bait != null ? bait : FishingBait.NONE;
        if (!this.tipUpFlagUp) {
            int depth = IceHoleBlock.measureWaterDepth(level, worldPosition);
            int next = IceFishingRules.computeTipUpStrikeTicks(this.tipUpBait, depth, level.random.nextDouble());
            this.tipUpCountdown = Math.min(this.tipUpCountdown > 0 ? this.tipUpCountdown : next, next);
        }
        sync();
    }

    public void clearTipUp() {
        this.tipUpBait = FishingBait.NONE;
        this.tipUpFlagUp = false;
        this.tipUpCountdown = 0;
        this.tipUpEscapeTicks = 0;
        sync();
    }

    public void consumeTipUpStrike(Level level) {
        this.tipUpBait = FishingBait.NONE;
        this.tipUpFlagUp = false;
        this.tipUpEscapeTicks = 0;
        int depth = IceHoleBlock.measureWaterDepth(level, worldPosition);
        this.tipUpCountdown = IceFishingRules.computeTipUpStrikeTicks(FishingBait.NONE, depth, level.random.nextDouble());
        sync();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IceHoleBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (!state.getValue(IceHoleBlock.HAS_TIPUP)) return;
        if (state.getValue(IceHoleBlock.SLUSH) >= 3) return;

        if (be.tipUpFlagUp) {
            be.tipUpEscapeTicks--;
            if (be.tipUpEscapeTicks % 18 == 0) {
                sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.92, pos.getZ() + 0.5,
                        3, 0.14, 0.04, 0.14, 0.02);
            }
            if (be.tipUpEscapeTicks <= 0) {
                // Fish stole the bait and slipped away
                be.tipUpFlagUp = false;
                be.tipUpBait = FishingBait.NONE;
                int depth = IceHoleBlock.measureWaterDepth(sl, pos);
                be.tipUpCountdown = IceFishingRules.computeTipUpStrikeTicks(FishingBait.NONE, depth, sl.random.nextDouble());
                sl.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.BLOCKS, 0.45f, 0.85f);
                be.sync();
            }
            return;
        }

        if (be.tipUpCountdown <= 0) {
            int depth = IceHoleBlock.measureWaterDepth(sl, pos);
            be.tipUpCountdown = IceFishingRules.computeTipUpStrikeTicks(be.tipUpBait, depth, sl.random.nextDouble());
        } else {
            be.tipUpCountdown--;
            if (be.tipUpCountdown <= 0) {
                be.tipUpFlagUp = true;
                be.tipUpEscapeTicks = 20 * 40; // 40s window to spot the red flag across the lake!
                sl.playSound(null, pos, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.9f, 1.55f);
                sl.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.BLOCKS, 0.75f, 1.05f);
                sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
                        10, 0.18, 0.06, 0.18, 0.05);
                be.sync();
            }
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState st = getBlockState();
            level.sendBlockUpdated(worldPosition, st, st, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("bobberActive", bobberActive);
        tag.putBoolean("bobberBiting", bobberBiting);
        tag.putLong("jigPulse", jigPulseTick);
        if (activeAnglerUuid != null) {
            tag.putUUID("activeAngler", activeAnglerUuid);
        }
        tag.putString("tipUpBait", tipUpBait.id());
        tag.putBoolean("tipUpFlagUp", tipUpFlagUp);
        tag.putInt("tipUpCountdown", tipUpCountdown);
        tag.putInt("tipUpEscape", tipUpEscapeTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        winding = tag.getBoolean("Winding");
        bobberActive = tag.getBoolean("bobberActive");
        bobberBiting = tag.getBoolean("bobberBiting");
        jigPulseTick = tag.getLong("jigPulse");
        activeAnglerUuid = tag.hasUUID("activeAngler") ? tag.getUUID("activeAngler") : null;
        tipUpBait = FishingBait.byId(tag.getString("tipUpBait"));
        tipUpFlagUp = tag.getBoolean("tipUpFlagUp");
        tipUpCountdown = tag.getInt("tipUpCountdown");
        tipUpEscapeTicks = tag.getInt("tipUpEscape");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        tag.putBoolean("Winding", winding);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}

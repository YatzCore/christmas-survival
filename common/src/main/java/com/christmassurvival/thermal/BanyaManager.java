package com.christmassurvival.thermal;

import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.KamenkaBlockEntity;
import com.christmassurvival.entity.SeatEntity;
import com.christmassurvival.network.SyncBanyaPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModParticles;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEffects;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs the banya for every player, all year and in every dimension (independent of the winter thermal system):
 * body heat from kamenka steam, the heat HUD (synced to the client), sweating, overheating, cooling off and the rewards for
 * each completed steam-and-cool round. Ticked every 10 server ticks.
 */
public final class BanyaManager {
    private static final int INTERVAL = 10;
    private static final float DT = INTERVAL / 20f;
    private static final Map<UUID, BanyaRules.State> STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, BanyaRules.Stage> LAST_STAGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_HURT = new ConcurrentHashMap<>();
    /** Last banya HUD state sent to each player, so only changes go over the network. */
    private static final Map<UUID, SyncBanyaPayload> LAST_SENT = new ConcurrentHashMap<>();
    /** Game tick of the last ice-hole-into-steam combo (used by the venik's bonus heal). */
    private static final Map<UUID, Long> LAST_CONTRAST = new ConcurrentHashMap<>();

    private BanyaManager() {}

    /** Stoves with a warm room, per dimension: the only places {@link #steamAt} has to look. */
    private static final Map<ResourceKey<Level>, Set<BlockPos>> STOVES = new ConcurrentHashMap<>();

    /**
     * The banya room a spot is in: the steam a body feels there (already thinned by any draught), the stove's
     * height, honey steam, the air temperature and whether the room is sealed. {@link #NONE} outside every room.
     */
    public record Steam(int level, int stoveY, boolean honey, float roomC, RoomScan.Seal seal, float smoke, boolean black) {
        public static final Steam NONE = new Steam(0, 0, false, BanyaRules.AMBIENT_C, RoomScan.Seal.SEALED, 0f, false);

        /** Steam, or air hot enough to count as being in the heat. */
        public boolean active() {
            return level > 0 || roomC >= BanyaRules.WARM_ROOM_C;
        }

        public boolean inRoom() {
            return this != NONE;
        }

        public float gain(boolean upperShelf, boolean towel) {
            if (!inRoom() || smoke >= BanyaRules.SMOKE_SPOILS) return 0f;   // nobody steams in smoke
            return BanyaRules.blackBanyaGain(BanyaRules.heatGainPerSecond(level, roomC, upperShelf, towel), black, smoke);
        }
    }

    public static void trackStove(ServerLevel level, BlockPos pos) {
        STOVES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    public static void untrackStove(ServerLevel level, BlockPos pos) {
        Set<BlockPos> set = STOVES.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    public static BanyaRules.State state(UUID id) {
        return STATES.computeIfAbsent(id, k -> new BanyaRules.State());
    }

    /**
     * The banya room {@code pos} is in (its cell or the one above, for someone standing on a slab or carpet): the
     * hottest one if rooms overlap, {@link Steam#NONE} outside every warm stove's room.
     */
    public static Steam steamAt(ServerLevel level, BlockPos pos) {
        Set<BlockPos> stoves = STOVES.get(level.dimension());
        if (stoves == null || stoves.isEmpty()) return Steam.NONE;
        Steam best = Steam.NONE;
        float bestGain = -1f;
        for (BlockPos stove : stoves) {
            if (Math.abs(stove.getX() - pos.getX()) > RoomScan.RADIUS + 1 || Math.abs(stove.getZ() - pos.getZ()) > RoomScan.RADIUS + 1
                    || Math.abs(stove.getY() - pos.getY()) > RoomScan.UP + 2) continue;
            if (!level.isLoaded(stove) || !(level.getBlockEntity(stove) instanceof KamenkaBlockEntity be)) continue;
            RoomScan.Result room = be.room(), heat = be.heatRoom();
            if (room == null || heat == null || !(heat.contains(pos.getX(), pos.getY(), pos.getZ())
                    || heat.contains(pos.getX(), pos.getY() + 1, pos.getZ()))) continue;
            Steam here = new Steam(BanyaRules.effectiveSteam(be.steamLevel(), room.seal), stove.getY(),
                    be.hasHoneySteam(), be.roomC(), room.seal, be.smoke(), be.blackFired());
            float gain = here.gain(false, false);
            if (gain > bestGain) {
                best = here;
                bestGain = gain;
            }
        }
        return best;
    }

    private static final Map<UUID, Long> LAST_COUGH = new ConcurrentHashMap<>();

    /** A smoke-filled black banya: you cough and your eyes sting until someone opens the door. */
    private static void smokeIn(ServerLevel level, ServerPlayer player, Steam steam, long now) {
        if (!steam.inRoom() || steam.smoke() < BanyaRules.SMOKE_SPOILS || player.getAbilities().instabuild) return;
        long last = LAST_COUGH.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
        if (now - last < 60L) return;
        LAST_COUGH.put(player.getUUID(), now);
        boolean choke = steam.smoke() >= BanyaRules.SMOKE_CHOKE;
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(choke
                ? "message.christmassurvival.banya_smoke_choke" : "message.christmassurvival.banya_smoke")
                .withStyle(net.minecraft.ChatFormatting.GRAY), true);
        if (choke) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, true, false));
            if (player.getHealth() > 4f) player.hurt(level.damageSources().generic(), 1f);
        }
    }

    /** Where a body is for the steam: the bench block for someone sitting on a polok, else their feet. */
    public static BlockPos bodyPos(LivingEntity entity) {
        return entity.getVehicle() instanceof SeatEntity seat ? seat.benchPos() : entity.blockPosition();
    }

    /** The banya steam particle (falls back to a vanilla cloud before registration). */
    public static ParticleOptions steamParticle() {
        return ModParticles.BANYA_STEAM != null ? ModParticles.BANYA_STEAM.get() : ParticleTypes.CLOUD;
    }

    public static boolean wearsTowel(LivingEntity entity) {
        return WearableQuery.wears(entity, ModWearables.BANYA_TOWEL);
    }

    public static void tick(MinecraftServer server) {
        long now = server.overworld() == null ? 0L : server.overworld().getGameTime();
        if (now % INTERVAL != 0L) return;
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator()) {
                    if (STATES.remove(player.getUUID()) != null) LAST_STAGE.remove(player.getUUID());
                    sync(player, SyncBanyaPayload.NONE);
                    continue;
                }
                tickPlayer(level, player, now);
            }
        }
    }

    private static void tickPlayer(ServerLevel level, ServerPlayer player, long now) {
        if (player.isDeadOrDying()) {
            STATES.remove(player.getUUID());
            LAST_STAGE.remove(player.getUUID());
            sync(player, SyncBanyaPayload.NONE);
            return;
        }
        BlockPos body = bodyPos(player);
        Steam steam = steamAt(level, body);
        SeatEntity seat = player.getVehicle() instanceof SeatEntity se ? se : null;
        boolean towel = wearsTowel(player);
        double height = seat != null ? seat.benchTop() : player.getY();
        boolean upperShelf = steam.inRoom() && height >= steam.stoveY() + 1.0;
        float gain = steam.gain(upperShelf, towel);
        smokeIn(level, player, steam, now);
        BanyaRules.State s = STATES.get(player.getUUID());
        if (s == null) {
            if (gain <= 0f) return;
            s = state(player.getUUID());
        }
        if (seat != null && gain > 0f) s.rested = true;
        BanyaRules.Cooling cool = cooling(level, player, body);
        int round = BanyaRules.step(s, gain, towel, cool, DT, now);
        BanyaRules.Stage stage = s.stage();

        if (gain > 0f && steam.black()) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.BLACK_BANYA_SURVIVED);
        }

        if (gain > 0f) {
            if (steam.honey() && steam.level() > 0) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.BANYA_HONEY);
                if (!player.hasEffect(MobEffects.REGENERATION)) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 0, true, true));
                }
            }
            if (towel && now % 40L == 0L) ThermalManager.applyWarmth(player, 0f, 0f, 30f);
        }
        if (stage.ordinal() >= BanyaRules.Stage.HOT.ordinal() && now % 20L == 0L) {
            level.sendParticles(ParticleTypes.FALLING_WATER, player.getX(), player.getEyeY() - 0.1, player.getZ(), 2, 0.22, 0.1, 0.22, 0.0);
        }
        if (stage.ordinal() >= BanyaRules.Stage.SCALDING.ordinal()) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0, true, false));
        }
        if (stage == BanyaRules.Stage.BURNING && !player.getAbilities().instabuild) {
            long last = LAST_HURT.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2);
            float dmg = BanyaRules.overheatDamage(player.getHealth());
            if (now - last >= 60L && dmg > 0f) {
                LAST_HURT.put(player.getUUID(), now);
                player.hurt(level.damageSources().hotFloor(), dmg);
            }
        }

        if (round > 0) {
            if (cool == BanyaRules.Cooling.ICE_HOLE) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.BANYA_PRORUB_COMBO);
            }
            rewardRound(level, player, round, s);
        } else {
            BanyaRules.Stage previous = LAST_STAGE.put(player.getUUID(), stage);
            if (previous != null && stage.ordinal() > previous.ordinal() && stage != BanyaRules.Stage.WARM) {
                player.displayClientMessage(stageMessage(stage), true);
            }
        }
        if (s.heat <= 0f && s.rounds == 0 && gain <= 0f) {
            STATES.remove(player.getUUID());
            LAST_STAGE.remove(player.getUUID());
            sync(player, SyncBanyaPayload.NONE);
            return;
        }
        int flags = (steam.honey() ? SyncBanyaPayload.HONEY : 0)
                | (towel ? SyncBanyaPayload.TOWEL : 0)
                | (seat != null ? SyncBanyaPayload.SEATED : 0)
                | (s.contrast ? SyncBanyaPayload.CONTRAST : 0)
                | (upperShelf ? SyncBanyaPayload.UPPER_SHELF : 0)
                | (s.tea ? SyncBanyaPayload.TEA : 0)
                | (s.rested ? SyncBanyaPayload.RESTED : 0)
                | (steam.inRoom() && steam.seal() != RoomScan.Seal.SEALED ? SyncBanyaPayload.LEAKY : 0);
        byte roomC = (byte) (steam.inRoom() ? Math.min(127, Math.round(steam.roomC())) : 0);
        sync(player, new SyncBanyaPayload(s.heat, (byte) steam.level(), (byte) s.rounds, flags, roomC));
    }

    private static void sync(ServerPlayer player, SyncBanyaPayload payload) {
        SyncBanyaPayload last = LAST_SENT.get(player.getUUID());
        if (payload.sameAs(last) || (last == null && payload == SyncBanyaPayload.NONE)) return;
        LAST_SENT.put(player.getUUID(), payload);
        Services.PLATFORM.sendToPlayer(player, payload);
    }

    private static BanyaRules.Cooling cooling(ServerLevel level, ServerPlayer player, BlockPos feet) {
        if (player.isInWater()) {
            return ProrubShape.isCrossProrub(level, player.blockPosition()) ? BanyaRules.Cooling.ICE_HOLE : BanyaRules.Cooling.WATER;
        }
        BlockState at = level.getBlockState(feet), below = level.getBlockState(feet.below());
        if (player.isInPowderSnow || at.is(Blocks.SNOW) || at.is(Blocks.POWDER_SNOW)
                || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.POWDER_SNOW) || below.is(Blocks.SNOW)) {
            return BanyaRules.Cooling.SNOW;
        }
        return BanyaRules.Cooling.AIR;
    }

    private static void rewardRound(ServerLevel level, ServerPlayer player, int round, BanyaRules.State s) {
        boolean contrast = s.contrast;
        float mult = BanyaRules.rewardMultiplier(s.contrast, s.rested, s.tea);
        com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.BANYA_ROUND_1);
        s.rested = false;
        s.tea = false;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Math.round(20 * 30 * mult), 0));
        if (round >= 2) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Math.round(20 * 120 * mult), 0));
        }
        if (round >= BanyaRules.MAX_ROUNDS) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.BANYA_LYOGKIY_PAR);
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, Math.round(20 * 180 * mult), 1));
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 10, 0));
            if (ModEffects.HARDENED != null) {
                player.addEffect(new MobEffectInstance(ModEffects.HARDENED.get(), Math.round(20 * 300 * mult), 0));
            }
            ThermalManager.applyWarmth(player, 100f, 40f, 100f);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY(0.7), player.getZ(), 16, 0.4, 0.5, 0.4, 0.05);
            player.displayClientMessage(Component.translatable("message.christmassurvival.banya_lyogkiy_par").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            player.sendSystemMessage(Component.translatable("message.christmassurvival.banya_lyogkiy_par").withStyle(ChatFormatting.GOLD));
        } else {
            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
            String key = contrast ? "message.christmassurvival.banya_round_contrast" : "message.christmassurvival.banya_round";
            player.displayClientMessage(Component.translatable(key, round, BanyaRules.MAX_ROUNDS).withStyle(ChatFormatting.AQUA), true);
        }
    }

    private static Component stageMessage(BanyaRules.Stage stage) {
        return switch (stage) {
            case HOT -> Component.translatable("message.christmassurvival.banya_hot").withStyle(ChatFormatting.GOLD);
            case SCALDING -> Component.translatable("message.christmassurvival.banya_scalding").withStyle(ChatFormatting.RED);
            case BURNING -> Component.translatable("message.christmassurvival.banya_burning").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
            default -> Component.empty();
        };
    }

    /**
     * A hot room just sprang a leak (a door opened, a wall or the roof broken): a whoosh of escaping steam at the gap
     * and a warning for everyone who was inside.
     */
    public static void roomLeaked(ServerLevel level, BlockPos stove, RoomScan.Result before, RoomScan.Result after,
                                  @Nullable RoomScan.Leak breach) {
        BlockPos at = stove;
        if (breach != null) {
            at = new BlockPos(breach.x(), breach.y(), breach.z());
        } else if (after.openings.length > 0) {
            long o = after.openings[0];
            at = new BlockPos(RoomScan.x(o), RoomScan.y(o), RoomScan.z(o));
        } else if (!after.leaks.isEmpty()) {
            RoomScan.Leak l = after.leaks.get(0);
            at = new BlockPos(l.x(), l.y(), l.z());
        }
        level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.55f);
        level.playSound(null, at, SoundEvents.BREEZE_IDLE_GROUND, SoundSource.BLOCKS, 0.5f, 0.7f);
        AABB box = new AABB(stove).inflate(RoomScan.RADIUS + 1, RoomScan.UP + 1, RoomScan.RADIUS + 1);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box, p -> !p.isSpectator())) {
            BlockPos body = bodyPos(player);
            if (before.contains(body.getX(), body.getY(), body.getZ()) || before.contains(body.getX(), body.getY() + 1, body.getZ())) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.banya_leak").withStyle(ChatFormatting.YELLOW), true);
            }
        }
    }

    /** A burst of over-poured steam: everyone close to the stove gets a blast of heat. */
    public static void scaldNearby(ServerLevel level, BlockPos pos, double radius, float heat) {
        AABB box = new AABB(pos).inflate(radius);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box, p -> !p.isSpectator())) {
            BanyaRules.addHeat(state(player.getUUID()), heat);
        }
    }

    /**
     * A tub of cold water over the head: in the banya it sheds heat at once and counts as a cold contrast;
     * anywhere it puts out fire and splashes.
     */
    public static void douse(ServerLevel level, ServerPlayer player) {
        long now = level.getGameTime();
        BanyaRules.State s = STATES.get(player.getUUID());
        boolean contrast = false;
        if (s != null) {
            contrast = BanyaRules.douse(s, now);
            if (contrast) markContrast(player, now);
        }
        player.clearFire();
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.9f, 1.1f);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.5f, 1.2f);
        level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getEyeY() + 0.3, player.getZ(), 30, 0.35, 0.2, 0.35, 0.2);
        level.sendParticles(ParticleTypes.FALLING_WATER, player.getX(), player.getEyeY() + 0.2, player.getZ(), 16, 0.3, 0.5, 0.3, 0.0);
        if (s != null && s.heat > 0f) {
            level.sendParticles(steamParticle(), player.getX(), player.getY(0.8), player.getZ(), 6, 0.3, 0.4, 0.3, 0.01);
        }
        String key = contrast ? "message.christmassurvival.banya_douse_contrast" : "message.christmassurvival.banya_douse";
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.AQUA), true);
    }

    /** Tea between rounds makes the next round's rewards stronger (once per round). */
    public static void onTea(ServerPlayer player) {
        BanyaRules.State s = STATES.get(player.getUUID());
        if (s == null || s.tea || s.rounds >= BanyaRules.MAX_ROUNDS || (s.rounds == 0 && s.heat <= 0f)) return;
        s.tea = true;
        player.displayClientMessage(Component.translatable("message.christmassurvival.banya_tea").withStyle(ChatFormatting.GOLD), true);
    }

    /** Heat from being whipped with a venik. */
    public static void addHeat(ServerPlayer player, float heat) {
        BanyaRules.addHeat(state(player.getUUID()), heat);
    }

    public static void markContrast(ServerPlayer player, long gameTime) {
        LAST_CONTRAST.put(player.getUUID(), gameTime);
    }

    /** Came into the steam straight from the ice hole within the last two minutes. */
    public static boolean hasContrast(@Nullable ServerPlayer player, long gameTime) {
        if (player == null) return false;
        Long t = LAST_CONTRAST.get(player.getUUID());
        return t != null && gameTime - t <= ProrubManager.BANYA_COMBO_WINDOW_TICKS;
    }

    public static void onLeave(ServerPlayer player) {
        UUID id = player.getUUID();
        STATES.remove(id);
        LAST_STAGE.remove(id);
        LAST_HURT.remove(id);
        LAST_CONTRAST.remove(id);
        LAST_SENT.remove(id);
    }

    /** Visits every warm sealed banya room in {@code level} (never leaks unsealed outdoor space). */
    public static void visitWarmRooms(ServerLevel level, @Nullable BlockPos near, int maxDistManhattan,
                                      PechRooms.RoomVisitor visitor) {
        Set<BlockPos> stoves = STOVES.get(level.dimension());
        if (stoves == null || stoves.isEmpty()) return;
        for (BlockPos stove : stoves) {
            if (near != null && stove.distManhattan(near) > maxDistManhattan) continue;
            if (!level.isLoaded(stove) || !(level.getBlockEntity(stove) instanceof KamenkaBlockEntity be)) continue;
            float c = be.roomC();
            if (Float.isNaN(c) || c <= 2.0f) continue;
            RoomScan.Result room = be.room(), heat = be.heatRoom();
            if (room == null) continue;
            RoomScan.Result enclosed = room.sealed() ? room : (heat != null && heat != room ? heat : null);
            if (enclosed != null) visitor.visit(stove, enclosed, c);
        }
    }

    public static void clear() {
        STOVES.clear();
        LAST_COUGH.clear();
        STATES.clear();
        LAST_STAGE.clear();
        LAST_HURT.clear();
        LAST_CONTRAST.clear();
        LAST_SENT.clear();
    }
}

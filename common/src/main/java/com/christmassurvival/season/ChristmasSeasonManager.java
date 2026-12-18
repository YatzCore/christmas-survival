package com.christmassurvival.season;

import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side driver for the 6-stage realistic meteorological winter weather cycle
 * (CLEAR -> LIGHT_SNOW <-> HEAVY_SNOW -> BLIZZARD -> BLIZZARD_EASING -> AFTER_BLIZZARD_CALM -> CLEAR),
 * coordinated with {@link WorldSnowEngine} for seamless horizon-wide snow & ice,
 * plus sky-exposed outdoor flame snuffing, icicle growth, blizzard chill, hearth warmth, and villager treats.
 */
public final class ChristmasSeasonManager {
    private static final Map<UUID, Long> LAST_HEARTH_WARMTH = new HashMap<>();
    private static final Map<UUID, Long> LAST_VILLAGER_TREAT = new HashMap<>();
    private static final Set<UUID> BLIZZARD_AMBUSHED_PLAYERS = new HashSet<>();
    private static int lastSyncedFrostBucket = -1;

    private ChristmasSeasonManager() {}

    public static void onServerTick(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (overworld == null) return;

        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        long gameTime = overworld.getGameTime();
        com.christmassurvival.lights.LightShowOverride.tickServer(server);
        MidnightChimesManager.tick(server);
        for (ServerLevel lvl : server.getAllLevels()) {
            com.christmassurvival.sports.SportsMatchManager.serverTick(lvl);
        }
        com.christmassurvival.thermal.BanyaManager.tick(server);
        com.christmassurvival.thermal.ThermometerManager.tick(server);
        com.christmassurvival.thermal.HeatMelt.tick(server);

        // Decrement forced sleigh timer if active
        int sleighTicks = ChristmasSeason.getServerForceSleighTicks();
        if (sleighTicks > 0) {
            sleighTicks--;
            ChristmasSeason.setServerForceSleighTicks(sleighTicks);
            if (sleighTicks == 0) {
                ChristmasSeason.syncToAll(server);
            }
        }

        ChristmasSeason.setHardMode(data.isHardMode());
        ChristmasSeason.setServerSpringThawed(data.isSpringThawed());
        boolean prelude = WinterPrelude.tick(server, overworld, data, overworld.getDayTime());
        if (!ChristmasSeason.isActive() || prelude || data.isSpringThawed()) {
            boolean syncedNow = false;
            if (ChristmasSeason.getServerPhase() != WinterWeatherPhase.CLEAR) {
                ChristmasSeason.setServerPhase(WinterWeatherPhase.CLEAR);
                ChristmasSeason.syncToAll(server);
                syncedNow = true;
            }
            // Still tick WorldSnowEngine so warm biomes smoothly thaw across full render distance!
            WorldSnowEngine.tickOverworldSnow(overworld, data, WinterWeatherPhase.CLEAR);
            int frostBucket = ChristmasSeason.computeLeafFrostBucket(data.getWorldSnowDepth());
            if (!syncedNow && frostBucket != lastSyncedFrostBucket) {
                lastSyncedFrostBucket = frostBucket;
                ChristmasSeason.syncToAll(server);
            }
            return;
        }

        WinterWeatherPhase phase = data.getWinterPhase();
        ChristmasSeason.setServerPhase(phase);

        // Dusk village tree huddle & traveling Winter Peddler visits
        List<ServerPlayer> overworldPlayers = overworld.players();
        if (!overworldPlayers.isEmpty()) {
            com.christmassurvival.world.VillageTreeRestoration.tickDuskHuddle(overworld, overworldPlayers, phase, gameTime);
            com.christmassurvival.world.WinterPeddlerSpawner.tick(overworld, overworldPlayers, phase, gameTime);
        }

        // Advance phase timer
        int remaining = data.getPhaseTicksRemaining() - 1;
        if (remaining <= 0) {
            transitionToNextPhase(server, overworld, data);
            phase = data.getWinterPhase();
        } else {
            data.setPhaseTicksRemaining(remaining);
            // Keep vanilla weather aligned & sync smooth phaseProgress during ramping/easing phases
            if (gameTime % 40L == 0L) {
                alignOverworldWeather(overworld, phase, remaining, data.getPhaseProgress());
                if (phase == WinterWeatherPhase.HEAVY_SNOW
                        || phase == WinterWeatherPhase.BLIZZARD
                        || phase == WinterWeatherPhase.BLIZZARD_EASING) {
                    ChristmasSeason.syncToAll(server);
                }
            }
        }

        // Seamless horizon-wide snow & shoreline ice sweep across FULL Render Distance (zero chunk squares!)
        WorldSnowEngine.tickOverworldSnow(overworld, data, phase);

        // Sync clients immediately whenever global snow depth crosses a leaf-frost visual threshold
        int frostBucket = ChristmasSeason.computeLeafFrostBucket(data.getWorldSnowDepth());
        if (frostBucket != lastSyncedFrostBucket) {
            lastSyncedFrostBucket = frostBucket;
            ChristmasSeason.syncToAll(server);
        }

        // Player-focused winter survival & cozy perks
        tickPlayers(overworld, phase, data.getPhaseProgress(), gameTime);
        com.christmassurvival.entity.wildlife.HearthSpiritManager.tick(overworld, gameTime);
    }

    /**
     * Local near-player chunk tick (called from {@link com.christmassurvival.mixin.ServerLevelMixin}):
     * Handles ONLY localized interactive phenomena (sky-exposed outdoor flame snuffing during blizzards
     * and 3D hanging icicle growth beneath snowy roof eaves).
     * Global snow & shoreline ice are handled across the FULL Render Distance by {@link WorldSnowEngine}
     * so Simulation Distance NEVER creates snow squares!
     */
    public static void onTickChunk(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Level.OVERWORLD) return;
        if (!ChristmasSeason.isSnowAndIceActive()) return;

        RandomSource rand = level.random;
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        WinterWeatherPhase phase = ChristmasSeason.getServerPhase();
        float progress = 0f;
        if (level.getServer() != null) {
            progress = NaughtyListSavedData.get(level.getServer()).getPhaseProgress();
        }

        switch (phase) {
            case LIGHT_SNOW -> {
                if (rand.nextInt(48) == 0) {
                    SnowIcePhysics.tryGrowIcicleUnderEave(level, minX + rand.nextInt(16), minZ + rand.nextInt(16));
                }
            }
            case HEAVY_SNOW -> {
                if (rand.nextInt(28) == 0) {
                    tryExtinguishExposedFlameAt(level, minX + rand.nextInt(16), minZ + rand.nextInt(16), phase, progress);
                }
                if (rand.nextInt(32) == 0) {
                    SnowIcePhysics.tryGrowIcicleUnderEave(level, minX + rand.nextInt(16), minZ + rand.nextInt(16));
                }
            }
            case BLIZZARD -> {
                if (rand.nextInt(12) == 0) {
                    tryExtinguishExposedFlameAt(level, minX + rand.nextInt(16), minZ + rand.nextInt(16), phase, progress);
                }
                if (rand.nextInt(22) == 0) {
                    SnowIcePhysics.tryGrowIcicleUnderEave(level, minX + rand.nextInt(16), minZ + rand.nextInt(16));
                }
            }
            case BLIZZARD_EASING -> {
                if (flameSnuffChance(phase, progress, false) > 0f && rand.nextInt(28) == 0) {
                    tryExtinguishExposedFlameAt(level, minX + rand.nextInt(16), minZ + rand.nextInt(16), phase, progress);
                }
                if (rand.nextInt(40) == 0) {
                    SnowIcePhysics.tryGrowIcicleUnderEave(level, minX + rand.nextInt(16), minZ + rand.nextInt(16));
                }
            }
            case AFTER_BLIZZARD_CALM -> {
                if (rand.nextInt(64) == 0) {
                    SnowIcePhysics.tryGrowIcicleUnderEave(level, minX + rand.nextInt(16), minZ + rand.nextInt(16));
                }
            }
            case CLEAR -> {
                // Crisp clear winter sky
            }
        }
    }

    /** Manually sets the active winter weather phase (for /christmas season weather <phase>). */
    public static void forceWeatherPhase(MinecraftServer server, WinterWeatherPhase targetPhase) {
        ServerLevel overworld = server.overworld();
        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        RandomSource rand = overworld.random;
        WinterPrelude.skip(data, overworld.getDayTime());

        int duration = switch (targetPhase) {
            case CLEAR -> 20 * 60 * (5 + rand.nextInt(4));
            case LIGHT_SNOW -> 20 * 60 * (6 + rand.nextInt(5));
            case HEAVY_SNOW -> 20 * 60 * (5 + rand.nextInt(4));
            case BLIZZARD -> 20 * 60 * (5 + rand.nextInt(4));
            case BLIZZARD_EASING -> 20 * 60 * 3;
            case AFTER_BLIZZARD_CALM -> 20 * 60 * 9;
        };

        applyPhaseTransition(server, overworld, data, targetPhase, duration);
    }

    /** Sets the global Overworld snow depth [0.0 .. 4.2] for /christmas season snow <depth>. */
    public static void setWorldSnowDepth(MinecraftServer server, float depth) {
        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        float before = data.getWorldSnowDepth();
        data.setWorldSnowDepth(depth);
        if (data.getWorldSnowDepth() < before) {
            // Snowing phases only ever add snow: settle every in-view chunk down to the new depth for one cycle
            WorldSnowEngine.requestSettleCycle();
        } else if (data.getWorldSnowDepth() > before) {
            // Clear/calm skies never add snow: grow every in-view chunk up to the new depth for one cycle
            WorldSnowEngine.requestGrowCycle();
        }
        lastSyncedFrostBucket = ChristmasSeason.computeLeafFrostBucket(data.getWorldSnowDepth());
        ChristmasSeason.syncToAll(server);
    }

    /** Sets every cold band to the given value for /christmas season cold <value>. */
    public static void setBandCold(MinecraftServer server, float cold) {
        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        float v = Math.max(0.0f, Math.min(ColdClimate.COLD_MAX, cold));
        java.util.Arrays.fill(data.getColdBands(), v);
        data.setDirty();
        WorldSnowEngine.requestGrowCycle();
    }

    /** Triggers the Maslenitsa Grand Spring Thaw: melts snow & pauses winter storms until resumed. */
    public static void triggerSpringThaw(MinecraftServer server) {
        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        data.setSpringThawed(true);
        ChristmasSeason.setServerSpringThawed(true);
        data.setWinterPhase(WinterWeatherPhase.CLEAR, 20 * 60 * 10);
        ChristmasSeason.setServerPhase(WinterWeatherPhase.CLEAR);
        setWorldSnowDepth(server, 0.0f);
        setBandCold(server, 0.0f);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.sendSystemMessage(Component.translatable("message.christmassurvival.spring_thaw_complete")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        }
    }

    /** Resumes the winter cycle after a Maslenitsa Spring Thaw. */
    public static void resumeWinterAfterThaw(MinecraftServer server) {
        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        data.setSpringThawed(false);
        ChristmasSeason.setServerSpringThawed(false);
        forceWeatherPhase(server, WinterWeatherPhase.LIGHT_SNOW);
    }

    /** Launches Santa's Sleigh moon flyover for ~90 seconds and syncs to all clients. */
    public static void triggerSleighFlyover(MinecraftServer server) {
        ChristmasSeason.setServerForceSleighTicks(20 * 90);
        ChristmasSeason.syncToAll(server);
        ServerLevel overworld = server.overworld();
        for (ServerPlayer sp : overworld.players()) {
            sp.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 0.55f, 1.45f);
            sp.displayClientMessage(Component.translatable("message.christmassurvival.sleigh_spotted").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        }
    }

    /** Seasonal leaf bonus drop hook (Chestnuts from Oak/Spruce, Festive Sapling from Spruce). */
    public static void onWinterLeavesBroken(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (player.getAbilities().instabuild) return;
        if (ChristmasSeason.isPerksActive() && state.is(Blocks.SPRUCE_LEAVES) && level.random.nextFloat() < 0.055f) {
            Block.popResource(level, pos, new ItemStack(ModItems.FESTIVE_SAPLING.get()));
        }
        if (ChristmasSeason.isSnowAndIceActive()
                && (state.is(Blocks.OAK_LEAVES) || state.is(Blocks.SPRUCE_LEAVES))
                && ModItems.CHESTNUT != null
                && level.random.nextFloat() < 0.04f) {
            Block.popResource(level, pos, new ItemStack(ModItems.CHESTNUT.get()));
        }
    }

    /**
     * Pure meteorological phase-transition selector (unit-testable!).
     * Guarantees realistic weather evolution:
     * - Blizzards NEVER jump out of CLEAR or LIGHT_SNOW; they always build through HEAVY_SNOW.
     * - HEAVY_SNOW may either escalate into BLIZZARD OR taper gently back to LIGHT_SNOW.
     * - BLIZZARD ALWAYS winds down through BLIZZARD_EASING into AFTER_BLIZZARD_CALM.
     */
    public static WinterWeatherPhase pickNextPhase(WinterWeatherPhase current, boolean blizzardDue,
                                                     boolean blizzardOverdue, float roll) {
        return switch (current) {
            case CLEAR -> WinterWeatherPhase.LIGHT_SNOW;
            case LIGHT_SNOW -> {
                float heavyChance = blizzardOverdue ? 0.85f : (blizzardDue ? 0.65f : 0.42f);
                yield roll < heavyChance ? WinterWeatherPhase.HEAVY_SNOW : WinterWeatherPhase.CLEAR;
            }
            case HEAVY_SNOW -> {
                float blizzardChance = blizzardOverdue ? 0.85f : (blizzardDue ? 0.58f : 0.22f);
                yield roll < blizzardChance ? WinterWeatherPhase.BLIZZARD : WinterWeatherPhase.LIGHT_SNOW;
            }
            case BLIZZARD -> WinterWeatherPhase.BLIZZARD_EASING;
            case BLIZZARD_EASING -> WinterWeatherPhase.AFTER_BLIZZARD_CALM;
            case AFTER_BLIZZARD_CALM -> WinterWeatherPhase.CLEAR;
        };
    }

    private static void transitionToNextPhase(MinecraftServer server, ServerLevel overworld, NaughtyListSavedData data) {
        WinterWeatherPhase current = data.getWinterPhase();
        RandomSource rand = overworld.random;
        long currentDay = overworld.getDayTime() / 24000L;
        int blizzardInterval = ModConfig.get().blizzardIntervalDays;
        if (ChristmasSeason.isHardMode()) blizzardInterval = Math.max(2, blizzardInterval - 1);   // blizzards come more often
        boolean blizzardDue = data.getLastBlizzardDay() < 0
                ? currentDay >= Math.max(1, blizzardInterval - 1)
                : (currentDay - data.getLastBlizzardDay()) >= blizzardInterval;
        boolean blizzardOverdue = data.getLastBlizzardDay() >= 0
                && (currentDay - data.getLastBlizzardDay()) > (blizzardInterval + 1);

        WinterWeatherPhase next = pickNextPhase(current, blizzardDue, blizzardOverdue, rand.nextFloat());
        // Blizzards switched off: heavy snow eases back instead of building into one
        if (next == WinterWeatherPhase.BLIZZARD && !ModConfig.get().blizzardsEnabled) next = WinterWeatherPhase.LIGHT_SNOW;
        int duration = switch (next) {
            case CLEAR -> 20 * 60 * (5 + rand.nextInt(5));             // 5-9 min crisp winter sky
            case LIGHT_SNOW -> 20 * 60 * (6 + rand.nextInt(5));        // 6-10 min frequent gentle snowfall
            case HEAVY_SNOW -> 20 * 60 * (5 + rand.nextInt(4));        // 5-8 min heavy snow (may build to blizzard or taper off)
            case BLIZZARD -> 20 * 60 * (5 + rand.nextInt(4));          // 5-8 min fierce blizzard
            case BLIZZARD_EASING -> 20 * 60 * (2 + rand.nextInt(2)) + 20 * 30; // 2.5-3.5 min gradual wind-down
            case AFTER_BLIZZARD_CALM -> 20 * 60 * (8 + rand.nextInt(3)); // 8-10 min serene clear stillness
        };

        applyPhaseTransition(server, overworld, data, next, duration);
    }

    private static void applyPhaseTransition(MinecraftServer server, ServerLevel overworld,
                                             NaughtyListSavedData data, WinterWeatherPhase next, int duration) {
        data.setWinterPhase(next, duration);
        ChristmasSeason.setServerPhase(next);
        if (next == WinterWeatherPhase.HEAVY_SNOW) {
            for (ServerPlayer sp : overworld.players()) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.heavy_snow_started")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        } else if (next == WinterWeatherPhase.BLIZZARD) {
            data.setLastBlizzardDay(overworld.getDayTime() / 24000L);
            BLIZZARD_AMBUSHED_PLAYERS.clear();
            MorozVisitManager.clearBlizzardRolls();
            for (ServerPlayer sp : overworld.players()) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.blizzard_started")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                sp.playNotifySound(ModSounds.BLIZZARD_GUST.get(), SoundSource.WEATHER, 0.65f, 0.92f);
            }
        } else if (next == WinterWeatherPhase.BLIZZARD_EASING) {
            for (ServerPlayer sp : overworld.players()) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.blizzard_easing")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC), true);
            }
        } else if (next == WinterWeatherPhase.AFTER_BLIZZARD_CALM) {
            for (ServerPlayer sp : overworld.players()) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.blizzard_ended_calm")
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC), true);
                sp.playNotifySound(ModSounds.WINTER_CALM_CHIME.get(), SoundSource.AMBIENT, 0.55f, 1.0f);
            }
        }
        alignOverworldWeather(overworld, next, duration, 0.0f);
        ChristmasSeason.syncToAll(server);
    }

    private static void alignOverworldWeather(ServerLevel overworld, WinterWeatherPhase phase,
                                              int remaining, float progress) {
        int dur = Math.max(600, remaining + 400);
        // Keep vanilla straight-down vertical snow curtains OFF so 100% of falling snow obeys our real 3D wind vector!
        if (overworld.isRaining() || overworld.isThundering()) {
            overworld.setWeatherParameters(dur, 0, false, false);
        }
    }

    // ==================== OUTDOOR FLAME SNUFFING (STRICTLY SKY-EXPOSED ONLY) ====================

    /**
     * Probability per 2-second sweep that an unsheltered outdoor open flame (fire, torch, candle, or uncovered campfire)
     * gets blown out during Heavy Snow, Blizzard, or early Blizzard Easing.
     */
    public static float flameSnuffChance(WinterWeatherPhase phase, float phaseProgress, boolean campfire) {
        if (phase == null) return 0f;
        float p = Math.max(0f, Math.min(1f, phaseProgress));
        return switch (phase) {
            case HEAVY_SNOW -> campfire ? 0.08f : 0.18f;
            case BLIZZARD -> campfire ? 0.32f : 0.55f;
            case BLIZZARD_EASING -> {
                if (p >= 0.65f) yield 0f;
                float ramp = 1f - p / 0.65f;
                yield ramp * (campfire ? 0.14f : 0.28f);
            }
            default -> 0f;
        };
    }

    /** True for open non-enclosed flames (fire, soul fire, torches, candles, and lit campfires). */
    public static boolean isExtinguishableOpenFlame(BlockState state) {
        return state.is(Blocks.FIRE)
                || state.is(Blocks.SOUL_FIRE)
                || (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT))
                || (state.getBlock() instanceof AbstractCandleBlock && state.getValue(AbstractCandleBlock.LIT))
                || state.is(Blocks.TORCH)
                || state.is(Blocks.WALL_TORCH)
                || state.is(Blocks.SOUL_TORCH)
                || state.is(Blocks.SOUL_WALL_TORCH);
    }

    /**
     * Extinguishes an unsheltered outdoor flame at {@code pos} if exposed to precipitation/sky; protected indoor,
     * slab-covered, and glass-roofed flames return {@code false} and stay lit.
     */
    public static boolean tryExtinguishExposedFlameBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (!isExtinguishableOpenFlame(state) || !com.christmassurvival.thermal.HeatSources.isWeatherExposed(level, pos)) {
            return false;
        }
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } else if (state.getBlock() instanceof CampfireBlock) {
            level.setBlock(pos, state.setValue(CampfireBlock.LIT, false), Block.UPDATE_ALL);
        } else if (state.getBlock() instanceof AbstractCandleBlock) {
            level.setBlock(pos, state.setValue(AbstractCandleBlock.LIT, false), Block.UPDATE_ALL);
        } else {
            level.destroyBlock(pos, true);
        }
        com.christmassurvival.thermal.HeatMelt.markChunkDirty(level, pos);
        playExtinguishEffect(level, pos);
        return true;
    }

    /**
     * Blows out sky-exposed open fires, campfires, candles, and torches during Heavy Snow and Blizzards.
     * Strictly checks {@link com.christmassurvival.thermal.HeatSources#isWeatherExposed} so covered lights stay safe!
     */
    private static void tryExtinguishExposedFlameAt(ServerLevel level, int x, int z,
                                                    WinterWeatherPhase phase, float phaseProgress) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
        Biome biome = level.getBiome(top).value();
        if (!biome.hasPrecipitation()) return;

        BlockPos[] candidates = {top, top.below(), top.above()};
        for (BlockPos pos : candidates) {
            BlockState state = level.getBlockState(pos);
            if (!isExtinguishableOpenFlame(state)) continue;
            if (phase == WinterWeatherPhase.HEAVY_SNOW && level.random.nextFloat() >= 0.45f) return;
            if (phase == WinterWeatherPhase.BLIZZARD_EASING && level.random.nextFloat() >= (1f - phaseProgress)) return;
            if (tryExtinguishExposedFlameBlock(level, pos, state)) return;
        }
    }

    private static void playExtinguishEffect(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.WEATHER, 0.45f, 1.3f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE,
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                6, 0.18, 0.2, 0.18, 0.03);
    }

    // ==================== BLIZZARD CHILL, NAUGHTY SNOWMEN, HEARTH WARMTH & VILLAGER TREATS ====================

    private static void tickPlayers(ServerLevel level, WinterWeatherPhase phase, float phaseProgress, long gameTime) {
        boolean blizzardChillActive = phase == WinterWeatherPhase.BLIZZARD
                || (phase == WinterWeatherPhase.BLIZZARD_EASING && phaseProgress < 0.40f);

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;

            // 0. Deep snow wading slowdown + walkable footpath compaction + freezing winter water chill
            SnowIcePhysics.applySnowWadingAndCompaction(level, player, gameTime);
            if (gameTime % 10L == 0L) {
                SnowIcePhysics.applyFreezingWaterChill(level, player);
                SnowIcePhysics.checkIciclesAbovePlayer(level, player);
            }
            if (gameTime % 100L == 0L) {
                if (phase == WinterWeatherPhase.BLIZZARD && level.canSeeSky(player.blockPosition())) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.SURVIVE_BLIZZARD);
                } else if (phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.CALM_AFTER_BLIZZARD);
                }
            }

            // 1. Custom Frost Creep & Hearth Glow (or fallback vanilla chill) + mob Ice Crystal freezing
            if (ModConfig.get().thermalSystemEnabled) {
                if (gameTime % 10L == 0L) {
                    com.christmassurvival.thermal.ThermalManager.tickPlayerThermal(level, player, phase, phaseProgress, gameTime);
                    com.christmassurvival.thermal.ThermalManager.tickNearbyMobs(level, player, phase, phaseProgress, gameTime);
                }
            } else if (blizzardChillActive && gameTime % 10L == 0L && !player.getAbilities().instabuild) {
                tickBlizzardChill(level, player, phase == WinterWeatherPhase.BLIZZARD_EASING);
            }
            if ((phase == WinterWeatherPhase.BLIZZARD || (phase == WinterWeatherPhase.BLIZZARD_EASING && phaseProgress < 0.40f))
                    && gameTime % 2L == 0L) {
                applyBlizzardWindToOutdoorEntities(level, player, phase, phaseProgress, gameTime);
            }

            // 2. Rare Evil Snowmen emerging during Blizzards for Naughty / War Criminal players, and Blizz-Wisps at night
            if (phase == WinterWeatherPhase.BLIZZARD && gameTime % 100L == 0L) {
                if (!player.getAbilities().instabuild) {
                    maybeSpawnBlizzardSnowmen(level, player);
                    MorozVisitManager.maybeTriggerBlizzardVisit(level, player);
                }
                maybeSpawnBlizzWisps(level, player);
            }

            // 3. Cozy Hearth & Christmas Light Warmth
            if (ChristmasSeason.isPerksActive() && gameTime % 40L == 0L) {
                tickCozyHearthWarmth(level, player, gameTime);
            }

            // 4. Friendly Villager Festive Treats for Nice / Saint players
            if (ChristmasSeason.isPerksActive() && gameTime % 200L == 0L) {
                tickVillagerHolidayTreats(level, player, gameTime);
            }
        }
    }

    /** Pushes sky-exposed dropped items, arrows/snowballs, and outdoor mobs along the live shifting blizzard vector! */
    private static void applyBlizzardWindToOutdoorEntities(ServerLevel level, ServerPlayer player,
                                                           WinterWeatherPhase phase, float progress, long gameTime) {
        float wind = phase.targetWind(progress);
        if (wind < 0.45f) return;

        double dirX = ChristmasSeason.windDirX(gameTime, wind);
        double dirZ = ChristmasSeason.windDirZ(gameTime, wind);
        double scale = (wind - 0.45f) / 0.55f;
        AABB area = player.getBoundingBox().inflate(22.0, 10.0, 22.0);

        // 1. Dropped items tumble & blow across the snow
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (!item.isInWater() && level.canSeeSky(item.blockPosition())) {
                item.push(dirX * 0.036 * scale, 0.006 * scale, dirZ * 0.036 * scale);
            }
        }
        // 2. Airborne arrows & snowballs visibly curve with the howling blizzard wind!
        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, area)) {
            if (!proj.onGround() && !proj.isInWater() && level.canSeeSky(proj.blockPosition())) {
                proj.setDeltaMovement(proj.getDeltaMovement().add(dirX * 0.042 * scale, 0.0, dirZ * 0.042 * scale));
            }
        }
        // 3. Outdoor mobs gently feel the gale too
        if (gameTime % 4L == 0L) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
                if (!mob.isInWater() && !mob.isNoGravity() && level.canSeeSky(mob.blockPosition().above())) {
                    mob.push(dirX * 0.022 * scale, 0.0, dirZ * 0.022 * scale);
                }
            }
        }
    }

    private static void tickBlizzardChill(ServerLevel level, ServerPlayer player, boolean easing) {
        BlockPos pos = player.blockPosition();
        if (!level.canSeeSky(pos.above())) return;
        if (!level.getBiome(pos).value().hasPrecipitation()) return;
        if (isNearHeatSource(level, pos, 5)) {
            player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 12));
            return;
        }

        int leatherPieces = 0;
        int totalArmor = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = player.getItemBySlot(slot);
            if (!piece.isEmpty()) {
                totalArmor++;
                if (piece.is(ItemTags.FREEZE_IMMUNE_WEARABLES)) {
                    leatherPieces++;
                }
            }
        }
        if (leatherPieces >= 2) return;

        int chill = (leatherPieces == 1 || totalArmor >= 3) ? 2 : 4;
        if (easing) chill = Math.max(1, chill / 2);
        int cap = ModConfig.get().frostDamageEnabled
                ? player.getTicksRequiredToFreeze() + 20 : player.getTicksRequiredToFreeze() - 1;
        if (player.getTicksFrozen() < cap) {
            player.setTicksFrozen(Math.min(cap, player.getTicksFrozen() + chill));
        }
    }

    private static void maybeSpawnBlizzardSnowmen(ServerLevel level, ServerPlayer player) {
        if (!ModConfig.get().karmaSystemEnabled || !ModConfig.get().enableEvilSnowmanRaids) return;
        if (BLIZZARD_AMBUSHED_PLAYERS.contains(player.getUUID())) return;
        BlockPos pos = player.blockPosition();
        if (!level.canSeeSky(pos.above())) return;
        if (!level.getBiome(pos).value().hasPrecipitation()) return;

        KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(player));
        if (!tier.isNaughty()) return;

        float chance = tier == KarmaTier.WAR_CRIMINAL ? 0.24f : 0.14f;
        if (level.random.nextFloat() >= chance) return;

        BLIZZARD_AMBUSHED_PLAYERS.add(player.getUUID());
        int count = tier == KarmaTier.WAR_CRIMINAL ? 2 : 1;
        RandomSource rand = level.random;
        for (int i = 0; i < count; i++) {
            double ang = rand.nextDouble() * Math.PI * 2.0;
            double dist = 14.0 + rand.nextDouble() * 8.0;
            int sx = pos.getX() + (int) Math.round(Math.cos(ang) * dist);
            int sz = pos.getZ() + (int) Math.round(Math.sin(ang) * dist);
            int sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
            BlockPos spawnPos = new BlockPos(sx, sy, sz);
            if (Math.abs(sy - pos.getY()) <= 8 && level.getBlockState(spawnPos).isAir()) {
                EvilSnowmanEntity snowman = ModEntities.EVIL_SNOWMAN.get().create(level);
                if (snowman != null) {
                    snowman.moveTo(sx + 0.5, sy, sz + 0.5, rand.nextFloat() * 360f, 0f);
                    snowman.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
                    snowman.setTarget(player);
                    level.addFreshEntity(snowman);
                }
            }
        }
        player.displayClientMessage(Component.translatable("message.christmassurvival.blizzard_snowmen")
                .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC), true);
    }

    private static void maybeSpawnBlizzWisps(ServerLevel level, ServerPlayer player) {
        if (ModEntities.BLIZZ_WISP == null) return;
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        BlockPos pos = player.blockPosition();
        if (!com.christmassurvival.entity.wildlife.BlizzWispRules.canSpawnAt(
                ChristmasSeason.getServerPhase(), !level.isDay(), true, ModConfig.get().blizzardsEnabled)) {
            return;
        }
        if (!level.getBiome(pos).value().hasPrecipitation()) return;
        if (level.random.nextFloat() >= 0.38f) return;

        int nearby = level.getEntitiesOfClass(com.christmassurvival.entity.wildlife.BlizzWispEntity.class,
                new AABB(pos).inflate(28.0)).size();
        if (nearby >= 2) return;

        RandomSource rand = level.random;
        for (int attempt = 0; attempt < 6; attempt++) {
            double ang = rand.nextDouble() * Math.PI * 2.0;
            double dist = 10.0 + rand.nextDouble() * 10.0;
            int sx = pos.getX() + (int) Math.round(Math.cos(ang) * dist);
            int sz = pos.getZ() + (int) Math.round(Math.sin(ang) * dist);
            int sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz) + 2;
            BlockPos spawnPos = new BlockPos(sx, sy, sz);
            if (Math.abs(sy - pos.getY()) <= 12
                    && level.canSeeSky(spawnPos)
                    && level.getBlockState(spawnPos).isAir()) {
                var wisp = ModEntities.BLIZZ_WISP.get().create(level);
                if (wisp != null) {
                    wisp.moveTo(sx + 0.5, sy, sz + 0.5, rand.nextFloat() * 360f, 0f);
                    wisp.markNaturalBlizzardSpawn();
                    wisp.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.EVENT, null);
                    level.addFreshEntity(wisp);
                    return;
                }
            }
        }
    }

    private static void tickCozyHearthWarmth(ServerLevel level, ServerPlayer player, long gameTime) {
        if (!isNearHeatSource(level, player.blockPosition(), 6)) return;

        boolean wasFrozen = player.getTicksFrozen() > 20;
        if (player.getTicksFrozen() > 0) {
            player.setTicksFrozen(0);
        }

        long last = LAST_HEARTH_WARMTH.getOrDefault(player.getUUID(), -9999L);
        if ((wasFrozen || player.getHealth() < player.getMaxHealth()) && (gameTime - last) >= 240L) {
            LAST_HEARTH_WARMTH.put(player.getUUID(), gameTime);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, true));
        }
    }

    public static boolean isNearHeatSource(Level level, BlockPos center, int radius) {
        int yRange = 3;
        int scan = Math.max(radius, 10);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -scan; dx <= scan; dx++) {
            for (int dz = -scan; dz <= scan; dz++) {
                boolean withinStandard = Math.abs(dx) <= radius && Math.abs(dz) <= radius;
                for (int dy = -yRange; dy <= yRange; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(cursor);
                    if (withinStandard && isActiveHeatSource(st)) return true;
                    if (!withinStandard && ModBlocks.PECH != null && st.is(ModBlocks.PECH.get())
                            && st.getValue(com.christmassurvival.block.PechBlock.LIT)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isActiveHeatSource(BlockState st) {
        boolean tagged = st.is(ModBlocks.HEAT_SOURCES)
                || st.getBlock() instanceof CampfireBlock
                || st.getBlock() instanceof AbstractFurnaceBlock;
        if (!tagged) return false;
        if (st.hasProperty(BlockStateProperties.LIT) && !st.getValue(BlockStateProperties.LIT)) {
            return false;
        }
        if (st.hasProperty(com.christmassurvival.block.LightPower.PROPERTY)
                && st.getValue(com.christmassurvival.block.LightPower.PROPERTY) == com.christmassurvival.block.LightPower.OFF) {
            return false;
        }
        return true;
    }

    private static void tickVillagerHolidayTreats(ServerLevel level, ServerPlayer player, long gameTime) {
        KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(player));
        if (!tier.isNice()) return;

        long last = LAST_VILLAGER_TREAT.getOrDefault(player.getUUID(), -99999L);
        if ((gameTime - last) < 6000L) return;

        if (tossVillagerTreat(level, player)) {
            LAST_VILLAGER_TREAT.put(player.getUUID(), gameTime);
        }
    }

    /** A nearby adult villager tosses {@code player} a treat. False if no villager is close enough. */
    public static boolean tossVillagerTreat(ServerLevel level, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(6.0, 3.0, 6.0);
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box, v -> !v.isBaby() && !v.isSleeping());
        if (villagers.isEmpty()) return false;

        Villager giver = villagers.get(level.random.nextInt(villagers.size()));

        float pick = level.random.nextFloat();
        ItemStack treat;
        if (pick < 0.35f) {
            treat = new ItemStack(ModItems.CANDY_CANE.get(), 1);
        } else if (pick < 0.55f && ModItems.CLEMENTINE != null) {
            treat = new ItemStack(ModItems.CLEMENTINE.get(), 2);
        } else if (pick < 0.72f && ModItems.SUGAR_COOKIE != null) {
            treat = new ItemStack(ModItems.SUGAR_COOKIE.get(), 2);
        } else if (pick < 0.85f && ModItems.GINGERBREAD_MAN != null) {
            treat = new ItemStack(ModItems.GINGERBREAD_MAN.get(), 1);
        } else {
            treat = new ItemStack(Items.COOKIE, 2);
        }

        Vec3 dir = player.position().add(0, 1.0, 0).subtract(giver.getEyePosition()).normalize().scale(0.28);
        ItemEntity dropped = new ItemEntity(level, giver.getX(), giver.getEyeY() - 0.2, giver.getZ(), treat);
        dropped.setDeltaMovement(dir.x, Math.max(0.18, dir.y + 0.14), dir.z);
        dropped.setDefaultPickUpDelay();
        level.addFreshEntity(dropped);

        level.playSound(null, giver.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.7f, 1.35f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                giver.getX(), giver.getEyeY() + 0.3, giver.getZ(),
                8, 0.35, 0.35, 0.35, 0.04);
        player.displayClientMessage(Component.translatable("message.christmassurvival.villager_treat")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC), true);
        return true;
    }
}

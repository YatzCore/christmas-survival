package com.christmassurvival.world;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.entity.WinterPeddlerEntity;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Periodically spawns traveling Winter Peddlers (Коробейники) near survival players
 * during Calm or Clear winter daylight, heralded by sleigh-bell chimes and a cozy toast.
 */
public final class WinterPeddlerSpawner {
    private static final long SPAWN_COOLDOWN_TICKS = 48_000L; // ~2 Minecraft days
    private static final Map<UUID, Long> LAST_VISIT = new HashMap<>();

    private WinterPeddlerSpawner() {}

    public static void tick(ServerLevel level, List<ServerPlayer> players, WinterWeatherPhase phase, long gameTime) {
        if (!ModConfig.get().winterPeddlerEnabled || ModEntities.WINTER_PEDDLER == null) return;
        if ((gameTime % 200L) != 60L) return;
        if (phase != WinterWeatherPhase.AFTER_BLIZZARD_CALM && phase != WinterWeatherPhase.CLEAR) return;

        long timeOfDay = level.getDayTime() % 24000L;
        if (timeOfDay < 1000L || timeOfDay > 11000L) return;

        for (ServerPlayer player : players) {
            if (player.isSpectator() || !player.isAlive()) continue;
            long last = LAST_VISIT.getOrDefault(player.getUUID(), -SPAWN_COOLDOWN_TICKS);
            if (gameTime - last < SPAWN_COOLDOWN_TICKS) continue;

            // Skip if a Winter Peddler is already nearby
            List<WinterPeddlerEntity> nearby = level.getEntitiesOfClass(
                    WinterPeddlerEntity.class,
                    player.getBoundingBox().inflate(64.0, 24.0, 64.0)
            );
            if (!nearby.isEmpty()) continue;

            // Gentle periodic chance so arrivals feel organic
            if (level.random.nextFloat() >= 0.08f) continue;

            WinterPeddlerEntity spawned = spawnNear(level, player.blockPosition(), player, false);
            if (spawned != null) {
                LAST_VISIT.put(player.getUUID(), gameTime);
            }
        }
    }

    /** Spawns a Winter Peddler on safe ground 14-26 blocks from {@code center} (or right nearby for commands). */
    @Nullable
    public static WinterPeddlerEntity spawnNear(ServerLevel level, BlockPos center, @Nullable ServerPlayer announceTo, boolean immediateNear) {
        if (ModEntities.WINTER_PEDDLER == null) return null;
        RandomSource rand = level.random;
        BlockPos spot = null;
        int minR = immediateNear ? 3 : 16;
        int maxR = immediateNear ? 8 : 28;

        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            int dist = minR + rand.nextInt(Math.max(1, maxR - minR + 1));
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos cand = new BlockPos(x, y, z);
            if (!level.getBlockState(cand.below()).getFluidState().isEmpty()) continue;
            if (!level.getBlockState(cand).isAir() && !level.getBlockState(cand).canBeReplaced()) continue;
            if (!level.getBlockState(cand.above()).isAir()) continue;
            spot = cand;
            break;
        }
        if (spot == null) {
            if (!immediateNear) return null;
            spot = center.above();
        }

        WinterPeddlerEntity peddler = ModEntities.WINTER_PEDDLER.get().create(level);
        if (peddler == null) return null;
        peddler.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, rand.nextFloat() * 360f, 0f);
        level.addFreshEntity(peddler);

        if (ModSounds.SLEIGH_BELLS != null) {
            level.playSound(null, spot, ModSounds.SLEIGH_BELLS.get(), SoundSource.NEUTRAL, 0.9f, 1.15f);
        }
        if (announceTo != null) {
            announceTo.displayClientMessage(
                    Component.translatable("message.christmassurvival.peddler_arrived")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC),
                    true
            );
        }
        return peddler;
    }

    public static void clearState() {
        LAST_VISIT.clear();
    }
}

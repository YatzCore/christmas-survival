package com.christmassurvival.world;

import com.mojang.datafixers.util.Pair;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.PlayerRespawnLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;

/**
 * A winter mod should not start you in a desert: when a new world's spawn lands in a hot biome (desert, savanna,
 * badlands, jungle), it is moved to the nearest land that is not hot.
 */
public final class SpawnBiomes {
    private SpawnBiomes() {}

    /** Biomes this warm or warmer are hot (jungles 0.95, deserts, savannas and badlands 2.0). */
    public static final float HOT_FROM = 0.95f;
    private static final int SEARCH_RADIUS = 6400, HORIZONTAL_STEP = 32, VERTICAL_STEP = 64;

    public static boolean isHot(float baseTemperature) {
        return baseTemperature >= HOT_FROM;
    }

    static boolean isHot(Holder<Biome> biome) {
        return isHot(biome.value().getBaseTemperature());
    }

    static boolean goodSpawn(Holder<Biome> biome) {
        return !isHot(biome) && !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER) && !biome.is(BiomeTags.IS_BEACH);
    }

    /** Called once, right after the game picks a new world's spawn. */
    public static void relocate(ServerLevel level, ServerLevelData data) {
        if (!ModConfig.get().avoidHotSpawnBiomes) return;
        BlockPos spawn = data.getSpawnPos();
        if (!isHot(level.getBiome(spawn))) return;
        Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(SpawnBiomes::goodSpawn, spawn,
                SEARCH_RADIUS, HORIZONTAL_STEP, VERTICAL_STEP);
        if (found == null) {
            ChristmasSurvival.LOGGER.info("Spawn is in a hot biome and no cooler land was found within {} blocks", SEARCH_RADIUS);
            return;
        }
        BlockPos target = found.getFirst();
        ChunkPos centre = new ChunkPos(target);
        // A proper standing spot (as the game itself looks for one), in the cooler biome, in rings round the find
        for (int r = 0; r <= 5; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos p = PlayerRespawnLogic.getSpawnPosInChunk(level, new ChunkPos(centre.x + dx, centre.z + dz));
                    if (p != null && goodSpawn(level.getBiome(p))) {
                        data.setSpawn(p, 0f);
                        ChristmasSurvival.LOGGER.info("Moved the world spawn out of a hot biome to {}", p);
                        return;
                    }
                }
            }
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getX(), target.getZ());
        BlockPos p = new BlockPos(target.getX(), y, target.getZ());
        data.setSpawn(p, 0f);
        ChristmasSurvival.LOGGER.info("Moved the world spawn out of a hot biome to {}", p);
    }
}

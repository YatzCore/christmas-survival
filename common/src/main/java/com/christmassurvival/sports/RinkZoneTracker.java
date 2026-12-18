package com.christmassurvival.sports;

import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active frozen-lake sports zones (Hockey Goals and Curling Houses) so snowfall
 * does not bury active rinks, and provides ice resurfacing sweeps.
 */
public final class RinkZoneTracker {

    public static final int GOAL_PROTECT_RADIUS = 24;
    public static final int CURLING_PROTECT_RADIUS = 18;
    public static final int DEFAULT_RESURFACE_RADIUS = 24;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> GOALS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Set<BlockPos>> HOUSES = new ConcurrentHashMap<>();

    private RinkZoneTracker() {}

    public static void registerGoal(Level level, BlockPos pos) {
        if (level == null || pos == null) return;
        GOALS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    public static void unregisterGoal(Level level, BlockPos pos) {
        if (level == null || pos == null) return;
        Set<BlockPos> set = GOALS.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    public static void registerCurlingHouse(Level level, BlockPos pos) {
        if (level == null || pos == null) return;
        HOUSES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    public static void unregisterCurlingHouse(Level level, BlockPos pos) {
        if (level == null || pos == null) return;
        Set<BlockPos> set = HOUSES.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    /** Clears all cached zones (intended for unit tests and level reset). */
    public static void clearAll() {
        GOALS.clear();
        HOUSES.clear();
    }

    /** Pure horizontal distance check used by snow accumulation and unit tests. */
    public static boolean isWithinRadiusSq(int x, int z, int cx, int cz, int radius) {
        if (radius < 0) return false;
        long dx = (long) x - cx;
        long dz = (long) z - cz;
        return dx * dx + dz * dz <= (long) radius * radius;
    }

    /** Pure protection check against collections of goals (r=24) and curling houses (r=18). */
    public static boolean isProtectedColumn(int x, int z, Collection<BlockPos> goals, Collection<BlockPos> houses) {
        if (goals != null) {
            for (BlockPos goal : goals) {
                if (isWithinRadiusSq(x, z, goal.getX(), goal.getZ(), GOAL_PROTECT_RADIUS)) {
                    return true;
                }
            }
        }
        if (houses != null) {
            for (BlockPos house : houses) {
                if (isWithinRadiusSq(x, z, house.getX(), house.getZ(), CURLING_PROTECT_RADIUS)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Returns true if an ice column at {@code pos} lies inside an active Hockey Goal or Curling House rink zone. */
    public static boolean isProtectedRinkIce(Level level, BlockPos pos) {
        if (level == null || pos == null) return false;
        ResourceKey<Level> dim = level.dimension();

        Set<BlockPos> goals = GOALS.get(dim);
        if (goals != null && !goals.isEmpty()) {
            Iterator<BlockPos> it = goals.iterator();
            while (it.hasNext()) {
                BlockPos g = it.next();
                if (level.isLoaded(g) && !level.getBlockState(g).is(ModBlocks.HOCKEY_GOAL.get())) {
                    it.remove();
                    continue;
                }
                if (Math.abs(pos.getY() - g.getY()) <= 6
                        && isWithinRadiusSq(pos.getX(), pos.getZ(), g.getX(), g.getZ(), GOAL_PROTECT_RADIUS)) {
                    return true;
                }
            }
        }

        Set<BlockPos> houses = HOUSES.get(dim);
        if (houses != null && !houses.isEmpty()) {
            Iterator<BlockPos> it = houses.iterator();
            while (it.hasNext()) {
                BlockPos h = it.next();
                if (level.isLoaded(h) && !level.getBlockState(h).is(ModBlocks.CURLING_HOUSE.get())) {
                    it.remove();
                    continue;
                }
                if (Math.abs(pos.getY() - h.getY()) <= 6
                        && isWithinRadiusSq(pos.getX(), pos.getZ(), h.getX(), h.getZ(), CURLING_PROTECT_RADIUS)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Sweeps snow layers off ice blocks within a circular radius around {@code center}.
     *
     * @return number of snow-covered ice tiles cleared
     */
    public static int resurfaceIce(ServerLevel level, BlockPos center, int radius) {
        return resurfaceArea(level, center, radius, true);
    }

    /**
     * Sweeps snow layers off ice blocks within a square {@code (2 * halfExtent + 1)} region around {@code center}.
     *
     * @return number of snow-covered ice tiles cleared
     */
    public static int resurfaceSquare(ServerLevel level, BlockPos center, int halfExtent) {
        return resurfaceArea(level, center, halfExtent, false);
    }

    private static int resurfaceArea(ServerLevel level, BlockPos center, int extent, boolean circular) {
        if (level == null || center == null || extent < 0) return 0;
        int cleared = 0;
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        BlockParticleOption snowDust = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SNOW.defaultBlockState());

        for (int dx = -extent; dx <= extent; dx++) {
            for (int dz = -extent; dz <= extent; dz++) {
                if (circular && dx * dx + dz * dz > extent * extent) continue;
                for (int dy = 4; dy >= -3; dy--) {
                    int x = cx + dx;
                    int y = cy + dy;
                    int z = cz + dz;
                    cursor.set(x, y, z);
                    BlockState here = level.getBlockState(cursor);
                    if (!here.is(Blocks.SNOW)) continue;
                    below.set(x, y - 1, z);
                    BlockState belowState = level.getBlockState(below);
                    if (!isIceState(belowState)) continue;

                    level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 3);
                    cleared++;
                    if ((cleared & 3) == 1 || !circular) {
                        level.sendParticles(snowDust, x + 0.5, y + 0.15, z + 0.5, 2, 0.2, 0.1, 0.2, 0.02);
                    }
                    break;
                }
            }
        }

        if (cleared > 0) {
            level.playSound(null, center, SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.85f, 1.15f);
        }
        return cleared;
    }

    public static boolean isIceState(BlockState st) {
        if (st == null) return false;
        return st.is(BlockTags.ICE)
                || st.is(Blocks.ICE)
                || st.is(Blocks.PACKED_ICE)
                || st.is(Blocks.BLUE_ICE)
                || st.getBlock() instanceof ThinIceBlock
                || st.getBlock() instanceof LakeIceBlock;
    }
}

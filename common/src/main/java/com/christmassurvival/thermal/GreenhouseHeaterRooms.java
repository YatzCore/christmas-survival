package com.christmassurvival.thermal;

import com.christmassurvival.block.GreenhouseHeaterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks active Conservatory Heaters so sealed greenhouses share gentle spring warmth cleanly
 * across the entire enclosed room without needing oversized Pech stoves or noisy campfires.
 */
public final class GreenhouseHeaterRooms {
    private static final Map<ResourceKey<Level>, Set<BlockPos>> HEATERS = new ConcurrentHashMap<>();

    private GreenhouseHeaterRooms() {}

    public static void track(ServerLevel level, BlockPos pos) {
        HEATERS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    public static void untrack(ServerLevel level, BlockPos pos) {
        Set<BlockPos> set = HEATERS.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    /** Sealed greenhouse air temperature from any nearby Conservatory Heater, or NaN if outside. */
    public static float roomCAt(ServerLevel level, BlockPos pos) {
        Set<BlockPos> set = HEATERS.get(level.dimension());
        if (set == null || set.isEmpty()) return Float.NaN;
        float best = Float.NaN;
        for (BlockPos h : set) {
            if (!level.isLoaded(h) || h.distManhattan(pos) > 36) continue;
            if (level.getBlockEntity(h) instanceof GreenhouseHeaterBlockEntity be && be.inside(pos)) {
                float c = be.roomC();
                if (!Float.isNaN(c) && (Float.isNaN(best) || c > best)) {
                    best = c;
                }
            }
        }
        return best;
    }

    public static void clear() {
        HEATERS.clear();
    }
}

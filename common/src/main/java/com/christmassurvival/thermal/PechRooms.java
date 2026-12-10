package com.christmassurvival.thermal;

import com.christmassurvival.block.PechBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** The houses warmed by Russian stoves: a spot inside one counts as being by the fire. */
public final class PechRooms {
    private PechRooms() {}

    private static final Map<ResourceKey<Level>, Set<BlockPos>> STOVES = new ConcurrentHashMap<>();

    public static void track(ServerLevel level, BlockPos controller) {
        STOVES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(controller.immutable());
    }

    public static void untrack(ServerLevel level, BlockPos controller) {
        Set<BlockPos> set = STOVES.get(level.dimension());
        if (set != null) set.remove(controller);
    }

    /** Whether this spot (feet or head) is inside a warm stove-heated room. */
    public static boolean warmAt(ServerLevel level, BlockPos pos) {
        Set<BlockPos> stoves = STOVES.get(level.dimension());
        if (stoves == null || stoves.isEmpty()) return false;
        for (BlockPos s : stoves) {
            if (!level.isLoaded(s) || s.distManhattan(pos) > 48) continue;
            if (level.getBlockEntity(s) instanceof PechBlockEntity be && be.warms(pos)) return true;
        }
        return false;
    }

    /** The temperature of the stove-heated house this spot is in (warm or not), or NaN outside every one. */
    public static float roomCAt(ServerLevel level, BlockPos pos) {
        Set<BlockPos> stoves = STOVES.get(level.dimension());
        if (stoves == null || stoves.isEmpty()) return Float.NaN;
        float best = Float.NaN;
        for (BlockPos s : stoves) {
            if (!level.isLoaded(s) || s.distManhattan(pos) > 48) continue;
            if (level.getBlockEntity(s) instanceof PechBlockEntity be && be.inside(pos)) {
                float c = be.roomC();
                if (Float.isNaN(best) || c > best) best = c;
            }
        }
        return best;
    }

    public static void clear() {
        STOVES.clear();
    }
}

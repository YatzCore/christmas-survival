package com.christmassurvival.thermal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evaluates and briefly caches sealed glass-roofed Winter Greenhouses using {@link RoomScan}.
 */
public final class GreenhouseManager {
    private record Cached(boolean valid, long expiresTick) {}
    private static final Map<Long, Cached> CACHE = new ConcurrentHashMap<>();

    private GreenhouseManager() {}

    public static boolean isInGreenhouse(ServerLevel level, BlockPos pos) {
        long key = pos.asLong();
        long now = level.getGameTime();
        Cached cached = CACHE.get(key);
        if (cached != null && now < cached.expiresTick()) {
            return cached.valid();
        }
        boolean valid = evaluate(level, pos);
        if (CACHE.size() > 4096) CACHE.clear();
        CACHE.put(key, new Cached(valid, now + 80L));
        return valid;
    }

    private static boolean evaluate(ServerLevel level, BlockPos pos) {
        float tempC = AirTemperature.at(level, pos).c();
        if (tempC < GreenhouseRules.MIN_WARMTH_C) return false;

        RoomScan.Result room = RoomScan.scan(pos.getX(), pos.getY(), pos.getZ(), new RoomScan.Cells() {
            @Override
            public boolean loaded(int x, int y, int z) {
                return level.isLoaded(new BlockPos(x, y, z));
            }

            @Override
            public boolean conducts(int x, int y, int z) {
                BlockPos p = new BlockPos(x, y, z);
                BlockState st = level.getBlockState(p);
                if (st.isAir() || st.is(BlockTags.CROPS) || st.is(BlockTags.SAPLINGS) || st.is(BlockTags.LEAVES)) {
                    return true;
                }
                if (st.hasProperty(BlockStateProperties.OPEN) && st.getValue(BlockStateProperties.OPEN)) {
                    return true;
                }
                return st.getCollisionShape(level, p).isEmpty();
            }
        });
        if (!room.sealed()) return false;

        int glassCount = 0;
        int totalCeiling = room.ceiling.length;
        for (long packed : room.ceiling) {
            BlockPos roof = new BlockPos(RoomScan.x(packed), RoomScan.y(packed) + 1, RoomScan.z(packed));
            if (isGreenhouseGlass(level.getBlockState(roof))) {
                glassCount++;
            }
        }
        return GreenhouseRules.isGreenhouseValid(room.seal, glassCount, totalCeiling, tempC);
    }

    public static boolean isGreenhouseGlass(BlockState st) {
        return st.is(Blocks.GLASS)
                || st.is(Blocks.TINTED_GLASS)
                || st.getBlock() instanceof TransparentBlock
                || st.getBlock() instanceof StainedGlassBlock
                || st.getBlock() instanceof IronBarsBlock;
    }

    public static void clear() {
        CACHE.clear();
    }
}

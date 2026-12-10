package com.christmassurvival.worldgen;

import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/**
 * Where a festive fir can stand at world generation without looking wrong: its boughs are a smooth cone wider
 * than one block, so the ground under the whole cone must be level and firm, and nothing (spruce leaves, a
 * hillside, a fence) may poke through it at any height.
 */
public final class FirFit {
    private FirFit() {}

    /** Blocks out from the trunk the boughs reach at the bottom (the model's lowest whorl, rounded). */
    public static int footprint(TreeStage stage) {
        return Math.max(1, Math.round(stage.getCanopyRadius() + 0.3f));
    }

    /** Bough reach at this height: full at the bottom, narrowing to the trunk at the top. */
    static int reachAt(TreeStage stage, int dy) {
        int r = footprint(stage);
        int h = stage.getHeightBlocks();
        return Math.max(0, (int) Math.ceil(r * (1.0 - (double) dy / h) - 0.15));
    }

    /**
     * True if a tree of this stage can stand with its trunk at {@code base}: level firm ground under the whole
     * cone, open air through it, not in water. {@code writable} limits where it may reach (a chunk being made).
     */
    public static boolean fits(WorldGenLevel level, BlockPos base, TreeStage stage, Predicate<BlockPos> writable) {
        int h = stage.getHeightBlocks();
        if (base.getY() + h >= level.getMaxBuildHeight()) return false;
        int r = footprint(stage);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > (r + 0.5) * (r + 0.5)) continue;
                BlockPos col = base.offset(dx, 0, dz);
                if (!writable.test(col)) return false;
                // Level, firm ground right under every bit of the cone (no ledges, no slopes, no water)
                BlockPos ground = col.below();
                BlockState g = level.getBlockState(ground);
                if (!g.isFaceSturdy(level, ground, Direction.UP) || !g.getFluidState().isEmpty()
                        || g.is(BlockTags.LEAVES) || g.is(BlockTags.LOGS) || g.is(BlockTags.ICE)) return false;
                if (dx == 0 && dz == 0 && !g.is(BlockTags.DIRT) && !g.is(Blocks.SNOW_BLOCK)
                        && !g.is(BlockTags.SAND) && !g.is(Blocks.GRAVEL)) return false;
                int dist = Math.max(Math.abs(dx), Math.abs(dz));
                for (int dy = 0; dy <= h; dy++) {
                    if (dist > reachAt(stage, dy)) continue; // the cone is narrower up here
                    if (!isOpen(level.getBlockState(col.above(dy)), dy)) return false;
                }
            }
        }
        return true;
    }

    /** Air, a thin snow cover at ground level, or soft plants that will be cleared away. */
    private static boolean isOpen(BlockState st, int dy) {
        if (st.isAir()) return true;
        if (!st.getFluidState().isEmpty()) return false;
        if (st.is(Blocks.SNOW)) return dy == 0 && st.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) <= 2;
        return dy <= 1 && st.canBeReplaced() && !st.is(BlockTags.LEAVES);
    }

    /** Places the tree (after {@link #fits}): clears plants out of the cone, keeps thin snow, unlit. */
    public static void place(WorldGenLevel level, BlockPos base, TreeStage stage, boolean lit, int flags) {
        int r = footprint(stage);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(p);
                    if (!st.isAir() && !st.is(Blocks.SNOW) && st.canBeReplaced() && st.getFluidState().isEmpty()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                    }
                }
            }
        }
        level.setBlock(base, ModBlocks.CHRISTMAS_TREE.get().defaultBlockState().setValue(ChristmasTreeBlock.LIT, lit), flags);
        for (int i = 1; i < stage.getHeightBlocks(); i++) {
            level.setBlock(base.above(i), ModBlocks.CHRISTMAS_TREE_PART.get().defaultBlockState()
                    .setValue(ChristmasTreePartBlock.OFFSET, i).setValue(ChristmasTreePartBlock.LIT, lit), flags);
        }
    }

    /** True if another festive fir stands within {@code radius} blocks (same level, give or take a few). */
    public static boolean crowded(WorldGenLevel level, BlockPos base, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -3; dy <= 3; dy++) {
                    if (level.getBlockState(base.offset(dx, dy, dz)).is(ModBlocks.CHRISTMAS_TREE.get())) return true;
                }
            }
        }
        return false;
    }

    static final int FLAGS = Block.UPDATE_CLIENTS;
}

package com.christmassurvival.vehicle;

import com.christmassurvival.block.ThinIceBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What the runners slide on: proportional friction μ, constant friction c, and runner grip (per tick). */
public enum Surface {
    // (viscous mu per speed, constant c, grip). Mostly constant friction plus air drag, so a sled glides
    // (sled feel rework 2026-12-04).
    BLUE_ICE(0.0003, 0.0004, 0.06),
    ICE(0.0005, 0.0008, 0.10),
    SNOW(0.003, 0.004, 0.35),
    POWDER(0.02, 0.012, 0.45),
    SOIL(0.03, 0.02, 0.6),
    HARD(0.05, 0.03, 0.6),
    WATER(0.30, 0.05, 0.6);

    private final double mu, c, grip;

    Surface(double mu, double c, double grip) {
        this.mu = mu;
        this.c = c;
        this.grip = grip;
    }

    public double mu() { return mu; }

    public double c() { return c; }

    /** Fraction of the slip angle the runners take out of the velocity each tick. */
    public double grip() { return grip; }

    public boolean isSnowy() { return this == SNOW || this == POWDER; }

    /**
     * The surface of {@code support} as covered by {@code above}: a thin snow layer (1 layer has no collision, so
     * the sled is carried by the block under it) still makes the ride snow.
     */
    public static Surface of(BlockState support, BlockState above) {
        return above.getBlock() instanceof SnowLayerBlock ? of(above) : of(support);
    }

    public static Surface of(BlockState state) {
        if (state.getFluidState().is(FluidTags.WATER) || net.minecraft.world.level.material.Fluids.WATER.isSame(state.getFluidState().getType())) return WATER;
        if (state.is(Blocks.BLUE_ICE)) return BLUE_ICE;
        if (state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.FROSTED_ICE)
                || isIceBlockClass(state.getBlock().getClass())) return ICE;
        if (state.getBlock() instanceof SnowLayerBlock) {
            return state.getValue(SnowLayerBlock.LAYERS) >= 6 ? POWDER : SNOW;
        }
        if (state.is(Blocks.POWDER_SNOW)) return POWDER;
        if (state.is(Blocks.SNOW_BLOCK) || state.getBlock() instanceof com.christmassurvival.block.SnowloggedBlock) return SNOW;
        if (state.hasProperty(BlockStateProperties.SNOWY) && state.getValue(BlockStateProperties.SNOWY)) return SNOW;
        if (state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || Soils.SET.contains(state.getBlock())) return SOIL;
        return HARD;
    }

    /** Pure class check so unit tests can verify custom ice blocks without instantiating registry blocks. */
    public static boolean isIceBlockClass(Class<?> blockClass) {
        return ThinIceBlock.class.isAssignableFrom(blockClass)
                || com.christmassurvival.block.LakeIceBlock.class.isAssignableFrom(blockClass)
                || com.christmassurvival.block.GorkaIceBlock.class.isAssignableFrom(blockClass)
                || com.christmassurvival.block.GorkaIceSlabBlock.class.isAssignableFrom(blockClass)
                || com.christmassurvival.block.GorkaIceStairsBlock.class.isAssignableFrom(blockClass);
    }

    /**
     * Vanilla soils named outright (tags cover modded ones, but are unbound before data loads). A holder class, so
     * the friction constants above stay usable without the block registry being bootstrapped.
     */
    private static final class Soils {
        static final java.util.Set<net.minecraft.world.level.block.Block> SET = java.util.Set.of(
                Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.MYCELIUM, Blocks.ROOTED_DIRT,
                Blocks.MUD, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.DIRT_PATH, Blocks.FARMLAND, Blocks.CLAY);
    }
}

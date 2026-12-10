package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Thick, naturally frozen lake ice. Behaves like vanilla ice (melts, slippery) and is in the
 * {@code minecraft:ice} block tag so ice-aware code treats it as ice.
 */
public class LakeIceBlock extends IceBlock {
    public static final MapCodec<LakeIceBlock> CODEC = simpleCodec(LakeIceBlock::new);

    public LakeIceBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends IceBlock> codec() {
        return CODEC;
    }

    /** Lake Ice, Thin Ice and vanilla Ice read as one frozen surface: no internal faces (grid lines) between them. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.getBlock() instanceof ThinIceBlock || adjacentState.is(Blocks.ICE)
                || super.skipRendering(state, adjacentState, side);
    }
}

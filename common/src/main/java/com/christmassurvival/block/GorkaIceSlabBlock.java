package com.christmassurvival.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

public class GorkaIceSlabBlock extends SlabBlock {
    public GorkaIceSlabBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.getBlock() instanceof GorkaIceBlock || super.skipRendering(state, adjacentState, side);
    }
}

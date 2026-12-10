package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

public class GorkaIceBlock extends HalfTransparentBlock {
    public static final MapCodec<GorkaIceBlock> CODEC = simpleCodec(GorkaIceBlock::new);

    public GorkaIceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        return adjacentState.is(this) || adjacentState.is(Blocks.ICE) || adjacentState.getBlock() instanceof LakeIceBlock
                || super.skipRendering(state, adjacentState, side);
    }
}

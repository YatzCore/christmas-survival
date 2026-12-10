package com.christmassurvival.block;

import com.christmassurvival.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** BlockEntity marker for ceiling/overhang-hung decors so HangingDecorRenderer draws them swaying in the wind. */
public class HangingDecorBlockEntity extends BlockEntity {
    public HangingDecorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HANGING_DECOR.get(), pos, state);
    }
}

package com.christmassurvival.mixin;

import com.christmassurvival.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SnowLayerBlock.class)
public abstract class SnowLayerBlockMixin {
    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$snowGravityOnSupportLost(BlockState state, Direction direction, BlockState neighborState,
                                                        LevelAccessor level, BlockPos pos, BlockPos neighborPos,
                                                        CallbackInfoReturnable<BlockState> cir) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)
                && ModConfig.get().realisticSnowPhysics
                && level instanceof ServerLevel sl) {
            FallingBlockEntity falling = FallingBlockEntity.fall(sl, pos, state);
            falling.dropItem = false;
            cir.setReturnValue(sl.getBlockState(pos));
        }
    }
}

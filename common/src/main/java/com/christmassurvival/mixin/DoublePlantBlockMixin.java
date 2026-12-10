package com.christmassurvival.mixin;

import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.SnowloggedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DoublePlantBlock.class)
public abstract class DoublePlantBlockMixin {
    @Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$surviveAboveSnowloggedLowerHalf(BlockState state, LevelReader level, BlockPos pos,
                                                               CallbackInfoReturnable<Boolean> cir) {
        if (state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            BlockPos belowPos = pos.below();
            BlockState below = level.getBlockState(belowPos);
            if (below.getBlock() instanceof SnowloggedBlock) {
                BlockEntity be = level.getBlockEntity(belowPos);
                if (be instanceof SnowloggedBlockEntity sbe) {
                    BlockState contained = sbe.getContainedState();
                    if (contained.is(state.getBlock())
                            && contained.hasProperty(DoublePlantBlock.HALF)
                            && contained.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER) {
                        cir.setReturnValue(true);
                    }
                }
            }
        }
    }
}

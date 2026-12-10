package com.christmassurvival.mixin;

import com.christmassurvival.season.SnowIcePhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlockEntity.class)
public abstract class FallingBlockEntityMixin {
    @Shadow
    private BlockState blockState;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$mergeLandingSnow(CallbackInfo ci) {
        FallingBlockEntity self = (FallingBlockEntity) (Object) this;
        if (self.level().isClientSide() || !this.blockState.is(Blocks.SNOW) || !self.onGround()) {
            return;
        }
        ServerLevel sl = (ServerLevel) self.level();
        int layers = this.blockState.getValue(SnowLayerBlock.LAYERS);
        BlockPos pos = self.blockPosition();

        if (SnowIcePhysics.mergeFallingSnow(sl, pos, layers)
                || (sl.getBlockState(pos).isAir() && SnowIcePhysics.mergeFallingSnow(sl, pos.below(), layers))) {
            self.discard();
            ci.cancel();
        }
    }
}

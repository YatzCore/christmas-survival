package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FireChargeItem.class)
public abstract class FireChargeItemMixin {
    @Inject(method = "useOn", at = @At("RETURN"))
    private void christmassurvival$onFireChargeUse(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (cir.getReturnValue().consumesAction()
                && context.getLevel() instanceof ServerLevel serverLevel
                && context.getPlayer() instanceof ServerPlayer serverPlayer) {
            BlockPos clickedPos = context.getClickedPos();
            BlockPos firePos = clickedPos.relative(context.getClickedFace());
            SurveillanceTracker.onFireIgnited(serverPlayer, serverLevel, clickedPos, firePos);
        }
    }
}

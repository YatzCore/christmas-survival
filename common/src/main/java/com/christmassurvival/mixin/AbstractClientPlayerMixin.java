package com.christmassurvival.mixin;

import com.christmassurvival.client.vehicle.SledEffects;
import com.christmassurvival.client.wearable.IceSkatesClient;
import com.christmassurvival.client.wearable.SkisClient;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Speed FOV on a sled/sleigh (up to +10%, +4% when boosting) and while gliding fast on Ice Skates (up to +8%),
 * scaled by the FOV Effects slider.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void christmassurvival$sledFov(CallbackInfoReturnable<Float> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (self.isScoping()) return;
        float boost = 1.0F;
        if (self.getVehicle() instanceof SledEntity sled) {
            boost = SledEffects.fovBoost(sled.observedVelocity().horizontalDistance());
            if (sled.isBoosting()) boost += 0.04F;
        } else if (self instanceof LocalPlayer lp) {
            boost = Math.max(IceSkatesClient.fovBoost(lp), SkisClient.fovBoost(lp));
        }
        if (boost <= 1.0F) return;
        float scale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        cir.setReturnValue(cir.getReturnValueF() * Mth.lerp(scale, 1.0F, boost));
    }
}

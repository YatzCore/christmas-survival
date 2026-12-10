package com.christmassurvival.mixin;

import com.christmassurvival.vehicle.SledHitch;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On the driver's client the sled places its hitched dogs every tick; position and head updates from the server
 * (an older view, from the server's own copy of the line) are dropped for them, or the two fight and the dogs
 * flicker back and forth. Everyone else's client still follows the server.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLerpMixin {
    @Inject(method = "lerpTo", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$sledPlacesItsDogs(double x, double y, double z, float yRot, float xRot, int steps, CallbackInfo ci) {
        if (SledHitch.ignoresServerMove((LivingEntity) (Object) this)) ci.cancel();
    }

    @Inject(method = "lerpHeadTo", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$sledTurnsItsDogsHeads(float yHeadRot, int steps, CallbackInfo ci) {
        if (SledHitch.ignoresServerMove((LivingEntity) (Object) this)) ci.cancel();
    }
}

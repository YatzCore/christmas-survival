package com.christmassurvival.mixin;

import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cozy Slippers: footsteps make no sculk vibrations. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "dampensVibrations", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$slippersDampen(CallbackInfoReturnable<Boolean> cir) {
        if (WearableEffects.dampensVibrations((Entity) (Object) this)) cir.setReturnValue(true);
    }
}

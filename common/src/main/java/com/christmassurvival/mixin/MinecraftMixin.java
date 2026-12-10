package com.christmassurvival.mixin;

import com.christmassurvival.client.garland.ClientGarlandInteraction;
import com.christmassurvival.wearable.PetGear;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Collared pet outline glow + mid-air raycast interaction for draped garlands and clipped ornaments. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void christmassurvival$collarGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && PetGear.glowsFor(entity, ((Minecraft) (Object) this).player)) cir.setReturnValue(true);
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$attackGarland(CallbackInfoReturnable<Boolean> cir) {
        if (ClientGarlandInteraction.onAttack((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$useGarland(CallbackInfo ci) {
        if (ClientGarlandInteraction.onUse((Minecraft) (Object) this)) {
            ci.cancel();
        }
    }
}

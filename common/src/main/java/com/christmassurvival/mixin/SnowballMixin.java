package com.christmassurvival.mixin;

import com.christmassurvival.season.SnowIcePhysics;
import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Snowball.class)
public abstract class SnowballMixin {
    @Inject(method = "onHit", at = @At("HEAD"))
    private void christmassurvival$heavySnowballImpact(HitResult result, CallbackInfo ci) {
        Snowball self = (Snowball) (Object) this;
        if (result instanceof BlockHitResult bhr && self.level() instanceof ServerLevel sl) {
            SnowIcePhysics.handleSnowballBlockHit(sl, bhr.getBlockPos(), bhr.getDirection());
        }
    }

    /** Mittens: snowballs hit for 2 damage (with the knockback that comes with any damage). */
    @ModifyArg(method = "onHitEntity", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private float christmassurvival$mittensDamage(float amount) {
        Snowball self = (Snowball) (Object) this;
        return WearableEffects.throwsWithMittens(self.getOwner()) ? Math.max(amount, 2.0f) : amount;
    }
}

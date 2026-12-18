package com.christmassurvival.mixin;

import com.christmassurvival.season.SnowIcePhysics;
import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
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

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$playfulSnowball(EntityHitResult result, CallbackInfo ci) {
        Snowball self = (Snowball) (Object) this;
        if (self.getTags().contains("PlayfulSnowball") && self.level() instanceof ServerLevel sl) {
            sl.playSound(null, self.blockPosition(), SoundEvents.SNOW_BREAK, SoundSource.NEUTRAL, 0.55f, 1.35f);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, self.getX(), self.getY(), self.getZ(), 8, 0.25, 0.25, 0.25, 0.04);
            self.discard();
            ci.cancel();
        }
    }

    /** Mittens and Friendly Snowmen defense throws deal 2 damage on hit. */
    @ModifyArg(method = "onHitEntity", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private float christmassurvival$mittensDamage(float amount) {
        Snowball self = (Snowball) (Object) this;
        if (self.getOwner() instanceof com.christmassurvival.entity.wildlife.FriendlySnowmanEntity) {
            return Math.max(amount, 2.0f);
        }
        return WearableEffects.throwsWithMittens(self.getOwner()) ? Math.max(amount, 2.0f) : amount;
    }
}

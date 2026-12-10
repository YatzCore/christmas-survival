package com.christmassurvival.mixin;

import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechSleepTracker;
import com.christmassurvival.thermal.ThermalManager;
import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wearable damage scaling, Krampus Hooves fall protection, scarf/sweater frost immunity, coal-glove sparks, crystal shatter. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float christmassurvival$wearableDamageScale(float amount, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) return amount;
        float scaled = amount;
        if (ThermalManager.isCrystallized(self)) {
            scaled = ThermalManager.onCrystalStruck(self, source, scaled);
        }
        return WearableEffects.scaleIncomingDamage(self, source, scaled);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$hitchedDogShrugsOff(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide() && com.christmassurvival.vehicle.SledHitch.ignoresDamage(self, source)) cir.setReturnValue(false);
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void christmassurvival$afterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !((LivingEntity) (Object) this).level().isClientSide()) {
            WearableEffects.afterHurt((LivingEntity) (Object) this, source);
            com.christmassurvival.vehicle.SledHitch.afterHurt((LivingEntity) (Object) this);
        }
    }

    /** Pet gear (collar/tack) upkeep: cheap instanceof check for every other entity. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void christmassurvival$petGearTick(CallbackInfo ci) {
        if (this instanceof com.christmassurvival.wearable.PetGearHolder && !((LivingEntity) (Object) this).level().isClientSide()) {
            com.christmassurvival.wearable.PetGear.tick((LivingEntity) (Object) this);
        }
    }

    @Inject(method = "calculateFallDamage", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$hoovesFall(float fallDistance, float multiplier, CallbackInfoReturnable<Integer> cir) {
        if (WearableEffects.cancelsFallDamage((LivingEntity) (Object) this, fallDistance)) cir.setReturnValue(0);
    }

    @Inject(method = "canFreeze", at = @At("RETURN"), cancellable = true)
    private void christmassurvival$wearableFrostImmunity(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && WearableEffects.preventsFreezing((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "checkBedExists", at = @At("RETURN"), cancellable = true)
    private void christmassurvival$pechCountsAsBed(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        LivingEntity self = (LivingEntity) (Object) this;
        self.getSleepingPos().ifPresent(pos -> {
            if (self.level().getBlockState(pos).getBlock() instanceof PechBlock) {
                cir.setReturnValue(true);
            }
        });
    }

    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$pechBedOrientation(CallbackInfoReturnable<Direction> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        self.getSleepingPos().ifPresent(pos -> {
            BlockState st = self.level().getBlockState(pos);
            if (st.getBlock() instanceof PechBlock) {
                cir.setReturnValue(st.getValue(PechBlock.FACING));
            }
        });
    }

    @Inject(method = "setPosToBed", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$pechSetPosToBed(BlockPos pos, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().getBlockState(pos).getBlock() instanceof PechBlock) {
            self.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
            ci.cancel();
        }
    }

    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void christmassurvival$pechStopSleeping(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) return;
        self.getSleepingPos().ifPresent(pos -> {
            BlockState st = self.level().getBlockState(pos);
            if (!(st.getBlock() instanceof PechBlock)) return;
            if (self instanceof ServerPlayer sp && st.getValue(PechBlock.LIT)) {
                PechSleepTracker.markLitPechWake(sp);
            }
            if (!self.level().getBlockState(pos.above(2)).getCollisionShape(self.level(), pos.above(2)).isEmpty()) {
                BedBlock.findStandUpPosition(EntityType.PLAYER, self.level(), pos, st.getValue(PechBlock.FACING), self.getYRot())
                        .ifPresent(v -> self.setPos(v.x, v.y, v.z));
            } else {
                Vec3 top = Vec3.atBottomCenterOf(pos.above());
                self.setPos(top.x, top.y, top.z);
            }
        });
    }
}

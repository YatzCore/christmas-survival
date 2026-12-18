package com.christmassurvival.mixin;

import com.christmassurvival.client.sports.HockeyAnimation;
import com.christmassurvival.client.wearable.SkiAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies third-person skiing and two-handed hockey stick stances to HumanoidModel. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void christmassurvival$applyWinterSportsPose(T entity, float limbSwing, float limbSwingAmount,
                                                         float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
        SkiAnimation.applyThirdPersonPose(self, entity, limbSwing, limbSwingAmount, ageInTicks, partial);
        HockeyAnimation.applyThirdPersonPose(self, entity, limbSwing, limbSwingAmount, partial);
    }
}

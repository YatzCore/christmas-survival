package com.christmassurvival.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.client.wearable.SkiAnimation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renders the second Ski Pole in the offhand in third-person view when holding Ski Poles in main hand. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    @Shadow
    protected abstract void renderArmWithItem(LivingEntity livingEntity, ItemStack itemStack,
                                              ItemDisplayContext displayContext, HumanoidArm arm,
                                              PoseStack poseStack, MultiBufferSource buffer, int packedLight);

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("TAIL")
    )
    private void christmassurvival$renderDualOffhandSkiPole(PoseStack poseStack, MultiBufferSource buffer,
                                                            int packedLight, LivingEntity livingEntity,
                                                            float limbSwing, float limbSwingAmount,
                                                            float partialTicks, float ageInTicks,
                                                            float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!SkiAnimation.shouldMirrorOffhandPole(livingEntity)) return;
        HumanoidArm offArm = livingEntity.getMainArm().getOpposite();
        ItemDisplayContext ctx = offArm == HumanoidArm.RIGHT
                ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                : ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        poseStack.pushPose();
        this.renderArmWithItem(livingEntity, livingEntity.getMainHandItem(), ctx, offArm, poseStack, buffer, packedLight);
        poseStack.popPose();
    }
}

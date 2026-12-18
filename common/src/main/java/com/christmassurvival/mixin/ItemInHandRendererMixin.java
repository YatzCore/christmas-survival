package com.christmassurvival.mixin;

import com.christmassurvival.client.fishing.IceRodRenderer;
import com.christmassurvival.client.fishing.IceRodPose;
import com.christmassurvival.client.fishing.RodAnimations;
import com.christmassurvival.client.sports.HockeyAnimation;
import com.christmassurvival.client.wearable.SkiAnimation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person dual-hand rendering for Ski Poles and Two-Handed Hockey Sticks:
 * - Mirrors Ski Poles into offhand with dual-hand grip & stroke curves
 * - Suppresses vanilla sword-chop swing & empty offhand when holding a Hockey Stick,
 *   rendering BOTH hands cleanly anchored onto the single stick shaft!
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Unique
    private boolean christmassurvival$mirroringPole = false;

    @Shadow
    public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left,
                                    PoseStack poses, MultiBufferSource buffer, int light);

    @Shadow
    protected abstract void renderArmWithItem(AbstractClientPlayer player, float partialTicks, float pitch,
                                              InteractionHand hand, float swingProgress, ItemStack stack,
                                              float equippedProgress, PoseStack poseStack,
                                              MultiBufferSource buffer, int combinedLight);

    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$heldRod(LivingEntity entity, ItemStack stack, ItemDisplayContext display,
                                            boolean left, PoseStack poses, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (stack.getItem() instanceof com.christmassurvival.fishing.IceFishingRodItem
                && entity instanceof net.minecraft.world.entity.player.Player player
                && IceRodRenderer.render(player,stack,display,left,poses,buffers,light)) ci.cancel();
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$handleDualSportsItems(AbstractClientPlayer player, float partialTicks, float pitch,
                                                         InteractionHand hand, float swingProgress, ItemStack stack,
                                                         float equippedProgress, PoseStack poseStack,
                                                         MultiBufferSource buffer, int combinedLight, CallbackInfo ci) {
        if (stack.getItem() instanceof com.christmassurvival.fishing.IceFishingRodItem && !player.isScoping()) {
            boolean left = (player.getMainArm() == HumanoidArm.LEFT) == (hand == InteractionHand.MAIN_HAND);
            poseStack.pushPose();
            try {
                IceRodPose.apply(poseStack, left ? -1 : 1, swingProgress, equippedProgress,
                        RodAnimations.pose(player, left, partialTicks));
                renderItem(player, stack, left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                        : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left, poseStack, buffer, combinedLight);
            } finally {
                poseStack.popPose();
            }
            ci.cancel();
            return;
        }
        // Take over before vanilla applies its hand offset, use animation or attack swing.
        if (hand == InteractionHand.MAIN_HAND && HockeyAnimation.isHockeyStick(stack) && !player.isScoping()) {
            boolean left = player.getMainArm() == HumanoidArm.LEFT;
            poseStack.pushPose();
            try {
                HockeyAnimation.poseFirstPerson(poseStack, buffer, combinedLight, player, partialTicks, equippedProgress);
                renderItem(player, stack, left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                        : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, left, poseStack, buffer, combinedLight);
            } finally {
                poseStack.popPose();
            }
            ci.cancel();
            return;
        }

        if (hand == InteractionHand.OFF_HAND && stack.isEmpty()) {
            // Hockey Stick renders BOTH gripping hands directly inside the main-hand stick pass -> skip empty offhand!
            if (HockeyAnimation.isHoldingStickTwoHanded(player)) {
                ci.cancel();
                return;
            }
            if (!christmassurvival$mirroringPole && SkiAnimation.shouldMirrorOffhandPole(player)) {
                christmassurvival$mirroringPole = true;
                try {
                    this.renderArmWithItem(player, partialTicks, pitch, InteractionHand.OFF_HAND,
                            0.0f, player.getMainHandItem(), 0.0f, poseStack, buffer, combinedLight);
                } finally {
                    christmassurvival$mirroringPole = false;
                }
                ci.cancel();
            }
        }
    }

    @Inject(
            method = "renderArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            )
    )
    private void christmassurvival$animateFirstPersonSportsGear(AbstractClientPlayer player, float partialTicks, float pitch,
                                                                InteractionHand hand, float swingProgress, ItemStack stack,
                                                                float equippedProgress, PoseStack poseStack,
                                                                MultiBufferSource buffer, int combinedLight, CallbackInfo ci) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        if (SkiAnimation.isSkiPoles(stack)) {
            SkiAnimation.applyFirstPersonPoleTransform(poseStack, player, arm, partialTicks);
            SkiAnimation.renderFirstPersonGrippingArm(poseStack, buffer, combinedLight, player, arm);
        }
    }
}

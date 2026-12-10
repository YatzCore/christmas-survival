package com.christmassurvival.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.wearable.PetGear;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.WolfArmorLayer;
import net.minecraft.world.entity.animal.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Conceals vanilla Wolf Armor underneath dog winter costumes so armor protection stays active with zero visual clipping. */
@Mixin(WolfArmorLayer.class)
public abstract class WolfArmorLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/animal/Wolf;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void christmassurvival$hideUnderCostume(PoseStack poseStack, MultiBufferSource buffers, int light, Wolf wolf,
                                                float limbSwing, float limbSwingAmount, float partialTick,
                                                float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!PetGear.getCostume(wolf).isEmpty()) {
            ci.cancel();
        }
    }
}

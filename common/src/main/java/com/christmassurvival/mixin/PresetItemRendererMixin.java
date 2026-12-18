package com.christmassurvival.mixin;

import com.christmassurvival.client.sculpt.PresetSculptureRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class PresetItemRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$paintedPreset(ItemStack stack, ItemDisplayContext display, boolean left,
            PoseStack poses, MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (!PresetSculptureRenderer.painted(stack)) return;
        poses.pushPose();
        model.getTransforms().getTransform(display).apply(left, poses);
        poses.translate(-.5, -.5, -.5);
        PresetSculptureRenderer.renderItem(stack, poses, buffers, light, overlay);
        poses.popPose();
        ci.cancel();
    }
}

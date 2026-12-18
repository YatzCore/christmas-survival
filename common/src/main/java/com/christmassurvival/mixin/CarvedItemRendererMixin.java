package com.christmassurvival.mixin;

import com.christmassurvival.client.sculpt.CarvedVoxelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityWithoutLevelRenderer.class)
public abstract class CarvedItemRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$carving(ItemStack stack, ItemDisplayContext display, PoseStack poses,
                                          MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (CarvedVoxelRenderer.renderItem(stack, poses, buffers, light, overlay)) ci.cancel();
    }
}

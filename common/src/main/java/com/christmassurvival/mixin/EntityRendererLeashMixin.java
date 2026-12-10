package com.christmassurvival.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No vanilla lead (a straight line when both ends are level: "a stick") between a sled and its dogs or whoever
 * tows it: the sled draws simulated ropes instead (client/vehicle/SledRopes).
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererLeashMixin {
    @Inject(method = "renderLeash", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$sledDrawsItsOwnRopes(Entity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                                                    Entity holder, CallbackInfo ci) {
        if (entity instanceof SledEntity || holder instanceof SledEntity) ci.cancel();
    }
}

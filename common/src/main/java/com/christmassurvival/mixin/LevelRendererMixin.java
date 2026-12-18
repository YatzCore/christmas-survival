package com.christmassurvival.mixin;

import com.christmassurvival.client.BlizzardFog;
import com.christmassurvival.client.WinterSkyRenderer;
import net.minecraft.client.Camera;
import com.christmassurvival.client.sculpt.ChiselPreviewRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderHitOutline", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$brush(PoseStack poses, VertexConsumer lines, Entity viewer, double x, double y,
                                         double z, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (ChiselPreviewRenderer.render(poses, lines, pos, state, x, y, z)) ci.cancel();
    }

    @Inject(method = "renderSky", at = @At("TAIL"))
    private void christmassurvival$renderWinterSky(Matrix4f frustumMatrix, Matrix4f projectionMatrix,
                                               float partialTick, Camera camera, boolean isFoggy,
                                               Runnable skyFogSetup, CallbackInfo ci) {
        if (!isFoggy) {
            WinterSkyRenderer.render(frustumMatrix, partialTick, camera);
        }
        // Blizzard: the storm hides the sky, sun, moon and sunset behind snow-grey air
        BlizzardFog.renderSkyVeil(frustumMatrix);
    }
}

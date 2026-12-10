package com.christmassurvival.mixin;

import com.christmassurvival.client.BlizzardFog;
import com.christmassurvival.client.WinterSkyRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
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

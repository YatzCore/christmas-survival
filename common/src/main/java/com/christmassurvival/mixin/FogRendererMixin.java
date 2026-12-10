package com.christmassurvival.mixin;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.christmassurvival.client.BlizzardFog;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Winter mist and blizzard whiteout.
 * <ul>
 *   <li>Fog distance closes in smoothly with the storm (and eases off indoors).</li>
 *   <li>Fog colour turns into the cold grey of snow-filled air, so no orange sunset glows through a
 *       blizzard; the sky is painted the same colour ({@link BlizzardFog#renderSkyVeil}), so distant
 *       terrain and clouds fade into the storm instead of standing out as silhouettes.</li>
 *   <li>In a heavy storm the fog becomes spherical, so clouds overhead vanish too.</li>
 * </ul>
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void christmassurvival$blizzardFogColor(Camera camera, float partialTick, ClientLevel level,
                                                       int renderDistanceChunks, float bossColorModifier, CallbackInfo ci) {
        if (level.dimension() != Level.OVERWORLD || camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;

        float amount = BlizzardFog.colorAmount(BlizzardFog.amount());
        if (amount <= 0.0f) return;

        float[] snow = BlizzardFog.snowAirColor(level, partialTick);
        fogRed = Mth.lerp(amount, fogRed, snow[0]);
        fogGreen = Mth.lerp(amount, fogGreen, snow[1]);
        fogBlue = Mth.lerp(amount, fogBlue, snow[2]);
        BlizzardFog.rememberColor(fogRed, fogGreen, fogBlue);
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0f);
    }

    /** Banya steam turns the air milky white around the player, in any dimension. */
    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void christmassurvival$banyaSteamColor(Camera camera, float partialTick, ClientLevel level,
                                                      int renderDistanceChunks, float bossColorModifier, CallbackInfo ci) {
        float steam = com.christmassurvival.client.thermal.ClientBanyaState.steamAmount();
        if (steam <= 0.0f || camera.getFluidInCamera() != FogType.NONE) return;
        float k = 0.6f * steam;
        fogRed = Mth.lerp(k, fogRed, 0.78f);
        fogGreen = Mth.lerp(k, fogGreen, 0.77f);
        fogBlue = Mth.lerp(k, fogBlue, 0.74f);
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0f);
    }

    /** Thick steam closes the fog in to a few blocks, so the far wall of the steam room goes soft. */
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void christmassurvival$banyaSteamFog(Camera camera, FogRenderer.FogMode fogMode, float farPlaneDistance,
                                                    boolean shouldCreateFog, float partialTick, CallbackInfo ci) {
        if (fogMode != FogRenderer.FogMode.FOG_TERRAIN || camera.getFluidInCamera() != FogType.NONE) return;
        float steam = com.christmassurvival.client.thermal.ClientBanyaState.steamAmount();
        if (steam <= 0.0f) return;
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        float steamEnd = Math.min(farPlaneDistance, 7.0f + (1.0f - steam) * 18.0f);
        RenderSystem.setShaderFogStart(Math.min(start, Mth.lerp(steam, start, -2.0f)));
        RenderSystem.setShaderFogEnd(Math.min(end, Mth.lerp(Math.min(1f, steam * 1.5f), end, steamEnd)));
        RenderSystem.setShaderFogShape(FogShape.SPHERE);
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void christmassurvival$applyWinterAtmosphericFog(Camera camera, FogRenderer.FogMode fogMode,
                                                                float farPlaneDistance, boolean shouldCreateFog,
                                                                float partialTick, CallbackInfo ci) {
        if (fogMode != FogRenderer.FogMode.FOG_TERRAIN) return;
        if (camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() == null || camera.getEntity().level().dimension() != Level.OVERWORLD) return;

        float blend = BlizzardFog.amount();
        if (blend <= 0.0f) return;

        float vanillaStart = RenderSystem.getShaderFogStart();
        float vanillaEnd = RenderSystem.getShaderFogEnd();

        // Snow Goggles (x3) and Rudolph's nose (x2) see further through the storm
        float reach = com.christmassurvival.client.wearable.WearableClientEffects.blizzardFogReach();
        float blizzardStart = Math.min(Math.min(farPlaneDistance * 0.14f, 9.0f) * reach, farPlaneDistance);
        float blizzardEnd = Math.min(Math.min(farPlaneDistance * 0.52f, 40.0f) * reach, farPlaneDistance);

        float targetStart = Mth.lerp(blend, vanillaStart, blizzardStart);
        float targetEnd = Mth.lerp(blend, vanillaEnd, blizzardEnd);

        RenderSystem.setShaderFogStart(Math.min(vanillaStart, targetStart));
        RenderSystem.setShaderFogEnd(Math.min(vanillaEnd, targetEnd));
        // Snow fills the air in every direction, not just toward the horizon
        if (blend > 0.25f) {
            RenderSystem.setShaderFogShape(FogShape.SPHERE);
        }
    }
}

package com.christmassurvival.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Shared blizzard fog state, so terrain fog, fog colour, sky and clouds all agree.
 *
 * <p>In a real snowstorm the air itself is the colour you see: a flat cold grey, light by day and
 * dark blue-grey at night, with no sunset and no visible sky. So during a blizzard the fog colour is
 * replaced by that snow-grey, and the sky is painted over with the same colour, so distant hills,
 * trees and clouds fade into it instead of standing out as flat silhouettes.
 */
public final class BlizzardFog {
    private BlizzardFog() {}

    private static final float[] DAY = {0.76f, 0.79f, 0.84f};
    private static final float[] NIGHT = {0.085f, 0.10f, 0.145f};

    /** Fog colour after the last {@code FogRenderer.setupColor}, used to paint the sky. */
    private static final float[] lastColor = {0.5f, 0.5f, 0.5f};

    /** How thick the blizzard fog is around the camera right now, 0..1 (eased). */
    public static float amount() {
        float rawFog = ChristmasSeason.getClientFogIntensity();
        if (rawFog <= 0.008f) return 0.0f;
        // Blend direct sky openness (65%) with doorway/opening exposure (35%) so interiors stay cozy
        float exposure = Mth.lerp(0.65f, ChristmasSeason.getClientOutdoorExposure(), ChristmasSeason.getClientDirectSkyOpenness());
        float fog = rawFog * exposure;
        if (fog <= 0.008f) return 0.0f;
        // Gentle wind-gust breathing so the whiteout feels alive
        float effective = Mth.clamp(fog * (1.0f + ChristmasSeason.getClientGustWave() * 0.07f * fog), 0.0f, 1.0f);
        return effective * effective * (3.0f - 2.0f * effective) * fogSetting();
    }

    /**
     * Storm strength handed to shader packs as rain (0..1), from the world-wide blizzard fog rather
     * than the camera's exposure: packs fade their own storm indoors from sky light.
     */
    public static float shaderStormStrength() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.OVERWORLD) return 0.0f;
        float s = Mth.clamp((ChristmasSeason.getClientFogIntensity() - 0.10f) / 0.55f, 0.0f, 1.0f);
        return s * s * (3.0f - 2.0f * s) * fogSetting();
    }

    /** The player's blizzard fog setting (accessibility: 0 keeps the view clear, 1 is the full whiteout). */
    public static float fogSetting() {
        return Mth.clamp(com.christmassurvival.config.ModConfig.get().blizzardFogIntensity, 0.0f, 1.0f);
    }

    /** How much of the fog and sky colour becomes snow-grey; reaches full a bit before the fog is thickest. */
    public static float colorAmount(float amount) {
        return Mth.clamp(amount * 1.35f, 0.0f, 1.0f);
    }

    /** The colour of snow-filled air at this time of day. */
    public static float[] snowAirColor(ClientLevel level, float partialTick) {
        float timeOfDay = level.getTimeOfDay(partialTick);
        float daylight = Mth.clamp(Mth.cos(timeOfDay * Mth.TWO_PI) * 2.0f + 0.5f, 0.0f, 1.0f);
        daylight *= 1.0f - 0.25f * level.getThunderLevel(partialTick);
        return new float[] {
                Mth.lerp(daylight, NIGHT[0], DAY[0]),
                Mth.lerp(daylight, NIGHT[1], DAY[1]),
                Mth.lerp(daylight, NIGHT[2], DAY[2])
        };
    }

    public static void rememberColor(float r, float g, float b) {
        lastColor[0] = r;
        lastColor[1] = g;
        lastColor[2] = b;
    }

    /**
     * Paints the whole sky (sun, moon, stars, sunset glow, aurora, sleigh) over with the fog colour,
     * as thick as the storm. Call at the end of sky rendering, before clouds and terrain.
     */
    public static void renderSkyVeil(Matrix4f frustumMatrix) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.OVERWORLD) return;
        // Shader packs recolour untextured sky geometry and draw their own storm fog
        if (ShaderCompat.isShaderPackActive()) return;
        float alpha = Mth.clamp(colorAmount(amount()) * 1.05f, 0.0f, 1.0f);
        if (alpha < 0.01f) return;

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        float r = lastColor[0], g = lastColor[1], b = lastColor[2];
        Matrix4f mat = new Matrix4f(frustumMatrix);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        final float radius = 60.0f;
        final int latSteps = 12, lonSteps = 24;
        for (int i = 0; i < latSteps; i++) {
            float lat0 = (float) (-Math.PI / 2 + Math.PI * i / latSteps);
            float lat1 = (float) (-Math.PI / 2 + Math.PI * (i + 1) / latSteps);
            for (int j = 0; j < lonSteps; j++) {
                float lon0 = (float) (Math.PI * 2 * j / lonSteps);
                float lon1 = (float) (Math.PI * 2 * (j + 1) / lonSteps);
                float[] p00 = point(radius, lat0, lon0), p01 = point(radius, lat0, lon1);
                float[] p10 = point(radius, lat1, lon0), p11 = point(radius, lat1, lon1);
                vertex(buf, mat, p00, r, g, b, alpha);
                vertex(buf, mat, p01, r, g, b, alpha);
                vertex(buf, mat, p11, r, g, b, alpha);
                vertex(buf, mat, p00, r, g, b, alpha);
                vertex(buf, mat, p11, r, g, b, alpha);
                vertex(buf, mat, p10, r, g, b, alpha);
            }
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static float[] point(float radius, float lat, float lon) {
        float c = (float) Math.cos(lat);
        return new float[] {radius * c * (float) Math.cos(lon), radius * (float) Math.sin(lat), radius * c * (float) Math.sin(lon)};
    }

    private static void vertex(BufferBuilder buf, Matrix4f mat, float[] p, float r, float g, float b, float a) {
        buf.addVertex(mat, p[0], p[1], p[2]).setColor(r, g, b, a);
    }
}

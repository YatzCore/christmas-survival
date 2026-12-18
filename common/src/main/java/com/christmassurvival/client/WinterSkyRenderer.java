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
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/**
 * Renders the Northern Lights ({@link AuroraGeometry}) and Santa's Sleigh & Reindeer ({@link SleighGeometry})
 * moon flyover directly on the Overworld night sky dome (behind terrain, trees, and clouds).
 * Uses pure POSITION_COLOR additive blending for 100% Vanilla, Sodium, and NeoForge compatibility.
 */
public final class WinterSkyRenderer {
    private WinterSkyRenderer() {}

    /** White texture whose alpha equals u (256 steps): carries vertex alpha into shader-pack sky programs. */
    private static final ResourceLocation ALPHA_RAMP =
            ResourceLocation.fromNamespaceAndPath("christmassurvival", "textures/environment/sky_alpha_ramp.png");

    public static void render(Matrix4f frustumMatrix, float partialTick, Camera camera) {
        if (!ChristmasSeason.isAuroraAndSleighActive()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) return;

        float starVis = level.getStarBrightness(partialTick);
        float nightFactor = Mth.clamp(starVis * 2.25f, 0.0f, 1.0f);
        if (nightFactor < 0.04f) return;

        float blizzard = ChristmasSeason.getClientBlizzardIntensity();
        float calm = ChristmasSeason.getClientCalmIntensity();

        Matrix4f mat = new Matrix4f(frustumMatrix);
        // Shader packs paint their own sky (and aurora) over untextured sky geometry
        boolean shaders = ShaderCompat.isShaderPackActive();
        if (shaders) return;

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO
        );
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        // 1. Shimmering Northern Lights (Aurora Borealis) ribbons across the night sky
        // (The 3D Santa's Sleigh & 5-Reindeer flyover now renders in SkySantaRenderer during AFTER_TRANSLUCENT.)
        float rain = level.getRainLevel(partialTick);
        float celebBoost = ChristmasSeason.getClientAuroraBoost();
        float auroraVis = nightFactor * (1.0f - 0.65f * blizzard) * (1.0f - 0.85f * rain) * (1.0f + 0.25f * calm + 0.85f * celebBoost);
        if (auroraVis > 0.03f) {
            long day = Math.floorDiv(level.getDayTime(), 24000L);
            float seconds = (float) (((level.getGameTime() % 1_200_000L) + partialTick) / 20.0);
            BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            AuroraGeometry.build((x, y, z, r, g, b, a) -> buf.addVertex(mat, x, y, z).setColor(r, g, b, a),
                    day, seconds, auroraVis, calm);
            MeshData mesh = buf.build();
            if (mesh != null) {
                BufferUploader.drawWithShader(mesh);
            }
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}

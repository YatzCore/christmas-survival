package com.christmassurvival.client;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.SkyLanternEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Warm full-bright tapered octagonal rice-paper sky lantern renderer with glowing flame core. */
public class SkyLanternRenderer extends EntityRenderer<SkyLanternEntity> {
    private static final ResourceLocation TEX = ChristmasSurvival.id("textures/entity/sky_lantern.png");
    private static final int SIDES = 8;

    public SkyLanternRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SkyLanternEntity entity) {
        return TEX;
    }

    @Override
    public void render(SkyLanternEntity entity, float entityYaw, float partialTick,
                       PoseStack ps, MultiBufferSource buffers, int packedLight) {
        ps.pushPose();
        float t = entity.tickCount + partialTick;
        float bob = Mth.sin(t * 0.11f) * 0.025f;
        float sway = Mth.sin(t * 0.07f) * 3.5f;
        ps.translate(0.0f, 0.34f + bob, 0.0f);
        ps.mulPose(Axis.YP.rotationDegrees(t * 0.7f));
        ps.mulPose(Axis.ZP.rotationDegrees(sway));

        PoseStack.Pose pose = ps.last();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TEX));
        int full = LightTexture.FULL_BRIGHT;

        // Tapered warm rice-paper balloon profile (narrow bamboo base -> wide lantern belly -> domed top)
        drawTier(pose, vc, 0.155f, 0.165f, -0.32f, -0.28f, 0.86f, 1.00f, 255, 224, 172, 250, full);
        drawTier(pose, vc, 0.165f, 0.255f, -0.28f, -0.08f, 0.54f, 0.86f, 255, 238, 190, 236, full);
        drawTier(pose, vc, 0.255f, 0.275f, -0.08f, 0.16f, 0.22f, 0.54f, 255, 226, 166, 234, full);
        drawTier(pose, vc, 0.275f, 0.205f, 0.16f, 0.30f, 0.04f, 0.22f, 246, 198, 134, 238, full);
        // Domed top cap
        drawCap(pose, vc, 0.205f, 0.30f, 0.33f, 238, 184, 120, 244, full);

        // Glowing warm wax-flame core suspended inside the open lower hoop
        float pulse = 0.048f + 0.008f * Mth.sin(t * 0.45f);
        drawFlameCore(pose, vc, pulse, -0.26f, full);

        ps.popPose();
        super.render(entity, entityYaw, partialTick, ps, buffers, packedLight);
    }

    private static void drawTier(PoseStack.Pose pose, VertexConsumer vc,
                                 float rBot, float rTop, float yBot, float yTop,
                                 float vTop, float vBot, int r, int g, int b, int a, int light) {
        for (int i = 0; i < SIDES; i++) {
            float a0 = (float) (2.0 * Math.PI * i / SIDES);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / SIDES);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float cm = Mth.cos((a0 + a1) * 0.5f), sm = Mth.sin((a0 + a1) * 0.5f);
            float u0 = (i % 2 == 0) ? 0.0f : 0.5f;
            float u1 = (i % 2 == 0) ? 0.5f : 1.0f;

            vc.addVertex(pose, rBot * c0, yBot, rBot * s0).setColor(r, g, b, a).setUv(u0, vBot).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, cm, 0, sm);
            vc.addVertex(pose, rBot * c1, yBot, rBot * s1).setColor(r, g, b, a).setUv(u1, vBot).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, cm, 0, sm);
            vc.addVertex(pose, rTop * c1, yTop, rTop * s1).setColor(r, g, b, a).setUv(u1, vTop).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, cm, 0, sm);
            vc.addVertex(pose, rTop * c0, yTop, rTop * s0).setColor(r, g, b, a).setUv(u0, vTop).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, cm, 0, sm);
        }
    }

    private static void drawCap(PoseStack.Pose pose, VertexConsumer vc,
                                float rOuter, float yEdge, float yPeak,
                                int r, int g, int b, int a, int light) {
        for (int i = 0; i < SIDES; i += 2) {
            float a0 = (float) (2.0 * Math.PI * i / SIDES);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / SIDES);
            float a2 = (float) (2.0 * Math.PI * (i + 2) / SIDES);
            vc.addVertex(pose, 0, yPeak, 0).setColor(r, g, b, a).setUv(0.5f, 0.02f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
            vc.addVertex(pose, rOuter * Mth.cos(a2), yEdge, rOuter * Mth.sin(a2)).setColor(r, g, b, a).setUv(0.85f, 0.14f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
            vc.addVertex(pose, rOuter * Mth.cos(a1), yEdge, rOuter * Mth.sin(a1)).setColor(r, g, b, a).setUv(0.5f, 0.18f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
            vc.addVertex(pose, rOuter * Mth.cos(a0), yEdge, rOuter * Mth.sin(a0)).setColor(r, g, b, a).setUv(0.15f, 0.14f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        }
    }

    private static void drawFlameCore(PoseStack.Pose pose, VertexConsumer vc, float s, float cy, int light) {
        // Crossed glowing ember planes inside the lantern mouth
        vc.addVertex(pose, -s, cy - s, 0).setColor(255, 248, 210, 255).setUv(0.4f, 0.72f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        vc.addVertex(pose, s, cy - s, 0).setColor(255, 248, 210, 255).setUv(0.6f, 0.72f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        vc.addVertex(pose, s, cy + s * 1.4f, 0).setColor(255, 255, 240, 255).setUv(0.6f, 0.56f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        vc.addVertex(pose, -s, cy + s * 1.4f, 0).setColor(255, 255, 240, 255).setUv(0.4f, 0.56f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);

        vc.addVertex(pose, 0, cy - s, -s).setColor(255, 248, 210, 255).setUv(0.4f, 0.72f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
        vc.addVertex(pose, 0, cy - s, s).setColor(255, 248, 210, 255).setUv(0.6f, 0.72f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
        vc.addVertex(pose, 0, cy + s * 1.4f, s).setColor(255, 255, 240, 255).setUv(0.6f, 0.56f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
        vc.addVertex(pose, 0, cy + s * 1.4f, -s).setColor(255, 255, 240, 255).setUv(0.4f, 0.56f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 1, 0, 0);
    }
}

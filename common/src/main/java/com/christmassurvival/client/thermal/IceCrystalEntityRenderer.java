package com.christmassurvival.client.thermal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Map;

/**
 * Renders translucent faceted 3D Ice Crystal shells around crystallized mobs
 * (and low base frost spires around mobs approaching crystallization).
 */
public final class IceCrystalEntityRenderer {
    private static final ResourceLocation ICE_CRYSTAL_TEX = ChristmasSurvival.id("textures/entity/ice_crystal.png");

    private IceCrystalEntityRenderer() {}

    public static void render(PoseStack ps, Camera camera, MultiBufferSource buffers, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Map<Integer, ClientThermalState.MobVisual> visuals = ClientThermalState.mobVisuals();
        if (visuals.isEmpty()) return;

        Vec3 cam = camera.getPosition();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(ICE_CRYSTAL_TEX));

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        for (Map.Entry<Integer, ClientThermalState.MobVisual> entry : visuals.entrySet()) {
            Entity entity = mc.level.getEntity(entry.getKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()) continue;
            if (entity.distanceToSqr(cam) > 72.0 * 72.0) continue;

            ClientThermalState.MobVisual vis = entry.getValue();
            double ex = Mth.lerp(partialTick, living.xo, living.getX());
            double ey = Mth.lerp(partialTick, living.yo, living.getY());
            double ez = Mth.lerp(partialTick, living.zo, living.getZ());
            int light = mc.getEntityRenderDispatcher().getPackedLightCoords(living, partialTick);

            float halfW = Math.max(0.32f, living.getBbWidth() * 0.62f);
            float height = Math.max(0.65f, living.getBbHeight() * 1.12f);

            ps.pushPose();
            ps.translate(ex, ey, ez);

            if (vis.crystallized()) {
                // Main faceted 6-sided spire encasing the mob
                drawCrystalSpire(ps, vc, 0f, 0f, 0f, halfW, height, 0.72f, light);
                // Two angled side shards for a crisp crystal silhouette
                ps.pushPose();
                ps.translate(halfW * 0.55f, 0f, halfW * 0.2f);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-18f));
                drawCrystalSpire(ps, vc, 0f, 0f, 0f, halfW * 0.42f, height * 0.58f, 0.66f, light);
                ps.popPose();

                ps.pushPose();
                ps.translate(-halfW * 0.5f, 0f, -halfW * 0.35f);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(16f));
                ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-12f));
                drawCrystalSpire(ps, vc, 0f, 0f, 0f, halfW * 0.38f, height * 0.50f, 0.66f, light);
                ps.popPose();
            } else if (vis.frost() >= 60f) {
                // Pre-freeze telegraph: low frost crystals around feet
                float grow = Mth.clamp((vis.frost() - 60f) / 40f, 0.25f, 1.0f);
                ps.pushPose();
                ps.translate(halfW * 0.6f, 0f, 0f);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-22f));
                drawCrystalSpire(ps, vc, 0f, 0f, 0f, halfW * 0.28f, height * 0.32f * grow, 0.55f, light);
                ps.popPose();

                ps.pushPose();
                ps.translate(-halfW * 0.55f, 0f, halfW * 0.3f);
                ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(20f));
                drawCrystalSpire(ps, vc, 0f, 0f, 0f, halfW * 0.24f, height * 0.28f * grow, 0.55f, light);
                ps.popPose();
            }

            ps.popPose();
        }

        ps.popPose();
    }

    private static void drawCrystalSpire(PoseStack ps, VertexConsumer vc, float cx, float cy, float cz,
                                         float radius, float height, float alpha, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        int sides = 6;
        float shoulderY = cy + height * 0.72f;
        float topY = cy + height;
        float shoulderR = radius * 0.85f;
        int ov = OverlayTexture.NO_OVERLAY;

        for (int i = 0; i < sides; i++) {
            double a0 = (Math.PI * 2.0 * i) / sides;
            double a1 = (Math.PI * 2.0 * (i + 1)) / sides;
            float bx0 = cx + (float) Math.cos(a0) * radius;
            float bz0 = cz + (float) Math.sin(a0) * radius;
            float bx1 = cx + (float) Math.cos(a1) * radius;
            float bz1 = cz + (float) Math.sin(a1) * radius;

            float sx0 = cx + (float) Math.cos(a0) * shoulderR;
            float sz0 = cz + (float) Math.sin(a0) * shoulderR;
            float sx1 = cx + (float) Math.cos(a1) * shoulderR;
            float sz1 = cz + (float) Math.sin(a1) * shoulderR;

            float midAng = (float) ((a0 + a1) * 0.5);
            float nx = (float) Math.cos(midAng);
            float nz = (float) Math.sin(midAng);

            // Slight per-facet brightness variation so the crystal facets catch light nicely
            float shade = (i % 2 == 0) ? 0.96f : 0.82f;
            int r = Math.round(205 * shade);
            int g = Math.round(242 * shade);
            int b = 255;
            int a = Math.round(255 * alpha);

            // Lower prism facet (base -> shoulder)
            vc.addVertex(mat, sx0, shoulderY, sz0).setColor(r, g, b, a).setUv(0f, 0.25f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.1f, nz);
            vc.addVertex(mat, bx0, cy, bz0).setColor(r, g, b, a).setUv(0f, 1f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.1f, nz);
            vc.addVertex(mat, bx1, cy, bz1).setColor(r, g, b, a).setUv(1f, 1f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.1f, nz);
            vc.addVertex(mat, sx1, shoulderY, sz1).setColor(r, g, b, a).setUv(1f, 0.25f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.1f, nz);

            // Upper pyramid facet (shoulder -> tip) as degenerate quad
            int tr = Math.min(255, r + 30);
            int tg = Math.min(255, g + 12);
            vc.addVertex(mat, cx, topY, cz).setColor(tr, tg, 255, a).setUv(0.5f, 0f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.65f, nz);
            vc.addVertex(mat, sx0, shoulderY, sz0).setColor(r, g, b, a).setUv(0f, 0.25f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.65f, nz);
            vc.addVertex(mat, sx1, shoulderY, sz1).setColor(r, g, b, a).setUv(1f, 0.25f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.65f, nz);
            vc.addVertex(mat, cx, topY, cz).setColor(tr, tg, 255, a).setUv(0.5f, 0f).setOverlay(ov).setLight(light).setNormal(pose, nx, 0.65f, nz);
        }
    }
}

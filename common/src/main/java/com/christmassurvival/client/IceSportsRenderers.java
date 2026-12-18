package com.christmassurvival.client;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.CurlingStoneEntity;
import com.christmassurvival.entity.HockeyPuckEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Multi-faceted 12-sided beveled 3D entity renderers for Vulcanized Hockey Pucks
 * and Granite Team Curling Stones with ergonomic curved goose-neck handles.
 */
public final class IceSportsRenderers {
    private static final int SIDES = 12;

    private IceSportsRenderers() {}

    public static final class PuckRenderer extends EntityRenderer<HockeyPuckEntity> {
        private static final ResourceLocation TEX = ChristmasSurvival.id("textures/entity/hockey_puck.png");

        public PuckRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.shadowRadius = 0.21f;
        }

        @Override
        public ResourceLocation getTextureLocation(HockeyPuckEntity entity) {
            return TEX;
        }

        @Override
        public void render(HockeyPuckEntity entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            Vec3 vel = entity.getDeltaMovement();
            float speed = (float) Math.hypot(vel.x, vel.z);
            float spin = (entity.tickCount + partialTick) * Math.min(24.0f, speed * 38.0f);
            ps.mulPose(Axis.YP.rotationDegrees(yaw + spin));

            PoseStack.Pose pose = ps.last();
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));

            // Texture 32x16: left [0..0.5, 0..1] = top/bottom puck face, right [0.5..1.0, 0..1] = knurled side rim
            drawFrustum(pose, vc, 0.185f, 0.192f, 0.000f, 0.015f, 0.50f, 1.00f, 0.78f, 1.00f, light);
            drawFrustum(pose, vc, 0.192f, 0.192f, 0.015f, 0.075f, 0.50f, 1.00f, 0.18f, 0.78f, light);
            drawFrustum(pose, vc, 0.192f, 0.175f, 0.075f, 0.092f, 0.50f, 1.00f, 0.00f, 0.18f, light);
            drawDisk(pose, vc, 0.175f, 0.092f, true, 0.25f, 0.50f, 0.22f, light);
            drawDisk(pose, vc, 0.185f, 0.000f, false, 0.25f, 0.50f, 0.22f, light);

            ps.popPose();
            super.render(entity, yaw, partialTick, ps, buf, light);
        }
    }

    public static final class CurlingStoneRenderer extends EntityRenderer<CurlingStoneEntity> {
        private static final ResourceLocation RED_TEX = ChristmasSurvival.id("textures/entity/curling_stone_red.png");
        private static final ResourceLocation BLUE_TEX = ChristmasSurvival.id("textures/entity/curling_stone_blue.png");

        public CurlingStoneRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            this.shadowRadius = 0.34f;
        }

        @Override
        public ResourceLocation getTextureLocation(CurlingStoneEntity entity) {
            return entity.team() == 1 ? BLUE_TEX : RED_TEX;
        }

        @Override
        public void render(CurlingStoneEntity entity, float yaw, float partialTick, PoseStack ps, MultiBufferSource buf, int light) {
            ps.pushPose();
            Vec3 vel = entity.getDeltaMovement();
            float speed = (float) Math.hypot(vel.x, vel.z);
            float curlAngle = yaw + (speed > 0.01f ? (entity.tickCount + partialTick) * 3.2f : 0.0f);
            ps.mulPose(Axis.YP.rotationDegrees(curlAngle));

            PoseStack.Pose pose = ps.last();
            VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));

            // Texture 32x32 atlas:
            //   [0..0.5, 0..0.5]     = top/bottom speckled granite circle + chrome bolt center
            //   [0.5..1.0, 0..0.5]   = stone side wrap (upper granite dome, bold team band, lower running base)
            //   [0..0.5, 0.5..1.0]   = molded team handle surface
            //   [0.5..1.0, 0.5..1.0] = brushed chrome collar & bolt plate

            // 1. Bottom polished running rim bevel
            drawFrustum(pose, vc, 0.255f, 0.320f, 0.000f, 0.045f, 0.50f, 1.00f, 0.36f, 0.50f, light);
            // 2. Vertical colored striking band
            drawFrustum(pose, vc, 0.320f, 0.325f, 0.045f, 0.092f, 0.50f, 1.00f, 0.24f, 0.36f, light);
            drawFrustum(pose, vc, 0.325f, 0.320f, 0.092f, 0.138f, 0.50f, 1.00f, 0.14f, 0.24f, light);
            // 3. Upper granite rounded shoulder dome
            drawFrustum(pose, vc, 0.320f, 0.275f, 0.138f, 0.172f, 0.50f, 1.00f, 0.06f, 0.14f, light);
            drawFrustum(pose, vc, 0.275f, 0.215f, 0.172f, 0.194f, 0.50f, 1.00f, 0.00f, 0.06f, light);
            // 4. Top & bottom granite disks
            drawDisk(pose, vc, 0.215f, 0.194f, true, 0.25f, 0.25f, 0.23f, light);
            drawDisk(pose, vc, 0.255f, 0.000f, false, 0.25f, 0.25f, 0.23f, light);

            // 5. Chrome center mounting collar
            drawFrustum(pose, vc, 0.095f, 0.088f, 0.194f, 0.214f, 0.52f, 0.98f, 0.52f, 0.98f, light);
            drawDisk(pose, vc, 0.088f, 0.214f, true, 0.75f, 0.75f, 0.20f, light);

            // 6. Molded team-colored goose-neck handle
            //    Front riser post
            drawUvBox(pose, vc, -0.032f, 0.208f, 0.025f, 0.032f, 0.285f, 0.088f, 0.04f, 0.46f, 0.54f, 0.96f, light);
            //    Curved elbow bridge
            drawUvBox(pose, vc, -0.034f, 0.262f, -0.135f, 0.034f, 0.304f, 0.088f, 0.04f, 0.46f, 0.54f, 0.96f, light);
            //    Ergonomic rear grip knob
            drawUvBox(pose, vc, -0.038f, 0.258f, -0.168f, 0.038f, 0.308f, -0.132f, 0.04f, 0.46f, 0.54f, 0.96f, light);

            ps.popPose();
            super.render(entity, yaw, partialTick, ps, buf, light);
        }
    }

    private static void drawFrustum(PoseStack.Pose pose, VertexConsumer vc,
                                    float rBot, float rTop, float yBot, float yTop,
                                    float u0, float u1, float vTop, float vBot, int light) {
        float dy = yTop - yBot;
        float dr = rBot - rTop;
        float slopeLen = Mth.sqrt(dy * dy + dr * dr);
        float ny = slopeLen > 1e-5f ? dr / slopeLen : 0f;
        float nr = slopeLen > 1e-5f ? dy / slopeLen : 1f;

        for (int i = 0; i < SIDES; i++) {
            float a0 = (float) (2.0 * Math.PI * i / SIDES);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / SIDES);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float cm = Mth.cos((a0 + a1) * 0.5f);
            float sm = Mth.sin((a0 + a1) * 0.5f);

            // Tile texture cleanly twice around the 12-sided circumference for sharp pixel density
            float seg0 = (i % (SIDES / 2)) / (float) (SIDES / 2);
            float seg1 = ((i % (SIDES / 2)) + 1) / (float) (SIDES / 2);
            float su0 = Mth.lerp(seg0, u0, u1);
            float su1 = Mth.lerp(seg1, u0, u1);

            quad(pose, vc,
                    rBot * c0, yBot, rBot * s0, su0, vBot,
                    rBot * c1, yBot, rBot * s1, su1, vBot,
                    rTop * c1, yTop, rTop * s1, su1, vTop,
                    rTop * c0, yTop, rTop * s0, su0, vTop,
                    cm * nr, ny, sm * nr, light);
        }
    }

    private static void drawDisk(PoseStack.Pose pose, VertexConsumer vc,
                                 float radius, float y, boolean up,
                                 float uCenter, float vCenter, float uvRadius, int light) {
        float ny = up ? 1f : -1f;
        for (int i = 0; i < SIDES; i += 2) {
            float a0 = (float) (2.0 * Math.PI * i / SIDES);
            float a1 = (float) (2.0 * Math.PI * (i + 1) / SIDES);
            float a2 = (float) (2.0 * Math.PI * (i + 2) / SIDES);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float c2 = Mth.cos(a2), s2 = Mth.sin(a2);

            if (up) {
                quad(pose, vc,
                        0f, y, 0f, uCenter, vCenter,
                        radius * c2, y, radius * s2, uCenter + c2 * uvRadius, vCenter + s2 * uvRadius,
                        radius * c1, y, radius * s1, uCenter + c1 * uvRadius, vCenter + s1 * uvRadius,
                        radius * c0, y, radius * s0, uCenter + c0 * uvRadius, vCenter + s0 * uvRadius,
                        0f, ny, 0f, light);
            } else {
                quad(pose, vc,
                        0f, y, 0f, uCenter, vCenter,
                        radius * c0, y, radius * s0, uCenter + c0 * uvRadius, vCenter + s0 * uvRadius,
                        radius * c1, y, radius * s1, uCenter + c1 * uvRadius, vCenter + s1 * uvRadius,
                        radius * c2, y, radius * s2, uCenter + c2 * uvRadius, vCenter + s2 * uvRadius,
                        0f, ny, 0f, light);
            }
        }
    }

    private static void drawUvBox(PoseStack.Pose pose, VertexConsumer vc,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  float u0, float u1, float v0, float v1, int light) {
        quad(pose, vc, x0, y0, z1, u0, v1, x1, y0, z1, u1, v1, x1, y1, z1, u1, v0, x0, y1, z1, u0, v0, 0, 0, 1, light);
        quad(pose, vc, x1, y0, z0, u0, v1, x0, y0, z0, u1, v1, x0, y1, z0, u1, v0, x1, y1, z0, u0, v0, 0, 0, -1, light);
        quad(pose, vc, x1, y0, z1, u0, v1, x1, y0, z0, u1, v1, x1, y1, z0, u1, v0, x1, y1, z1, u0, v0, 1, 0, 0, light);
        quad(pose, vc, x0, y0, z0, u0, v1, x0, y0, z1, u1, v1, x0, y1, z1, u1, v0, x0, y1, z0, u0, v0, -1, 0, 0, light);
        quad(pose, vc, x0, y1, z1, u0, v1, x1, y1, z1, u1, v1, x1, y1, z0, u1, v0, x0, y1, z0, u0, v0, 0, 1, 0, light);
        quad(pose, vc, x0, y0, z0, u0, v1, x1, y0, z0, u1, v1, x1, y0, z1, u1, v0, x0, y0, z1, u0, v0, 0, -1, 0, light);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vc,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3,
                             float nx, float ny, float nz, int light) {
        vc.addVertex(pose, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u3, v3).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

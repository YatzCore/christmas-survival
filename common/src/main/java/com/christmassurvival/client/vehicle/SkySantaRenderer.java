package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.client.SleighGeometry;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.vehicle.SantaSleighPhysics;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Renders the nighttime Santa Easter Egg flyover in full 3D: our ornate 3D {@link SantaSleighModel}, a 3D Santa
 * Claus seated in the driver's bench waving as he flies, the Royal 5-Reindeer V-Team ({@link ReindeerModel})
 * galloping in a synchronized wave with glowing-nosed Rudolph leading, glowing golden reins, emissive side lanterns,
 * and a 3D twinkling golden stardust trail. Works cleanly in Vanilla, Sodium, and Iris shaders.
 */
public final class SkySantaRenderer {
    private static final ResourceLocation SLEIGH_TEX = ChristmasSurvival.id("textures/entity/santa_sleigh/santa_sleigh.png");
    private static final ResourceLocation SLEIGH_BODY = ChristmasSurvival.id("textures/entity/santa_sleigh/santa_sleigh_body.png");
    private static final ResourceLocation SLEIGH_EMISSIVE = ChristmasSurvival.id("textures/entity/santa_sleigh/santa_sleigh_emissive.png");
    private static final ResourceLocation REINDEER_TEX = ChristmasSurvival.id("textures/entity/santa_sleigh/reindeer.png");
    private static final ResourceLocation RUDOLPH_EMISSIVE = ChristmasSurvival.id("textures/entity/santa_sleigh/reindeer_rudolph_emissive.png");
    private static final ResourceLocation ROPE_TEX = ChristmasSurvival.id("textures/entity/sled/rope.png");
    /** Opaque white texel at u=0.99f (already bundled for sky rendering), shader-safe with vertex colours. */
    private static final ResourceLocation WHITE_TEX = ChristmasSurvival.id("textures/environment/sky_alpha_ramp.png");

    private static final float SKY_DISTANCE = 54.0f;
    private static final float SKY_SCALE = 1.60f;
    private static final int MOONLIGHT = LightTexture.pack(7, 15);

    private static SantaSleighModel sleighModel;
    private static ReindeerModel reindeerModel;

    private SkySantaRenderer() {}

    public static void render(PoseStack poseStack, Camera camera, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) return;

        float progress = ChristmasSeason.activeSleighProgress(level, partialTick);
        if (progress < 0f) return;

        float fade = SleighGeometry.passFadeAtProgress(progress);
        float blizzard = ChristmasSeason.getClientBlizzardIntensity();
        float vis = fade * (1.0f - 0.55f * blizzard) * (1.0f - 0.5f * level.getRainLevel(partialTick));
        if (vis < 0.04f) return;

        ensureModels(mc);
        if (sleighModel == null || reindeerModel == null) return;

        float[] dir = SleighGeometry.directionAtProgress(progress);
        float[] fwd = SleighGeometry.forwardAtProgress(progress);
        float yawDeg = (float) Math.toDegrees(Math.atan2(-fwd[0], fwd[2]));
        float horiz = (float) Math.hypot(fwd[0], fwd[2]);
        float pitchRad = (float) Math.atan2(-fwd[1], Math.max(0.001f, horiz));

        float ageTicks = (level.getGameTime() % 1_000_000L) + partialTick;
        float bob = Mth.sin(ageTicks * 0.14f) * 0.18f;
        float scale = SKY_SCALE * (0.35f + 0.65f * fade);

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        // Position high on the sky dome relative to the camera
        poseStack.translate(dir[0] * SKY_DISTANCE, dir[1] * SKY_DISTANCE + bob, dir[2] * SKY_DISTANCE);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yawDeg));
        poseStack.mulPose(Axis.XP.rotation(pitchRad));
        poseStack.mulPose(Axis.ZP.rotation(0.10f)); // gentle majestic bank
        poseStack.scale(scale, scale, scale);

        // 1. 3D Royal Sleigh (crimson body + gold/fur/trunk + glowing emissive lanterns & starlight runners)
        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        sleighModel.setLidOpenness(0f);
        sleighModel.swingFixtures(Mth.sin(ageTicks * 0.22f) * 0.18f, Mth.cos(ageTicks * 0.17f) * 0.12f, ageTicks);
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(SLEIGH_BODY)),
                MOONLIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.opaque(SantaSleighRenderer.UNDYED_ROYAL_RED));
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(SLEIGH_TEX)),
                MOONLIGHT, OverlayTexture.NO_OVERLAY, -1);
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(SLEIGH_EMISSIVE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();

        // 2. 3D Santa Claus sitting in the front seat holding the reins & waving!
        renderSantaDriver(poseStack, buffers, ageTicks);

        // 3. Royal 5-Reindeer V-Team galloping in a wave + glowing Rudolph nose + golden reins
        renderSkyReindeer(poseStack, buffers, pitchRad, ageTicks);

        // 4. 3D Twinkling Golden Stardust Trail streaming behind both runners
        renderStardustTrail(poseStack, buffers, ageTicks, vis);

        poseStack.popPose();
        buffers.endBatch();
    }

    private static void ensureModels(Minecraft mc) {
        if (sleighModel == null) {
            sleighModel = new SantaSleighModel(mc.getEntityModels().bakeLayer(SantaSleighModel.LAYER));
        }
        if (reindeerModel == null) {
            reindeerModel = new ReindeerModel(mc.getEntityModels().bakeLayer(ReindeerModel.LAYER));
        }
    }

    /** Crisp 3D Santa Claus figure seated in the front bench (coat, belt, white beard, rosy face, red hat, waving arm). */
    private static void renderSantaDriver(PoseStack poseStack, MultiBufferSource buffers, float ageTicks) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        poseStack.pushPose();
        poseStack.translate(0.0, 0.85, 0.45);
        PoseStack.Pose pose = poseStack.last();

        int red = FastColor.ARGB32.color(255, 198, 28, 34);
        int white = FastColor.ARGB32.color(255, 245, 245, 248);
        int belt = FastColor.ARGB32.color(255, 34, 30, 32);
        int gold = FastColor.ARGB32.color(255, 245, 200, 62);
        int skin = FastColor.ARGB32.color(255, 244, 198, 164);

        // Torso coat, white fur trim & black belt with gold buckle
        drawBox(vc, pose, -0.30f, 0.00f, -0.18f, 0.30f, 0.62f, 0.18f, red, MOONLIGHT);
        drawBox(vc, pose, -0.31f, 0.00f, -0.19f, 0.31f, 0.10f, 0.19f, white, MOONLIGHT);
        drawBox(vc, pose, -0.31f, 0.22f, -0.19f, 0.31f, 0.32f, 0.19f, belt, MOONLIGHT);
        drawBox(vc, pose, -0.08f, 0.21f, 0.18f, 0.08f, 0.33f, 0.21f, gold, MOONLIGHT);

        // Head, lush white beard, and Santa hat with pom-pom
        drawBox(vc, pose, -0.22f, 0.62f, -0.22f, 0.22f, 1.04f, 0.22f, skin, MOONLIGHT);
        drawBox(vc, pose, -0.24f, 0.50f, 0.12f, 0.24f, 0.78f, 0.28f, white, MOONLIGHT);   // beard
        drawBox(vc, pose, -0.25f, 0.98f, -0.25f, 0.25f, 1.08f, 0.25f, white, MOONLIGHT);  // hat brim
        drawBox(vc, pose, -0.21f, 1.08f, -0.21f, 0.21f, 1.32f, 0.18f, red, MOONLIGHT);    // hat crown
        drawBox(vc, pose, -0.09f, 1.24f, -0.34f, 0.09f, 1.40f, -0.16f, white, MOONLIGHT); // pom-pom

        // Left arm holding reins forward
        drawBox(vc, pose, 0.30f, 0.34f, -0.06f, 0.46f, 0.56f, 0.42f, red, MOONLIGHT);

        // Right arm cheerfully waving!
        poseStack.pushPose();
        poseStack.translate(-0.34, 0.52, 0.0);
        poseStack.mulPose(Axis.ZP.rotation(0.45f + Mth.sin(ageTicks * 0.28f) * 0.35f));
        PoseStack.Pose armPose = poseStack.last();
        drawBox(vc, armPose, -0.08f, 0.0f, -0.08f, 0.08f, 0.46f, 0.08f, red, MOONLIGHT);
        drawBox(vc, armPose, -0.09f, 0.42f, -0.09f, 0.09f, 0.52f, 0.09f, white, MOONLIGHT);
        poseStack.popPose();

        poseStack.popPose();
    }

    private static void renderSkyReindeer(PoseStack poseStack, MultiBufferSource buffers, float pitchRad, float ageTicks) {
        float gallopBase = ageTicks * 0.44f;
        Vec3[] anchors = new Vec3[5];

        for (int i = 0; i < 5; i++) {
            float[] tf = SantaSleighPhysics.reindeerTransform(i, 6f, pitchRad, 1.0f);
            float rx = tf[0], ry = tf[1], rz = tf[2];
            float yawOff = tf[3], pitchOff = tf[4];

            int row = i / 2;
            float phase = gallopBase + row * 1.25f + (i % 2) * 0.45f;
            float gallopBob = Mth.sin(phase) * 0.16f;
            anchors[i] = new Vec3(rx, ry + gallopBob + 0.95, rz - 0.1);

            poseStack.pushPose();
            poseStack.translate(rx, ry + gallopBob, rz);
            poseStack.mulPose(Axis.YP.rotationDegrees(-yawOff));
            poseStack.mulPose(Axis.XP.rotation(pitchOff));
            poseStack.scale(-1.0F, -1.0F, 1.0F);

            reindeerModel.poseGallop(phase, 1.25f, pitchOff, yawOff * Mth.DEG_TO_RAD, true);
            reindeerModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(REINDEER_TEX)),
                    MOONLIGHT, OverlayTexture.NO_OVERLAY, -1);

            if (i == 4) {
                reindeerModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(RUDOLPH_EMISSIVE)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
            }
            poseStack.popPose();
        }

        // Golden glowing reins
        VertexConsumer reinVc = buffers.getBuffer(RenderType.entityTranslucent(ROPE_TEX));
        PoseStack.Pose pose = poseStack.last();
        int goldColor = FastColor.ARGB32.color(230, 255, 218, 100);
        Vec3 dashLeft = new Vec3(0.55, 1.05, 1.50);
        Vec3 dashRight = new Vec3(-0.55, 1.05, 1.50);
        drawRein(reinVc, pose, dashLeft, anchors[0], goldColor);
        drawRein(reinVc, pose, dashRight, anchors[1], goldColor);
        drawRein(reinVc, pose, anchors[0], anchors[2], goldColor);
        drawRein(reinVc, pose, anchors[1], anchors[3], goldColor);
        drawRein(reinVc, pose, anchors[2], anchors[4], goldColor);
        drawRein(reinVc, pose, anchors[3], anchors[4], goldColor);
    }

    private static void renderStardustTrail(PoseStack poseStack, MultiBufferSource buffers, float ageTicks, float vis) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(WHITE_TEX));
        PoseStack.Pose pose = poseStack.last();
        for (int s = 0; s < 24; s++) {
            float frac = s / 24.0f;
            float side = (s % 2 == 0 ? 0.72f : -0.72f) + Mth.sin(ageTicks * 0.16f + s * 0.8f) * 0.25f;
            float tz = -1.75f - s * 0.65f;
            float ty = 0.25f + Mth.cos(ageTicks * 0.20f + s * 1.1f) * 0.28f - s * 0.02f;
            float twinkle = 0.45f + 0.55f * Mth.sin(ageTicks * 0.45f + s * 2.1f);
            float alpha = vis * (1.0f - frac) * twinkle * 0.85f;
            if (alpha < 0.03f) continue;
            float r = (0.09f + 0.09f * twinkle) * (1.0f - frac * 0.5f);
            int col = FastColor.ARGB32.color(Math.round(alpha * 255f), 255, 232, 140);
            drawBox(vc, pose, side - r, ty - r, tz - r, side + r, ty + r, tz + r, col, LightTexture.FULL_BRIGHT);
        }
    }

    private static void drawRein(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, int color) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-6) return;
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-6) side = d.cross(new Vec3(1, 0, 0));
        side = side.normalize().scale(0.028);
        Vec3 up = side.cross(d).normalize().scale(0.028);
        Vector3f n = new Vector3f(0f, 1f, 0f);
        addRibbon(vc, pose, a, b, side, n, color);
        addRibbon(vc, pose, a, b, up, n, color);
    }

    private static void addRibbon(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 w, Vector3f n, int color) {
        vtx(vc, pose, a.subtract(w), 0f, 0f, color, LightTexture.FULL_BRIGHT, n);
        vtx(vc, pose, a.add(w), 0f, 1f, color, LightTexture.FULL_BRIGHT, n);
        vtx(vc, pose, b.add(w), 1f, 1f, color, LightTexture.FULL_BRIGHT, n);
        vtx(vc, pose, b.subtract(w), 1f, 0f, color, LightTexture.FULL_BRIGHT, n);
    }

    private static void vtx(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, float u, float v, int color, int light, Vector3f n) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    private static void drawBox(VertexConsumer vc, PoseStack.Pose pose,
                                float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        float u = 0.99f, v = 0.5f;
        // +Y top
        quad(vc, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u, v, color, light, 0, 1, 0);
        // -Y bottom
        quad(vc, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u, v, color, light, 0, -1, 0);
        // +Z front
        quad(vc, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u, v, color, light, 0, 0, 1);
        // -Z back
        quad(vc, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u, v, color, light, 0, 0, -1);
        // +X left
        quad(vc, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u, v, color, light, 1, 0, 0);
        // -X right
        quad(vc, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u, v, color, light, -1, 0, 0);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u, float v, int color, int light, float nx, float ny, float nz) {
        vc.addVertex(pose, x0, y0, z0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x1, y1, z1).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x3, y3, z3).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

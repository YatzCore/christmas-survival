package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.SantaSleighEntity;
import com.christmassurvival.vehicle.SantaSleighPhysics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders Santa's Royal Flying Sleigh: dyed lacquered tub, ornate golden runners & scrollwork, animated 54-slot
 * rear trunk lid, physically swaying glowing brass lanterns, built-in royal bells, and the hybrid stardust-summoned
 * Royal 5-Reindeer V-Team (with glowing-nosed Rudolph at the point and golden glowing reins).
 */
public class SantaSleighRenderer extends EntityRenderer<SantaSleighEntity> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/santa_sleigh/santa_sleigh.png");
    private static final ResourceLocation BODY = ChristmasSurvival.id("textures/entity/santa_sleigh/santa_sleigh_body.png");
    private static final ResourceLocation EMISSIVE = ChristmasSurvival.id("textures/entity/santa_sleigh/santa_sleigh_emissive.png");
    private static final ResourceLocation REINDEER_TEX = ChristmasSurvival.id("textures/entity/santa_sleigh/reindeer.png");
    private static final ResourceLocation RUDOLPH_EMISSIVE = ChristmasSurvival.id("textures/entity/santa_sleigh/reindeer_rudolph_emissive.png");
    private static final ResourceLocation ROPE_TEX = ChristmasSurvival.id("textures/entity/sled/rope.png");

    public static final int UNDYED_ROYAL_RED = 0xB8141E;

    private final SantaSleighModel sleighModel;
    private final ReindeerModel reindeerModel;
    private final Map<SantaSleighEntity, SledRenderer.Bells> springs = new WeakHashMap<>();

    public SantaSleighRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.sleighModel = new SantaSleighModel(context.bakeLayer(SantaSleighModel.LAYER));
        this.reindeerModel = new ReindeerModel(context.bakeLayer(ReindeerModel.LAYER));
        this.shadowRadius = 1.15f;
    }

    @Override
    public void render(SantaSleighEntity sleigh, float entityYaw, float pt, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float yaw = Mth.rotLerp(pt, sleigh.yRotO, sleigh.getYRot());
        float pitch = sleigh.bodyPitch(pt);
        float roll = sleigh.bodyRoll(pt);
        float ageTicks = sleigh.tickCount + pt;

        // Gentle magical mid-air hover bob when airborne
        float hoverBob = !sleigh.effectGrounded() ? Mth.sin(ageTicks * 0.14f) * 0.08f : 0f;

        poseStack.pushPose();
        poseStack.translate(0.0, hoverBob, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotation(pitch));
        poseStack.mulPose(Axis.ZP.rotation(roll));

        float hurt = sleigh.getHurtTime() - pt;
        float damage = Math.max(0, sleigh.getDamage() - pt);
        if (hurt > 0) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * sleigh.getHurtDir()));
        }

        // --- 1. Draw the grand Royal Sleigh ---
        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        sleighModel.setLidOpenness(sleigh.lidOpenness(pt));
        SledRenderer.Bells spring = springs.computeIfAbsent(sleigh, s -> new SledRenderer.Bells());
        spring.update(sleigh, pt);
        sleighModel.swingFixtures(spring.fore.angle(pt), spring.side.angle(pt), ageTicks);

        int color = sleigh.getColor() == -1 ? UNDYED_ROYAL_RED : sleigh.getColor();
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)),
                light, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.opaque(color));
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                light, OverlayTexture.NO_OVERLAY, -1);
        // Fullbright emissive lanterns & starlight runner trim (glows at night & under Iris shaders!)
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(EMISSIVE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();

        // --- 2. Draw the hybrid stardust-summoned Royal 5-Reindeer V-Team + Golden Reins ---
        float summon = sleigh.summonProgress(pt);
        if (summon > 0.01f) {
            renderReindeerTeam(sleigh, pt, pitch, summon, ageTicks, poseStack, buffers, light);
        }

        poseStack.popPose();
        super.render(sleigh, entityYaw, pt, poseStack, buffers, light);
    }

    private void renderReindeerTeam(SantaSleighEntity sleigh, float pt, float flightPitch, float summon,
                                    float ageTicks, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float turnArc = sleigh.turnArc(pt);
        float gallopBase = sleigh.gallopPhase(pt);
        double speed = sleigh.observedVelocity().horizontalDistance();
        float intensity = (float) Math.min(1.5, speed / 1.1);
        boolean turbo = sleigh.isBoosting();
        boolean naughty = sleigh.isNaughtyPilot();

        Vec3[] harnessAnchors = new Vec3[5];

        for (int i = 0; i < 5; i++) {
            float[] tf = SantaSleighPhysics.reindeerTransform(i, turnArc, flightPitch, summon);
            float rx = tf[0], ry = tf[1], rz = tf[2];
            float yawOff = tf[3], pitchOff = tf[4], scale = tf[5];
            if (scale <= 0.02f) continue;

            int row = i / 2;
            float phase = gallopBase + row * 1.25f + (i % 2) * 0.45f;
            float gallopBob = Mth.sin(phase) * (0.06f + intensity * 0.12f);

            harnessAnchors[i] = new Vec3(rx, ry + gallopBob + 0.95, rz - 0.1);

            poseStack.pushPose();
            poseStack.translate(rx, ry + gallopBob, rz);
            poseStack.mulPose(Axis.YP.rotationDegrees(-yawOff));
            poseStack.mulPose(Axis.XP.rotation(pitchOff));
            poseStack.scale(-scale, -scale, scale);

            reindeerModel.poseGallop(phase, intensity, pitchOff, yawOff * Mth.DEG_TO_RAD, turbo);
            reindeerModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(REINDEER_TEX)),
                    light, OverlayTexture.NO_OVERLAY, -1);

            // Rudolph (index 4): glowing emissive ruby red nose (fiery orange-crimson flicker if Naughty pilot!)
            if (i == 4) {
                int noseColor = naughty
                        ? FastColor.ARGB32.color(255, 255, 95 + (int) (45 * Mth.sin(ageTicks * 0.7f)), 35)
                        : -1;
                reindeerModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(RUDOLPH_EMISSIVE)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, noseColor);
            }
            poseStack.popPose();
        }

        // Golden glowing reins from dash sides through rear pair -> mid pair -> Rudolph
        renderGoldenReins(harnessAnchors, summon, naughty, poseStack, buffers);
    }

    private void renderGoldenReins(Vec3[] anchors, float summon, boolean naughty, PoseStack poseStack, MultiBufferSource buffers) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(ROPE_TEX));
        PoseStack.Pose pose = poseStack.last();
        int alpha = Math.max(0, Math.min(255, Math.round(220f * summon)));
        int color = naughty
                ? FastColor.ARGB32.color(alpha, 235, 75, 45)
                : FastColor.ARGB32.color(alpha, 255, 215, 95);

        Vec3 dashLeft = new Vec3(0.55, 1.05, 1.50);
        Vec3 dashRight = new Vec3(-0.55, 1.05, 1.50);

        if (anchors[0] != null) drawRein(vc, pose, dashLeft, anchors[0], color);
        if (anchors[1] != null) drawRein(vc, pose, dashRight, anchors[1], color);
        if (anchors[0] != null && anchors[2] != null) drawRein(vc, pose, anchors[0], anchors[2], color);
        if (anchors[1] != null && anchors[3] != null) drawRein(vc, pose, anchors[1], anchors[3], color);
        if (anchors[2] != null && anchors[4] != null) drawRein(vc, pose, anchors[2], anchors[4], color);
        if (anchors[3] != null && anchors[4] != null) drawRein(vc, pose, anchors[3], anchors[4], color);
    }

    private static void drawRein(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, int color) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-6) return;
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-6) side = d.cross(new Vec3(1, 0, 0));
        side = side.normalize().scale(0.025);
        Vec3 up = side.cross(d).normalize().scale(0.025);
        Vector3f n1 = new Vector3f(0f, 1f, 0f);
        ribbon(vc, pose, a, b, side, n1, color);
        ribbon(vc, pose, a, b, up, n1, color);
    }

    private static void ribbon(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 w, Vector3f n, int color) {
        addV(vc, pose, a.subtract(w), 0f, 0f, color, n);
        addV(vc, pose, a.add(w), 0f, 1f, color, n);
        addV(vc, pose, b.add(w), 1f, 1f, color, n);
        addV(vc, pose, b.subtract(w), 1f, 0f, color, n);
    }

    private static void addV(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, float u, float v, int color, Vector3f n) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, n.x, n.y, n.z);
    }

    /** Keep rendering whenever the 5-reindeer V-team ahead of the sleigh is on screen. */
    @Override
    public boolean shouldRender(SantaSleighEntity sleigh, Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(sleigh, frustum, camX, camY, camZ)) return true;
        return frustum.isVisible(sleigh.getBoundingBox().inflate(10.0));
    }

    @Override
    public ResourceLocation getTextureLocation(SantaSleighEntity sleigh) {
        return TEXTURE;
    }
}

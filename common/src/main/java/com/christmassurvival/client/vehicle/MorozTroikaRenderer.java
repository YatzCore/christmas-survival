package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.moroz.MorozTroikaEntity;
import com.christmassurvival.entity.moroz.TroikaLayout;
import net.minecraft.client.model.geom.ModelPart;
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

public class MorozTroikaRenderer extends EntityRenderer<MorozTroikaEntity> {
    public static final ResourceLocation SLEIGH_TEX = ChristmasSurvival.id("textures/entity/troika/troika.png");
    public static final ResourceLocation SLEIGH_EMISSIVE = ChristmasSurvival.id("textures/entity/troika/troika_emissive.png");
    public static final ResourceLocation DUGA_TEX = ChristmasSurvival.id("textures/entity/troika/troika_duga.png");
    public static final ResourceLocation HORSES_TEX = ChristmasSurvival.id("textures/entity/troika/troika_horses.png");
    private static final ResourceLocation ROPE_TEX = ChristmasSurvival.id("textures/entity/sled/rope.png");

    private final TroikaSleighModel sleighModel;
    private final ModelPart dugaPart;
    private final TroikaHorseModel horseModel;

    public MorozTroikaRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.sleighModel = new TroikaSleighModel(context.bakeLayer(TroikaSleighModel.SLEIGH_LAYER));
        this.dugaPart = context.bakeLayer(TroikaSleighModel.DUGA_LAYER);
        this.horseModel = new TroikaHorseModel(context.bakeLayer(TroikaHorseModel.LAYER));
        this.shadowRadius = 1.3f;
    }

    @Override
    public boolean shouldRender(MorozTroikaEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(MorozTroikaEntity troika, float entityYaw, float pt, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float yaw = Mth.rotLerp(pt, troika.yRotO, troika.getYRot());
        float ageTicks = troika.tickCount + pt;
        float gallopBase = troika.gallopPhase(pt);
        float intensity = Mth.clamp(troika.getGallopSpeed() * 2.0f, 0.0f, 1.15f);
        float turnArc = troika.turnArc(pt);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));

        // 1. Sleigh hull & emissive frost lanterns
        poseStack.pushPose();
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        sleighModel.swayLanterns(ageTicks);
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(SLEIGH_TEX)),
                light, OverlayTexture.NO_OVERLAY, -1);
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(SLEIGH_EMISSIVE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();

        // 2. Three horses abreast + central painted duga arch
        Vec3[] anchors = new Vec3[TroikaLayout.HORSE_COUNT];
        for (int i = 0; i < TroikaLayout.HORSE_COUNT; i++) {
            float[] tf = TroikaLayout.horseTransform(i, turnArc, gallopBase);
            float hx = tf[0], hy = tf[1], hz = tf[2], hYaw = tf[3], hPhase = tf[4];
            anchors[i] = new Vec3(hx, hy + 1.15, hz + 0.15);

            poseStack.pushPose();
            poseStack.translate(hx, hy, hz);
            poseStack.mulPose(Axis.YP.rotationDegrees(-hYaw));
            poseStack.scale(-1.0f, -1.0f, 1.0f);
            horseModel.poseGallop(gallopBase + hPhase, intensity, hYaw * Mth.DEG_TO_RAD);
            horseModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(HORSES_TEX)),
                    light, OverlayTexture.NO_OVERLAY, -1);

            if (i == 0) {
                // Painted duga arch curves gracefully over the center korennik horse's shoulders
                poseStack.pushPose();
                poseStack.translate(0.0f, -0.78f, 0.35f);
                dugaPart.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(DUGA_TEX)),
                        light, OverlayTexture.NO_OVERLAY, -1);
                poseStack.popPose();
            }
            poseStack.popPose();
        }

        // 3. Crimson-gold reins from dashboard to all 3 horses
        renderReins(anchors, poseStack, buffers, light);

        poseStack.popPose();
        super.render(troika, entityYaw, pt, poseStack, buffers, light);
    }

    public static void renderReins(Vec3[] anchors, PoseStack poseStack, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(ROPE_TEX));
        PoseStack.Pose pose = poseStack.last();
        int goldColor = FastColor.ARGB32.color(255, 224, 178, 56);
        Vec3 dashLeft = new Vec3(0.55, 1.05, 1.50);
        Vec3 dashCenter = new Vec3(0.0, 1.08, 1.50);
        Vec3 dashRight = new Vec3(-0.55, 1.05, 1.50);
        if (anchors[0] != null) drawRein(vc, pose, dashCenter, anchors[0], goldColor, light);
        if (anchors.length > 1 && anchors[1] != null) drawRein(vc, pose, dashLeft, anchors[1], goldColor, light);
        if (anchors.length > 2 && anchors[2] != null) drawRein(vc, pose, dashRight, anchors[2], goldColor, light);
    }

    private static void drawRein(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, int color, int light) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-6) return;
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-6) side = d.cross(new Vec3(1, 0, 0));
        side = side.normalize().scale(0.022);
        Vec3 up = side.cross(d).normalize().scale(0.022);
        Vector3f n = new Vector3f(0f, 1f, 0f);
        ribbon(vc, pose, a, b, side, n, color, light);
        ribbon(vc, pose, a, b, up, n, color, light);
    }

    private static void ribbon(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 w, Vector3f n, int color, int light) {
        addV(vc, pose, a.subtract(w), 0f, 0f, color, light, n);
        addV(vc, pose, a.add(w), 0f, 1f, color, light, n);
        addV(vc, pose, b.add(w), 1f, 1f, color, light, n);
        addV(vc, pose, b.subtract(w), 1f, 0f, color, light, n);
    }

    private static void addV(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, float u, float v, int color, int light, Vector3f n) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    @Override
    public ResourceLocation getTextureLocation(MorozTroikaEntity entity) {
        return SLEIGH_TEX;
    }
}

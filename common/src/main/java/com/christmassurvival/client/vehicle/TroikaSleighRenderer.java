package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.vehicle.TroikaEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders the player-built Russian Troika sleigh, reusing {@link TroikaMesh} for the blue/gold hull,
 * painted duga arch above the center horse, and golden reins to up to three hitched horses.
 */
public class TroikaSleighRenderer extends EntityRenderer<TroikaEntity> {
    private final TroikaSleighModel sleighModel;
    private final ModelPart dugaPart;
    private final Map<TroikaEntity, SledRopes> ropes = new WeakHashMap<>();

    public TroikaSleighRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.sleighModel = new TroikaSleighModel(context.bakeLayer(TroikaSleighModel.SLEIGH_LAYER));
        this.dugaPart = context.bakeLayer(TroikaSleighModel.DUGA_LAYER);
        this.shadowRadius = 1.1f;
    }

    @Override
    public void render(TroikaEntity troika, float entityYaw, float pt, PoseStack poseStack, MultiBufferSource buffers, int light) {
        SledRopes r = ropes.computeIfAbsent(troika, s -> new SledRopes(true, 1.35, 0.45));
        r.tick(troika);
        r.render(troika, pt, poseStack, buffers);

        float yaw = Mth.rotLerp(pt, troika.yRotO, troika.getYRot());
        float pitch = troika.bodyPitch(pt);
        float roll = troika.bodyRoll(pt);
        float ageTicks = troika.tickCount + pt;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotation(pitch));
        poseStack.mulPose(Axis.ZP.rotation(roll));
        float hurt = troika.getHurtTime() - pt;
        float damage = Math.max(0, troika.getDamage() - pt);
        if (hurt > 0) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * troika.getHurtDir()));
        }

        // 1. Troika sleigh hull & glowing frost lanterns
        poseStack.pushPose();
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        sleighModel.swayLanterns(ageTicks);
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(MorozTroikaRenderer.SLEIGH_TEX)),
                light, OverlayTexture.NO_OVERLAY, -1);
        sleighModel.renderToBuffer(poseStack, buffers.getBuffer(RenderType.eyes(MorozTroikaRenderer.SLEIGH_EMISSIVE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
        poseStack.popPose();

        // 2. Duga arch above the center hitched horse + golden reins to all hitched horses
        List<Entity> team = troika.dogEntities();
        if (!team.isEmpty()) {
            double sx = Mth.lerp(pt, troika.xo, troika.getX());
            double sy = Mth.lerp(pt, troika.yo, troika.getY());
            double sz = Mth.lerp(pt, troika.zo, troika.getZ());

            // Render duga arch above horse 0 in world offset relative to troika entity origin
            Entity centerHorse = team.get(0);
            double hx = Mth.lerp(pt, centerHorse.xo, centerHorse.getX()) - sx;
            double hy = Mth.lerp(pt, centerHorse.yo, centerHorse.getY()) - sy;
            double hz = Mth.lerp(pt, centerHorse.zo, centerHorse.getZ()) - sz;
            float horseYaw = Mth.rotLerp(pt, centerHorse.yRotO, centerHorse.getYRot());

            poseStack.pushPose();
            poseStack.translate(hx, hy, hz);
            poseStack.mulPose(Axis.YP.rotationDegrees(-horseYaw));
            poseStack.scale(-1.0f, -1.0f, 1.0f);
            poseStack.translate(0.0f, -0.78f, 0.35f);
            dugaPart.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(MorozTroikaRenderer.DUGA_TEX)),
                    light, OverlayTexture.NO_OVERLAY, -1);
            poseStack.popPose();

            // Reins in sleigh-local rotated space
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            double yawRad = Math.toRadians(yaw);
            double cos = Math.cos(yawRad), sin = Math.sin(yawRad);
            Vec3[] anchors = new Vec3[Math.min(3, team.size())];
            for (int i = 0; i < anchors.length; i++) {
                Entity e = team.get(i);
                double dx = Mth.lerp(pt, e.xo, e.getX()) - sx;
                double dy = Mth.lerp(pt, e.yo, e.getY()) - sy + 1.15;
                double dz = Mth.lerp(pt, e.zo, e.getZ()) - sz;
                double lx = dx * cos + dz * sin;
                double lz = -dx * sin + dz * cos;
                anchors[i] = new Vec3(lx, dy, lz);
            }
            MorozTroikaRenderer.renderReins(anchors, poseStack, buffers, light);
            poseStack.popPose();
        }

        super.render(troika, entityYaw, pt, poseStack, buffers, light);
    }

    @Override
    public boolean shouldRender(TroikaEntity troika, Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(troika, frustum, camX, camY, camZ)) return true;
        return troika.shouldRender(camX, camY, camZ)
                && frustum.isVisible(troika.getBoundingBox().inflate(troika.dogEntities().isEmpty() ? 1.0 : 4.5));
    }

    @Override
    public ResourceLocation getTextureLocation(TroikaEntity troika) {
        return MorozTroikaRenderer.SLEIGH_TEX;
    }
}

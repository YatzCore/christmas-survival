package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.client.wearable.WearableSpring;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the sled tilted to the ground under it, with the boat-style hit wobble. Undyed slats show the painted
 * stripes; a dyed sled draws its slats again from a greyscale texture tinted with the dye colour.
 */
public class SledRenderer extends EntityRenderer<SledEntity> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/sled/sled.png");
    private static final ResourceLocation SLATS_TINT = ChristmasSurvival.id("textures/entity/sled/sled_slats_tint.png");

    private final SledModel model;
    private final Map<SledEntity, Bells> bells = new WeakHashMap<>();
    private final Map<SledEntity, SledRopes> ropes = new WeakHashMap<>();

    public SledRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SledModel(context.bakeLayer(SledModel.LAYER));
        this.shadowRadius = 0.6f;
    }

    @Override
    public void render(SledEntity sled, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        SledRopes r = ropes.computeIfAbsent(sled, s -> new SledRopes());
        r.tick(sled);
        r.render(sled, partialTick, poseStack, buffers);
        poseStack.pushPose();
        float yaw = Mth.rotLerp(partialTick, sled.yRotO, sled.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotation(sled.bodyPitch(partialTick)));
        poseStack.mulPose(Axis.ZP.rotation(sled.bodyRoll(partialTick)));
        float hurt = sled.getHurtTime() - partialTick;
        float damage = Math.max(0, sled.getDamage() - partialTick);
        if (hurt > 0) poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * sled.getHurtDir()));
        poseStack.scale(-1.0F, -1.0F, 1.0F);

        model.setupAnim(sled, 0, 0, sled.tickCount + partialTick, 0, 0);
        if (sled.hasBells()) {
            Bells b = bells.computeIfAbsent(sled, s -> new Bells());
            b.update(sled, partialTick);
            model.swingBells(b.fore.angle(partialTick), b.side.angle(partialTick));
        }
        model.renderToBuffer(poseStack, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        int color = sled.getColor();
        if (color != -1) {
            model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(SLATS_TINT)), light,
                    OverlayTexture.NO_OVERLAY, FastColor.ARGB32.opaque(color));
        }
        poseStack.popPose();
        super.render(sled, entityYaw, partialTick, poseStack, buffers, light);
    }

    /** Also draw while only the dog team (and its ropes) is on screen. */
    @Override
    public boolean shouldRender(SledEntity sled, net.minecraft.client.renderer.culling.Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(sled, frustum, camX, camY, camZ)) return true;
        return !sled.dogEntities().isEmpty() && frustum.isVisible(sled.getBoundingBox().inflate(6.0));
    }

    @Override
    public ResourceLocation getTextureLocation(SledEntity sled) {
        return TEXTURE;
    }

    /** Two damped springs per sled: fore-aft from changes of speed, sideways from turning (the sleigh shares it). */
    static final class Bells {
        final WearableSpring fore = new WearableSpring(0.9f);
        final WearableSpring side = new WearableSpring(0.9f);
        int lastTick = Integer.MIN_VALUE;
        float lastYaw;
        double lastSpeed;

        void update(SledEntity sled, float partialTick) {
            if (sled.tickCount == lastTick) return;
            int ticks = lastTick == Integer.MIN_VALUE ? 1 : Math.max(1, Math.min(20, sled.tickCount - lastTick));
            lastTick = sled.tickCount;
            double speed = sled.observedVelocity().horizontalDistance();
            float yaw = sled.getYRot();
            float turn = Mth.wrapDegrees(yaw - lastYaw);
            double accel = speed - lastSpeed;
            lastYaw = yaw;
            lastSpeed = speed;
            // jitter at speed keeps them ringing; braking throws them forward, turning swings them outward
            float jitter = (float) (speed * 0.25 * Math.sin(sled.tickCount * 1.7));
            fore.step(0, (float) (-accel * 6.0) + jitter, ticks);
            side.step(0, turn * 0.04f, ticks);
        }
    }
}

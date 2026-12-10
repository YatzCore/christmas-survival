package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.LedyankaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class LedyankaRenderer extends EntityRenderer<LedyankaEntity> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/ledyanka/ledyanka.png");
    private final LedyankaModel model;

    public LedyankaRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new LedyankaModel(context.bakeLayer(LedyankaModel.LAYER));
        this.shadowRadius = 0.45f;
    }

    @Override
    public void render(LedyankaEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotation(entity.bodyPitch(partialTick)));
        poseStack.mulPose(Axis.ZP.rotation(entity.bodyRoll(partialTick)));
        float hurt = entity.getHurtTime() - partialTick;
        float damage = Math.max(0, entity.getDamage() - partialTick);
        if (hurt > 0) poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * entity.getHurtDir()));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        model.renderToBuffer(poseStack, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LedyankaEntity entity) {
        return TEXTURE;
    }
}

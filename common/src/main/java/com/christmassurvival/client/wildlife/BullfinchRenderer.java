package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.BullfinchEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BullfinchRenderer extends MobRenderer<BullfinchEntity, BullfinchModel> {
    private static final ResourceLocation MALE = ChristmasSurvival.id("textures/entity/bullfinch_male.png");
    private static final ResourceLocation FEMALE = ChristmasSurvival.id("textures/entity/bullfinch_female.png");

    public BullfinchRenderer(EntityRendererProvider.Context context) {
        super(context, new BullfinchModel(context.bakeLayer(BullfinchModel.LAYER_LOCATION)), 0.22f);
    }

    @Override
    public void render(BullfinchEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        if (entity.isBaby()) {
            poseStack.scale(0.65f, 0.65f, 0.65f);
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BullfinchEntity entity) {
        return entity.getVariant() == 1 ? FEMALE : MALE;
    }
}

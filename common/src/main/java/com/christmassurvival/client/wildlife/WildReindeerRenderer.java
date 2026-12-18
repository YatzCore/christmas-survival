package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.WildReindeerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class WildReindeerRenderer extends MobRenderer<WildReindeerEntity, WildReindeerModel> {
    private static final ResourceLocation BROWN = ChristmasSurvival.id("textures/entity/reindeer_brown.png");
    private static final ResourceLocation GREY = ChristmasSurvival.id("textures/entity/reindeer_grey.png");
    private static final ResourceLocation WHITE = ChristmasSurvival.id("textures/entity/reindeer_white.png");

    public WildReindeerRenderer(EntityRendererProvider.Context context) {
        super(context, new WildReindeerModel(context.bakeLayer(WildReindeerModel.LAYER_LOCATION)), 0.65f);
    }

    @Override
    public void render(WildReindeerEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        if (entity.isBaby()) {
            poseStack.scale(0.55f, 0.55f, 0.55f);
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(WildReindeerEntity entity) {
        return switch (entity.getVariant()) {
            case 1 -> GREY;
            case 2 -> WHITE;
            default -> BROWN;
        };
    }
}

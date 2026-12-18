package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.NutcrackerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class NutcrackerRenderer extends MobRenderer<NutcrackerEntity, NutcrackerModel> {
    private static final ResourceLocation[] UNIFORMS = {
            ChristmasSurvival.id("textures/entity/nutcracker_red.png"),
            ChristmasSurvival.id("textures/entity/nutcracker_blue.png"),
            ChristmasSurvival.id("textures/entity/nutcracker_green.png"),
            ChristmasSurvival.id("textures/entity/nutcracker_purple.png"),
            ChristmasSurvival.id("textures/entity/nutcracker_white.png"),
            ChristmasSurvival.id("textures/entity/nutcracker_black.png"),
    };

    public NutcrackerRenderer(EntityRendererProvider.Context context) {
        super(context, new NutcrackerModel(context.bakeLayer(NutcrackerModel.LAYER_LOCATION)), 0.25f);
    }

    @Override
    protected void scale(NutcrackerEntity entity, com.mojang.blaze3d.vertex.PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.62f, 0.58f, 0.62f);
    }

    @Override
    public ResourceLocation getTextureLocation(NutcrackerEntity entity) {
        int idx = Math.max(0, Math.min(UNIFORMS.length - 1, entity.getUniformColor()));
        return UNIFORMS[idx];
    }
}

package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.moroz.SnegurochkaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SnegurochkaRenderer extends MobRenderer<SnegurochkaEntity, SnegurochkaModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/snegurochka.png");

    public SnegurochkaRenderer(EntityRendererProvider.Context context) {
        super(context, new SnegurochkaModel(context.bakeLayer(SnegurochkaModel.LAYER_LOCATION)), 0.45f);
    }

    @Override
    public ResourceLocation getTextureLocation(SnegurochkaEntity entity) {
        return TEXTURE;
    }
}

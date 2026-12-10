package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.moroz.DedMorozEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DedMorozRenderer extends MobRenderer<DedMorozEntity, DedMorozModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/ded_moroz.png");

    public DedMorozRenderer(EntityRendererProvider.Context context) {
        super(context, new DedMorozModel(context.bakeLayer(DedMorozModel.LAYER_LOCATION)), 0.6f);
    }

    @Override
    public ResourceLocation getTextureLocation(DedMorozEntity entity) {
        return TEXTURE;
    }
}

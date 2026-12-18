package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.WinterPeddlerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class WinterPeddlerRenderer extends MobRenderer<WinterPeddlerEntity, WinterPeddlerModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/winter_peddler.png");

    public WinterPeddlerRenderer(EntityRendererProvider.Context context) {
        super(context, new WinterPeddlerModel(context.bakeLayer(WinterPeddlerModel.LAYER_LOCATION)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(WinterPeddlerEntity entity) {
        return TEXTURE;
    }
}

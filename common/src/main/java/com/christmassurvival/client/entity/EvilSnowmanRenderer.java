package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.EvilSnowmanEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class EvilSnowmanRenderer extends MobRenderer<EvilSnowmanEntity, EvilSnowmanModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/evil_snowman.png");
    private static final RenderType EYES = RenderType.eyes(ChristmasSurvival.id("textures/entity/evil_snowman_eyes.png"));

    public EvilSnowmanRenderer(EntityRendererProvider.Context context) {
        super(context, new EvilSnowmanModel(context.bakeLayer(EvilSnowmanModel.LAYER_LOCATION)), 0.55f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(EvilSnowmanEntity entity) {
        return TEXTURE;
    }
}

package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.KrampusEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class KrampusRenderer extends MobRenderer<KrampusEntity, KrampusModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/krampus.png");
    private static final RenderType EYES = RenderType.eyes(ChristmasSurvival.id("textures/entity/krampus_eyes.png"));

    public KrampusRenderer(EntityRendererProvider.Context context) {
        super(context, new KrampusModel(context.bakeLayer(KrampusModel.LAYER_LOCATION)), 0.75f);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(KrampusEntity entity) {
        return TEXTURE;
    }
}

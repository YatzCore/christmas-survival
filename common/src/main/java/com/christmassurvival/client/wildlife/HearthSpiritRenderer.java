package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.HearthSpiritEntity;
import com.christmassurvival.entity.wildlife.HearthSpiritRules;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class HearthSpiritRenderer extends MobRenderer<HearthSpiritEntity, HearthSpiritModel> {
    private static final ResourceLocation DOMOVOI = ChristmasSurvival.id("textures/entity/domovoi.png");
    private static final ResourceLocation BANNIK = ChristmasSurvival.id("textures/entity/bannik.png");

    public HearthSpiritRenderer(EntityRendererProvider.Context context) {
        super(context, new HearthSpiritModel(context.bakeLayer(HearthSpiritModel.LAYER_LOCATION)), 0.30f);
    }

    @Override
    public ResourceLocation getTextureLocation(HearthSpiritEntity entity) {
        return entity.spiritKind() == HearthSpiritRules.Kind.BANNIK ? BANNIK : DOMOVOI;
    }
}

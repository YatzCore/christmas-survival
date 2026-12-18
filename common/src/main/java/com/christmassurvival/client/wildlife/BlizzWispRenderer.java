package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.BlizzWispEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class BlizzWispRenderer extends MobRenderer<BlizzWispEntity, BlizzWispModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/blizz_wisp.png");

    public BlizzWispRenderer(EntityRendererProvider.Context context) {
        super(context, new BlizzWispModel(context.bakeLayer(BlizzWispModel.LAYER_LOCATION)), 0.3f);
    }

    @Override
    public ResourceLocation getTextureLocation(BlizzWispEntity entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(BlizzWispEntity entity, BlockPos pos) {
        return 12;
    }

    @Override
    protected RenderType getRenderType(BlizzWispEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }
}

package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.FriendlySnowmanEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class FriendlySnowmanRenderer extends MobRenderer<FriendlySnowmanEntity, FriendlySnowmanModel> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/friendly_snowman.png");

    public FriendlySnowmanRenderer(EntityRendererProvider.Context context) {
        super(context, new FriendlySnowmanModel(context.bakeLayer(FriendlySnowmanModel.LAYER_LOCATION)), 0.45f);
    }

    @Override
    public ResourceLocation getTextureLocation(FriendlySnowmanEntity entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(FriendlySnowmanEntity entity, BlockPos pos) {
        if (entity.getHeldProp() == com.christmassurvival.entity.wildlife.FriendlySnowmanRules.HeldProp.LANTERN) {
            return Math.max(10, super.getBlockLightLevel(entity, pos));
        }
        return super.getBlockLightLevel(entity, pos);
    }
}

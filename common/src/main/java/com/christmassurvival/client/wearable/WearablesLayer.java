package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

/** Draws the 3D festive wearables on players and armor stands (third person, inventory, armor stands). */
public class WearablesLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public WearablesLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        WearableModels.bake(models);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        WearableRenderer.renderAll(poseStack, buffers, light, entity, getParentModel(), partialTick);
    }
}

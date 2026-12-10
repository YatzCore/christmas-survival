package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.LedyankaEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;

public class LedyankaModel extends EntityModel<LedyankaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ChristmasSurvival.id("ledyanka"), "main");
    private final ModelPart root;

    public LedyankaModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
    }

    @Override
    public void setupAnim(LedyankaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(poseStack, buffer, light, overlay, color);
    }
}

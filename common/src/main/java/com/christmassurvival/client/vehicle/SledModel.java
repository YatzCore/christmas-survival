package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;

/** The sled from {@link SledMesh}: frame, runners, slats, backrest, and the optional Sled Bells strap. */
public class SledModel extends EntityModel<SledEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ChristmasSurvival.id("sled"), "main");

    private final ModelPart root;
    private final ModelPart bells;
    private final ModelPart[] bell = new ModelPart[3];

    public SledModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.bells = root.getChild("bells");
        for (int i = 0; i < bell.length; i++) bell[i] = bells.getChild("bell" + i);
    }

    @Override
    public void setupAnim(SledEntity sled, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        bells.visible = sled.hasBells();
    }

    /** Swings the bells: {@code fore} about the strap (fore-aft), {@code side} sideways, radians. */
    public void swingBells(float fore, float side) {
        for (int i = 0; i < bell.length; i++) {
            float lag = 1f + 0.18f * i;
            bell[i].xRot = fore * lag;
            bell[i].zRot = side * (2f - lag);
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(poseStack, buffer, light, overlay, color);
    }
}

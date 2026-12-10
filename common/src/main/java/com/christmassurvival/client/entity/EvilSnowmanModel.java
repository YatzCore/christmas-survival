package com.christmassurvival.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.EvilSnowmanEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class EvilSnowmanModel extends EntityModel<EvilSnowmanEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ChristmasSurvival.id("evil_snowman"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart upperBody;
    private final ModelPart lowerBody;
    private final ModelPart leftArm;
    private final ModelPart rightArm;

    public EvilSnowmanModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.upperBody = root.getChild("upper_body");
        this.lowerBody = root.getChild("lower_body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Lower snow ball (y = 12..24)
        root.addOrReplaceChild("lower_body",
                CubeListBuilder.create().texOffs(0, 36).addBox(-6.0f, -12.0f, -6.0f, 12.0f, 12.0f, 12.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 24.0f, 0.0f));

        // Upper snow ball + crimson scarf (y = 3..13)
        PartDefinition upper = root.addOrReplaceChild("upper_body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-5.0f, -10.0f, -5.0f, 10.0f, 10.0f, 10.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 13.0f, 0.0f));
        upper.addOrReplaceChild("scarf",
                CubeListBuilder.create().texOffs(64, 0).addBox(-5.5f, -10.5f, -5.5f, 11.0f, 2.0f, 11.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        // Head + crooked top hat
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 3.0f, 0.0f));
        head.addOrReplaceChild("hat_brim",
                CubeListBuilder.create().texOffs(64, 16).addBox(-5.0f, -9.0f, -5.0f, 10.0f, 1.0f, 10.0f, CubeDeformation.NONE),
                PartPose.rotation(0.0f, 0.0f, -0.12f));
        head.addOrReplaceChild("hat_top",
                CubeListBuilder.create().texOffs(64, 30).addBox(-3.5f, -14.0f, -3.5f, 7.0f, 5.0f, 7.0f, CubeDeformation.NONE),
                PartPose.rotation(0.0f, 0.0f, -0.12f));

        // Jagged stick arms
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(64, 46).addBox(0.0f, -1.0f, -1.0f, 10.0f, 2.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(5.0f, 5.0f, 0.0f, 0.0f, 0.0f, 0.35f));

        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(64, 46).addBox(-10.0f, -1.0f, -1.0f, 10.0f, 2.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-5.0f, 5.0f, 0.0f, 0.0f, 0.0f, -0.35f));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(EvilSnowmanEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        this.head.xRot = headPitch * ((float) Math.PI / 180f);
        this.upperBody.yRot = netHeadYaw * 0.25f * ((float) Math.PI / 180f);
        float sway = Mth.sin(limbSwing * 0.6662f) * 0.4f * limbSwingAmount;
        this.leftArm.zRot = 0.35f + sway;
        this.rightArm.zRot = -0.35f + sway;
        this.lowerBody.zRot = Mth.cos(limbSwing * 0.6662f) * 0.08f * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

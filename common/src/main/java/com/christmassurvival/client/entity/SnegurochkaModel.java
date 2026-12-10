package com.christmassurvival.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.moroz.SnegurochkaEntity;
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

public class SnegurochkaModel extends EntityModel<SnegurochkaEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("snegurochka"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public SnegurochkaModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 0.0f, 0.0f));
        // Sky-blue kokoshnik crown with silver pearls
        head.addOrReplaceChild("kokoshnik",
                CubeListBuilder.create().texOffs(32, 0).addBox(-5.0f, -12.5f, -3.5f, 10.0f, 5.0f, 2.0f, CubeDeformation.NONE),
                PartPose.ZERO);
        // Long golden braid down her back
        head.addOrReplaceChild("braid",
                CubeListBuilder.create().texOffs(56, 0).addBox(-1.0f, -2.0f, 3.8f, 2.0f, 12.0f, 2.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        // Ice-blue velvet & white ermine sarafan/shuba
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0f, 0.0f, -2.5f, 8.0f, 12.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 0.0f, 0.0f));
        body.addOrReplaceChild("skirt",
                CubeListBuilder.create().texOffs(0, 33).addBox(-4.5f, 11.0f, -3.0f, 9.0f, 9.0f, 6.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(32, 16).addBox(0.0f, -1.0f, -2.0f, 3.5f, 11.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(4.0f, 1.0f, 0.0f));
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 16).addBox(-3.5f, -1.0f, -2.0f, 3.5f, 11.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(-4.0f, 1.0f, 0.0f));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(48, 16).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(2.0f, 12.0f, 0.0f));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(48, 16).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(-2.0f, 12.0f, 0.0f));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SnegurochkaEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        this.head.xRot = headPitch * ((float) Math.PI / 180f);
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662f) * 0.7f * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662f + (float) Math.PI) * 0.7f * limbSwingAmount;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.6662f + (float) Math.PI) * 0.55f * limbSwingAmount;
        this.rightArm.xRot = Mth.cos(limbSwing * 0.6662f) * 0.55f * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

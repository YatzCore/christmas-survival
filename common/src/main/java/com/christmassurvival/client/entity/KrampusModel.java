package com.christmassurvival.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.KrampusEntity;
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

public class KrampusModel extends EntityModel<KrampusEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ChristmasSurvival.id("krampus"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public KrampusModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Towering demonic head with curved ram horns anchored directly into the skull
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, -9.0f, -4.5f, 9.0f, 9.0f, 9.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, -6.0f, 0.0f));

        PartDefinition leftHornBase = head.addOrReplaceChild("left_horn_base",
                CubeListBuilder.create().texOffs(36, 0).addBox(-1.2f, -5.0f, -1.5f, 3.0f, 6.0f, 3.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(3.5f, -7.8f, -0.5f, -0.25f, 0.0f, 0.42f));
        leftHornBase.addOrReplaceChild("left_horn_tip",
                CubeListBuilder.create().texOffs(48, 0).addBox(-0.8f, -5.0f, -1.0f, 2.0f, 5.5f, 2.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.3f, -4.4f, 0.0f, -0.55f, 0.0f, 0.25f));

        PartDefinition rightHornBase = head.addOrReplaceChild("right_horn_base",
                CubeListBuilder.create().texOffs(36, 0).addBox(-1.8f, -5.0f, -1.5f, 3.0f, 6.0f, 3.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-3.5f, -7.8f, -0.5f, -0.25f, 0.0f, -0.42f));
        rightHornBase.addOrReplaceChild("right_horn_tip",
                CubeListBuilder.create().texOffs(48, 0).addBox(-1.2f, -5.0f, -1.0f, 2.0f, 5.5f, 2.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-0.3f, -4.4f, 0.0f, -0.55f, 0.0f, -0.25f));

        head.addOrReplaceChild("beard",
                CubeListBuilder.create().texOffs(36, 10).addBox(-3.5f, -1.0f, -5.0f, 7.0f, 5.0f, 2.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        // Broad tattered crimson Santa-coat torso
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 18).addBox(-6.0f, 0.0f, -4.0f, 12.0f, 16.0f, 8.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, -6.0f, 0.0f));

        // Muscular furry arms (right arm holds birch/chain staff)
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(40, 18).addBox(0.0f, -2.0f, -2.5f, 5.0f, 16.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(6.0f, -4.0f, 0.0f));

        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(40, 18).addBox(-5.0f, -2.0f, -2.5f, 5.0f, 16.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(-6.0f, -4.0f, 0.0f));
        rightArm.addOrReplaceChild("switch_staff",
                CubeListBuilder.create().texOffs(56, 36).addBox(-3.5f, 11.0f, -14.0f, 2.0f, 2.0f, 18.0f, CubeDeformation.NONE),
                PartPose.rotation(0.2f, 0.0f, 0.0f));

        // Tall cloven legs
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 42).addBox(-2.5f, 0.0f, -2.5f, 5.0f, 14.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(3.2f, 10.0f, 0.0f));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(20, 42).addBox(-2.5f, 0.0f, -2.5f, 5.0f, 14.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(-3.2f, 10.0f, 0.0f));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(KrampusEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        this.head.xRot = headPitch * ((float) Math.PI / 180f);

        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662f) * 1.1f * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662f + (float) Math.PI) * 1.1f * limbSwingAmount;

        this.leftArm.xRot = Mth.cos(limbSwing * 0.6662f + (float) Math.PI) * 0.9f * limbSwingAmount;
        this.rightArm.xRot = Mth.cos(limbSwing * 0.6662f) * 0.9f * limbSwingAmount - 0.35f;

        this.body.zRot = Mth.sin(ageInTicks * 0.06f) * 0.02f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

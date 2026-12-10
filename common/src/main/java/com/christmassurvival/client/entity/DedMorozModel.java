package com.christmassurvival.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.moroz.DedMorozEntity;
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

public class DedMorozModel extends EntityModel<DedMorozEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("ded_moroz"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public DedMorozModel(ModelPart root) {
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

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, -2.0f, 0.0f));
        // Tall boyar velvet hat with silver fur cuff
        head.addOrReplaceChild("hat_cuff",
                CubeListBuilder.create().texOffs(32, 0).addBox(-4.5f, -9.5f, -4.5f, 9.0f, 3.0f, 9.0f, new CubeDeformation(0.25f)),
                PartPose.ZERO);
        head.addOrReplaceChild("hat_crown",
                CubeListBuilder.create().texOffs(68, 0).addBox(-4.0f, -13.0f, -4.0f, 8.0f, 4.0f, 8.0f, CubeDeformation.NONE),
                PartPose.ZERO);
        // Long flowing snow-white beard
        head.addOrReplaceChild("beard",
                CubeListBuilder.create().texOffs(100, 0).addBox(-3.5f, -1.0f, -4.6f, 7.0f, 9.0f, 2.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        // Regal ankle-length royal blue & silver-trimmed shuba coat
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-5.0f, 0.0f, -3.5f, 10.0f, 14.0f, 7.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, -2.0f, 0.0f));
        body.addOrReplaceChild("fur_collar",
                CubeListBuilder.create().texOffs(34, 16).addBox(-5.5f, -0.5f, -4.0f, 11.0f, 3.0f, 8.0f, new CubeDeformation(0.2f)),
                PartPose.ZERO);
        body.addOrReplaceChild("robe_skirt",
                CubeListBuilder.create().texOffs(72, 16).addBox(-5.5f, 14.0f, -4.0f, 11.0f, 10.0f, 8.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 38).addBox(0.0f, -2.0f, -2.5f, 4.5f, 13.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(5.0f, 0.0f, 0.0f));

        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(0, 38).addBox(-4.5f, -2.0f, -2.5f, 4.5f, 13.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(-5.0f, 0.0f, 0.0f));
        // Crystal Posokh frost staff held upright in right hand
        rightArm.addOrReplaceChild("posokh_shaft",
                CubeListBuilder.create().texOffs(40, 35).addBox(-3.0f, -12.0f, -4.5f, 1.5f, 28.0f, 1.5f, CubeDeformation.NONE),
                PartPose.rotation(0.15f, 0.0f, 0.0f));
        rightArm.addOrReplaceChild("posokh_finial",
                CubeListBuilder.create().texOffs(46, 38).addBox(-4.0f, -16.0f, -5.5f, 3.5f, 4.5f, 3.5f, CubeDeformation.NONE),
                PartPose.rotation(0.15f, 0.0f, 0.0f));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(20, 38).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(2.4f, 12.0f, 0.0f));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(20, 38).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(-2.4f, 12.0f, 0.0f));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(DedMorozEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180f);
        this.head.xRot = headPitch * ((float) Math.PI / 180f);
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662f) * 0.7f * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662f + (float) Math.PI) * 0.7f * limbSwingAmount;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.6662f + (float) Math.PI) * 0.6f * limbSwingAmount;
        this.rightArm.xRot = Mth.cos(limbSwing * 0.6662f) * 0.4f * limbSwingAmount - 0.25f;
        this.body.zRot = Mth.sin(ageInTicks * 0.05f) * 0.015f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

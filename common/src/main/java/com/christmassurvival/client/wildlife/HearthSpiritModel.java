package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.HearthSpiritEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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

/**
 * Tiny bearded Slavic folklore spirit model shared by Domovoi (felt cap & peasant tunic)
 * and Bannik (birch-leaf crown & steam-towel wrap).
 */
public class HearthSpiritModel extends EntityModel<HearthSpiritEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("hearth_spirit"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public HearthSpiritModel(ModelPart root) {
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

        // Compact 14px-tall cozy spirit (feet at Y=24)
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.0f, -5.0f, -3.0f, 6.0f, 5.0f, 6.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 15.0f, 0.0f));
        head.addOrReplaceChild("hat",
                CubeListBuilder.create().texOffs(24, 0).addBox(-3.5f, -7.5f, -3.5f, 7.0f, 3.0f, 7.0f, CubeDeformation.NONE),
                PartPose.ZERO);
        head.addOrReplaceChild("beard",
                CubeListBuilder.create().texOffs(0, 12).addBox(-3.0f, -1.0f, -3.5f, 6.0f, 5.0f, 2.0f, CubeDeformation.NONE),
                PartPose.ZERO);

        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(16, 12).addBox(-3.5f, 0.0f, -2.5f, 7.0f, 6.0f, 5.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 15.0f, 0.0f));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(40, 12).addBox(0.0f, -0.5f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offset(3.5f, 15.5f, 0.0f));
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(40, 12).mirror().addBox(-2.0f, -0.5f, -1.0f, 2.0f, 5.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offset(-3.5f, 15.5f, 0.0f));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 20).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offset(1.5f, 21.0f, 0.0f));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 20).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 3.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offset(-1.5f, 21.0f, 0.0f));

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(HearthSpiritEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        head.yRot = Mth.clamp(netHeadYaw * Mth.DEG_TO_RAD, -0.7f, 0.7f);
        head.xRot = Mth.clamp(headPitch * Mth.DEG_TO_RAD, -0.4f, 0.4f);

        float walk = Mth.cos(limbSwing * 1.1f) * 1.1f * limbSwingAmount;
        leftLeg.xRot = walk;
        rightLeg.xRot = -walk;
        leftArm.xRot = -walk * 0.7f + Mth.sin(ageInTicks * 0.08f) * 0.05f;
        rightArm.xRot = walk * 0.7f - Mth.sin(ageInTicks * 0.08f) * 0.05f;
        body.y = 15.0f + Mth.abs(Mth.sin(ageInTicks * 0.12f)) * 0.25f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

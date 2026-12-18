package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.NutcrackerEntity;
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
 * Toy-soldier Nutcracker Guardian 3D model with tall shako hat, hinged clacking jaw,
 * toy saber, marching boots, and a spinning brass wind-up key on its back.
 */
public class NutcrackerModel extends EntityModel<NutcrackerEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("nutcracker"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart windKey;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public NutcrackerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        ModelPart body = root.getChild("body");
        this.windKey = body.getChild("wind_key");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -7.0f, -3.5f, 7.0f, 6.0f, 7.0f),
                PartPose.offset(0.0f, 6.0f, 0.0f));
        head.addOrReplaceChild("jaw",
                CubeListBuilder.create().texOffs(28, 0).addBox(-2.5f, -1.5f, -3.8f, 5.0f, 2.0f, 3.0f),
                PartPose.ZERO);
        head.addOrReplaceChild("shako",
                CubeListBuilder.create().texOffs(0, 14).addBox(-4.0f, -13.0f, -4.0f, 8.0f, 6.0f, 8.0f),
                PartPose.ZERO);

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-4.0f, 0.0f, -2.5f, 8.0f, 10.0f, 5.0f)
                        .texOffs(32, 14).addBox(-5.0f, -0.5f, -2.5f, 10.0f, 2.0f, 5.0f, new CubeDeformation(0.15f)),
                PartPose.offset(0.0f, 5.0f, 0.0f));
        body.addOrReplaceChild("wind_key",
                CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-0.5f, -0.5f, 0.0f, 1.0f, 1.0f, 3.0f)
                        .texOffs(46, 5).addBox(-2.0f, -2.5f, 2.5f, 4.0f, 5.0f, 1.0f),
                PartPose.offset(0.0f, 4.0f, 2.5f));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(26, 28).addBox(0.0f, -1.0f, -1.5f, 3.0f, 9.0f, 3.0f),
                PartPose.offset(4.2f, 6.0f, 0.0f));

        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(26, 28).mirror().addBox(-3.0f, -1.0f, -1.5f, 3.0f, 9.0f, 3.0f),
                PartPose.offset(-4.2f, 6.0f, 0.0f));
        rightArm.addOrReplaceChild("saber",
                CubeListBuilder.create()
                        .texOffs(40, 28).addBox(-2.0f, 6.5f, -8.5f, 1.0f, 2.0f, 8.0f)
                        .texOffs(40, 22).addBox(-2.5f, 5.5f, -2.0f, 2.0f, 4.0f, 1.0f),
                PartPose.ZERO);

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 44).addBox(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                PartPose.offset(2.0f, 15.0f, 0.0f));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 44).mirror().addBox(-1.5f, 0.0f, -1.5f, 3.0f, 8.0f, 3.0f),
                PartPose.offset(-2.0f, 15.0f, 0.0f));
        root.addOrReplaceChild("plinth",
                CubeListBuilder.create().texOffs(0, 44).addBox(-4.5f, 22.8f, -3.5f, 9.0f, 1.2f, 7.0f),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(NutcrackerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        // Exaggerate head & brass wind-up key slightly for an unmistakable wooden toy-figurine silhouette
        head.xScale = 1.18f;
        head.yScale = 1.12f;
        head.zScale = 1.18f;
        windKey.xScale = 1.35f;
        windKey.yScale = 1.35f;
        windKey.zScale = 1.35f;

        if (!entity.isWound()) {
            // Crisp frozen statue pose
            head.yRot = 0.0f;
            head.xRot = 0.0f;
            jaw.y = 0.0f;
            leftArm.xRot = 0.0f;
            rightArm.xRot = -0.35f;
            leftLeg.xRot = 0.0f;
            rightLeg.xRot = 0.0f;
            return;
        }

        head.yRot = Mth.clamp(netHeadYaw * Mth.DEG_TO_RAD, -0.6f, 0.6f);
        head.xRot = Mth.clamp(headPitch * Mth.DEG_TO_RAD, -0.4f, 0.4f);

        float march = Mth.cos(limbSwing * 1.1f) * 0.95f * Math.min(1.0f, limbSwingAmount * 1.4f);
        leftLeg.xRot = march;
        rightLeg.xRot = -march;
        leftArm.xRot = -march * 0.85f;

        int atk = entity.getAttackTicks();
        if (atk > 0) {
            float swing = Mth.sin((10 - atk) * 0.35f) * 1.45f;
            rightArm.xRot = -0.6f - swing;
            jaw.y = Mth.abs(Mth.sin(atk * 0.8f)) * 1.4f;
        } else {
            rightArm.xRot = -0.35f + march * 0.7f;
            jaw.y = 0.0f;
        }

        windKey.zRot = ageInTicks * 0.14f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

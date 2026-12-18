package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.BullfinchEntity;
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
 * Plump round Bullfinch (Снегирь) 3D model with flapping wings, tail, legs, and sheltered tuck pose.
 */
public class BullfinchModel extends EntityModel<BullfinchEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("bullfinch"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftWing;
    private final ModelPart rightWing;
    private final ModelPart tail;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public BullfinchModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.leftWing = root.getChild("left_wing");
        this.rightWing = root.getChild("right_wing");
        this.tail = root.getChild("tail");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Plump round torso
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.5f, -2.0f, -3.0f, 5.0f, 4.0f, 6.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 20.0f, 0.0f));

        // Round head with black cap + short conical beak
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 11).addBox(-2.0f, -3.5f, -2.0f, 4.0f, 3.5f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 18.8f, -2.0f));
        head.addOrReplaceChild("beak",
                CubeListBuilder.create().texOffs(17, 11).addBox(-0.75f, -1.6f, -3.2f, 1.5f, 1.2f, 1.4f, CubeDeformation.NONE),
                PartPose.ZERO);

        root.addOrReplaceChild("left_wing",
                CubeListBuilder.create().texOffs(22, 0).addBox(0.0f, -0.5f, -2.0f, 1.0f, 3.0f, 4.5f, CubeDeformation.NONE),
                PartPose.offset(2.4f, 18.6f, 0.2f));
        root.addOrReplaceChild("right_wing",
                CubeListBuilder.create().texOffs(22, 0).mirror().addBox(-1.0f, -0.5f, -2.0f, 1.0f, 3.0f, 4.5f, CubeDeformation.NONE),
                PartPose.offset(-2.4f, 18.6f, 0.2f));

        root.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(17, 15).addBox(-1.5f, -0.4f, 0.0f, 3.0f, 1.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0f, 20.0f, 2.8f, -0.18f, 0.0f, 0.0f));

        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(0, 20).addBox(-0.5f, 0.0f, -0.5f, 1.0f, 2.0f, 1.0f, CubeDeformation.NONE),
                PartPose.offset(1.0f, 22.0f, 0.2f));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 20).addBox(-0.5f, 0.0f, -0.5f, 1.0f, 2.0f, 1.0f, CubeDeformation.NONE),
                PartPose.offset(-1.0f, 22.0f, 0.2f));

        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(BullfinchEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;

        if (entity.isSheltered()) {
            // Tucked down cozy ball against the blizzard
            body.y = 21.2f;
            head.y = 20.3f;
            head.z = -1.3f;
            leftWing.y = 19.8f;
            rightWing.y = 19.8f;
            leftWing.zRot = 0.08f;
            rightWing.zRot = -0.08f;
            tail.xRot = -0.05f;
        } else if (entity.isFlying()) {
            body.y = 20.0f;
            head.y = 18.8f;
            head.z = -2.0f;
            leftWing.y = 18.6f;
            rightWing.y = 18.6f;
            float flapAngle = Mth.cos(ageInTicks * 1.15f) * 0.95f + 0.55f;
            leftWing.zRot = -flapAngle;
            rightWing.zRot = flapAngle;
            tail.xRot = -0.15f + Mth.sin(ageInTicks * 0.4f) * 0.12f;
        } else {
            body.y = 20.0f + Mth.abs(Mth.sin(limbSwing * 1.5f)) * limbSwingAmount * 0.8f;
            head.y = 18.8f + Mth.sin(ageInTicks * 0.14f) * 0.15f;
            head.z = -2.0f;
            leftWing.y = 18.6f;
            rightWing.y = 18.6f;
            leftWing.zRot = 0.08f;
            rightWing.zRot = -0.08f;
            tail.xRot = -0.22f + Mth.sin(ageInTicks * 0.18f) * 0.08f;
        }
        leftLeg.xRot = entity.isFlying() ? 0.55f : Mth.cos(limbSwing * 1.2f) * 0.8f * limbSwingAmount;
        rightLeg.xRot = entity.isFlying() ? 0.55f : Mth.cos(limbSwing * 1.2f + Mth.PI) * 0.8f * limbSwingAmount;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

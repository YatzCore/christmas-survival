package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.FriendlySnowmanEntity;
import com.christmassurvival.entity.wildlife.FriendlySnowmanRules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * Cozy Customizable Friendly Snowman 3D model with toggleable Carrot nose, Coal buttons, Stick arms,
 * dyeable Knit Scarf, Bucket / Ushanka / Santa Hat, and held Broom or Lantern.
 */
public class FriendlySnowmanModel extends EntityModel<FriendlySnowmanEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("friendly_snowman"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart carrot;
    private final ModelPart coalFace;
    private final ModelPart coalButtons;
    private final ModelPart scarf;
    private final ModelPart hatBucket;
    private final ModelPart hatUshanka;
    private final ModelPart hatSanta;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart propBroom;
    private final ModelPart propLantern;

    private int scarfColor = -1;

    public FriendlySnowmanModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.carrot = head.getChild("carrot");
        this.coalFace = head.getChild("coal_face");
        this.hatBucket = head.getChild("hat_bucket");
        this.hatUshanka = head.getChild("hat_ushanka");
        this.hatSanta = head.getChild("hat_santa");
        ModelPart torso = root.getChild("torso");
        this.coalButtons = torso.getChild("coal_buttons");
        this.scarf = torso.getChild("scarf");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.propBroom = rightArm.getChild("broom");
        this.propLantern = rightArm.getChild("lantern");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("base",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6f, -12f, -6f, 12f, 12f, 12f),
                PartPose.offset(0f, 24f, 0f));

        PartDefinition torso = root.addOrReplaceChild("torso",
                CubeListBuilder.create().texOffs(0, 24).addBox(-5f, -10f, -5f, 10f, 10f, 10f),
                PartPose.offset(0f, 13f, 0f));
        torso.addOrReplaceChild("coal_buttons",
                CubeListBuilder.create()
                        .texOffs(40, 24).addBox(-1f, -8f, -5.6f, 2f, 2f, 1f)
                        .texOffs(40, 24).addBox(-1f, -5f, -5.6f, 2f, 2f, 1f),
                PartPose.ZERO);
        torso.addOrReplaceChild("scarf",
                CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-4.8f, -10.6f, -4.8f, 9.6f, 2.2f, 9.6f)
                        .texOffs(40, 64).addBox(1.5f, -9f, -5.4f, 2.5f, 6f, 1.2f),
                PartPose.ZERO);

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 44).addBox(-4f, -8f, -4f, 8f, 8f, 8f),
                PartPose.offset(0f, 3f, 0f));
        head.addOrReplaceChild("carrot",
                CubeListBuilder.create().texOffs(48, 24).addBox(-1f, -4f, -7.5f, 2f, 2f, 4f),
                PartPose.ZERO);
        head.addOrReplaceChild("coal_face",
                CubeListBuilder.create()
                        .texOffs(40, 24).addBox(-2.5f, -6f, -4.4f, 1.5f, 1.5f, 0.8f)
                        .texOffs(40, 24).addBox(1f, -6f, -4.4f, 1.5f, 1.5f, 0.8f)
                        .texOffs(40, 24).addBox(-2f, -2.5f, -4.4f, 4f, 1f, 0.8f),
                PartPose.ZERO);
        head.addOrReplaceChild("hat_bucket",
                CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-4.5f, -9.2f, -4.5f, 9f, 1.5f, 9f)
                        .texOffs(64, 12).addBox(-3.5f, -14.5f, -3.5f, 7f, 5.5f, 7f),
                PartPose.offsetAndRotation(0f, 0f, 0f, -0.06f, 0f, 0.08f));
        head.addOrReplaceChild("hat_ushanka",
                CubeListBuilder.create()
                        .texOffs(64, 26).addBox(-4.5f, -10.5f, -4.5f, 9f, 4f, 9f)
                        .texOffs(64, 40).addBox(-5f, -7f, -2f, 1.5f, 5f, 4f)
                        .texOffs(64, 40).addBox(3.5f, -7f, -2f, 1.5f, 5f, 4f),
                PartPose.ZERO);
        head.addOrReplaceChild("hat_santa",
                CubeListBuilder.create()
                        .texOffs(0, 80).addBox(-4.5f, -9f, -4.5f, 9f, 2f, 9f)
                        .texOffs(40, 80).addBox(-3.5f, -13f, -3.5f, 7f, 4f, 7f)
                        .texOffs(72, 80).addBox(-1.5f, -15f, -1.5f, 3f, 2f, 3f),
                PartPose.ZERO);

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(40, 30).addBox(0f, -1f, -1f, 8f, 1.5f, 1.5f),
                PartPose.offset(4.5f, 6f, 0f));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(40, 30).mirror().addBox(-8f, -1f, -1f, 8f, 1.5f, 1.5f),
                PartPose.offset(-4.5f, 6f, 0f));
        rightArm.addOrReplaceChild("broom",
                CubeListBuilder.create()
                        .texOffs(40, 34).addBox(-7.5f, -7f, -2f, 1f, 16f, 1f)
                        .texOffs(48, 34).addBox(-9f, 8f, -3.5f, 4f, 4f, 4f),
                PartPose.ZERO);
        rightArm.addOrReplaceChild("lantern",
                CubeListBuilder.create()
                        .texOffs(64, 50).addBox(-8.5f, 1f, -2.5f, 3f, 4f, 3f),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(FriendlySnowmanEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        head.yRot = Mth.clamp(netHeadYaw * Mth.DEG_TO_RAD, -0.7f, 0.7f);
        head.xRot = Mth.clamp(headPitch * Mth.DEG_TO_RAD, -0.35f, 0.35f);

        carrot.visible = entity.hasCarrot();
        boolean coal = entity.hasCoal();
        coalFace.visible = coal;
        coalButtons.visible = coal;
        boolean arms = entity.hasArms();
        leftArm.visible = arms;
        rightArm.visible = arms;

        scarfColor = entity.getScarfColor();
        scarf.visible = false; // Rendered tinted in second pass when >= 0

        FriendlySnowmanRules.HatType hat = entity.getHat();
        hatBucket.visible = hat == FriendlySnowmanRules.HatType.BUCKET;
        hatUshanka.visible = hat == FriendlySnowmanRules.HatType.USHANKA;
        hatSanta.visible = hat == FriendlySnowmanRules.HatType.SANTA_HAT;

        FriendlySnowmanRules.HeldProp prop = entity.getHeldProp();
        propBroom.visible = arms && prop == FriendlySnowmanRules.HeldProp.BROOM;
        propLantern.visible = arms && prop == FriendlySnowmanRules.HeldProp.LANTERN;

        int wave = entity.getWaveTicks();
        if (wave > 0) {
            leftArm.zRot = -0.85f + Mth.sin(ageInTicks * 0.55f) * 0.45f;
        } else {
            leftArm.zRot = 0.35f + Mth.sin(ageInTicks * 0.06f) * 0.04f;
        }
        rightArm.zRot = -0.32f - Mth.sin(ageInTicks * 0.06f) * 0.04f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        root.render(poseStack, buffer, packedLight, packedOverlay, color);
        if (scarfColor >= 0) {
            scarf.visible = true;
            poseStack.pushPose();
            root.getChild("torso").translateAndRotate(poseStack);
            scarf.render(poseStack, buffer, packedLight, packedOverlay, FastColor.ARGB32.opaque(scarfColor));
            poseStack.popPose();
            scarf.visible = false;
        }
    }
}

package com.christmassurvival.client.wildlife;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.wildlife.WildReindeerEntity;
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
 * Articulated Wild Reindeer (Олень) 3D model matching Santa's flying reindeer silhouette,
 * with toggleable antlers, snow-pawing animation, and aurora hoof prance.
 */
public class WildReindeerModel extends EntityModel<WildReindeerEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("reindeer"), "main");

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart antlerLeft;
    private final ModelPart antlerRight;
    private final ModelPart rudolphNose;
    private final ModelPart saddle;
    private final ModelPart collar;
    private final ModelPart tail;
    private final ModelPart legFL;
    private final ModelPart legFLLower;
    private final ModelPart legFR;
    private final ModelPart legFRLower;
    private final ModelPart legBL;
    private final ModelPart legBLLower;
    private final ModelPart legBR;
    private final ModelPart legBRLower;

    public WildReindeerModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.antlerLeft = head.getChild("antler_left");
        this.antlerRight = head.getChild("antler_right");
        this.rudolphNose = head.getChild("rudolph_nose");
        this.saddle = root.getChild("saddle");
        this.collar = neck.getChild("collar");
        this.tail = root.getChild("tail");
        this.legFL = root.getChild("leg_fl");
        this.legFLLower = legFL.getChild("leg_fl_lower");
        this.legFR = root.getChild("leg_fr");
        this.legFRLower = legFR.getChild("leg_fr_lower");
        this.legBL = root.getChild("leg_bl");
        this.legBLLower = legBL.getChild("leg_bl_lower");
        this.legBR = root.getChild("leg_br");
        this.legBRLower = legBR.getChild("leg_br_lower");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Standard Y-down entity origin at Y=24 (feet at 24)
        root.addOrReplaceChild("torso",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0f, -18.0f, -8.0f, 8.0f, 8.0f, 16.0f, CubeDeformation.NONE)
                        .texOffs(48, 0).addBox(-3.0f, -11.0f, -6.0f, 6.0f, 1.0f, 12.0f, CubeDeformation.NONE)
                        .texOffs(38, 24).addBox(-4.5f, -18.5f, -5.0f, 9.0f, 9.0f, 4.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, 24.0f, 0.0f));

        PartDefinition neck = root.addOrReplaceChild("neck",
                CubeListBuilder.create()
                        .texOffs(84, 0).addBox(-2.5f, -7.0f, -2.5f, 5.0f, 8.0f, 5.0f, CubeDeformation.NONE)
                        .texOffs(86, 24).addBox(-3.0f, -2.0f, -3.0f, 6.0f, 2.0f, 6.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0f, 8.0f, -6.0f, 0.35f, 0.0f, 0.0f));

        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(62, 24).addBox(-3.0f, -5.0f, -4.0f, 6.0f, 5.0f, 6.0f, CubeDeformation.NONE)
                        .texOffs(16, 36).addBox(-2.0f, -3.0f, -7.0f, 4.0f, 3.0f, 3.0f, CubeDeformation.NONE)
                        .texOffs(16, 43).addBox(-3.0f, -4.0f, 1.0f, 1.0f, 2.0f, 2.0f, CubeDeformation.NONE)
                        .texOffs(22, 43).addBox(2.0f, -4.0f, 1.0f, 1.0f, 2.0f, 2.0f, CubeDeformation.NONE),
                PartPose.offset(0.0f, -7.0f, -1.0f));

        head.addOrReplaceChild("antler_left",
                CubeListBuilder.create()
                        .texOffs(62, 36).addBox(-0.5f, -5.0f, -0.5f, 1.0f, 5.0f, 1.0f)
                        .texOffs(28, 43).addBox(-1.0f, -7.0f, -0.5f, 1.0f, 3.0f, 1.0f)
                        .texOffs(0, 43).addBox(-0.5f, -4.0f, -3.5f, 1.0f, 1.0f, 3.0f)
                        .texOffs(42, 43).addBox(-2.0f, -6.0f, 0.5f, 1.0f, 2.0f, 1.0f),
                PartPose.offsetAndRotation(-2.0f, -5.0f, -1.0f, 0.15f, 0.0f, -0.25f));

        head.addOrReplaceChild("antler_right",
                CubeListBuilder.create()
                        .texOffs(66, 36).addBox(-0.5f, -5.0f, -0.5f, 1.0f, 5.0f, 1.0f)
                        .texOffs(32, 43).addBox(0.0f, -7.0f, -0.5f, 1.0f, 3.0f, 1.0f)
                        .texOffs(8, 43).addBox(-0.5f, -4.0f, -3.5f, 1.0f, 1.0f, 3.0f)
                        .texOffs(46, 43).addBox(1.0f, -6.0f, 0.5f, 1.0f, 2.0f, 1.0f),
                PartPose.offsetAndRotation(2.0f, -5.0f, -1.0f, 0.15f, 0.0f, 0.25f));

        head.addOrReplaceChild("rudolph_nose",
                CubeListBuilder.create().texOffs(114, 36).addBox(-1.0f, -2.5f, -8.0f, 2.0f, 2.0f, 2.0f),
                PartPose.ZERO);

        neck.addOrReplaceChild("collar",
                CubeListBuilder.create().texOffs(0, 48).addBox(-3.2f, -2.5f, -3.2f, 6.4f, 2.0f, 6.4f, new CubeDeformation(0.1f)),
                PartPose.ZERO);

        root.addOrReplaceChild("saddle",
                CubeListBuilder.create().texOffs(28, 48).addBox(-4.3f, -18.5f, -4.0f, 8.6f, 2.5f, 8.0f, new CubeDeformation(0.15f)),
                PartPose.offset(0.0f, 24.0f, 0.0f));

        root.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(70, 36).addBox(-1.5f, -1.0f, 0.0f, 3.0f, 2.0f, 3.0f),
                PartPose.offsetAndRotation(0.0f, 8.0f, 8.0f, 0.4f, 0.0f, 0.0f));

        PartDefinition legFL = root.addOrReplaceChild("leg_fl",
                CubeListBuilder.create().texOffs(110, 24).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.0f, 2.0f),
                PartPose.offset(-2.5f, 13.0f, -5.5f));
        legFL.addOrReplaceChild("leg_fl_lower",
                CubeListBuilder.create().texOffs(30, 36).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 6.0f, 2.0f),
                PartPose.offset(0.0f, 5.0f, 0.0f));

        PartDefinition legFR = root.addOrReplaceChild("leg_fr",
                CubeListBuilder.create().texOffs(118, 24).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.0f, 2.0f),
                PartPose.offset(2.5f, 13.0f, -5.5f));
        legFR.addOrReplaceChild("leg_fr_lower",
                CubeListBuilder.create().texOffs(38, 36).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 6.0f, 2.0f),
                PartPose.offset(0.0f, 5.0f, 0.0f));

        PartDefinition legBL = root.addOrReplaceChild("leg_bl",
                CubeListBuilder.create().texOffs(0, 36).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.0f, 2.0f),
                PartPose.offset(-2.5f, 13.0f, 5.5f));
        legBL.addOrReplaceChild("leg_bl_lower",
                CubeListBuilder.create().texOffs(46, 36).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 6.0f, 2.0f),
                PartPose.offset(0.0f, 5.0f, 0.0f));

        PartDefinition legBR = root.addOrReplaceChild("leg_br",
                CubeListBuilder.create().texOffs(8, 36).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.0f, 2.0f),
                PartPose.offset(2.5f, 13.0f, 5.5f));
        legBR.addOrReplaceChild("leg_br_lower",
                CubeListBuilder.create().texOffs(54, 36).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 6.0f, 2.0f),
                PartPose.offset(0.0f, 5.0f, 0.0f));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(WildReindeerEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        boolean showAntlers = !entity.isBaby() && entity.hasAntlers();
        antlerLeft.visible = showAntlers;
        antlerRight.visible = showAntlers;
        saddle.visible = entity.isSaddled();
        boolean hasGear = !entity.christmassurvival$getPetGear().isEmpty();
        collar.visible = hasGear;
        rudolphNose.visible = com.christmassurvival.wearable.ModWearables.REINDEER_TACK != null
                && entity.christmassurvival$getPetGear().is(com.christmassurvival.wearable.ModWearables.REINDEER_TACK.get());

        float amp = Math.min(0.95f, limbSwingAmount * 1.35f);
        float stride1 = Mth.cos(limbSwing * 0.6662f);
        float stride2 = Mth.sin(limbSwing * 1.3324f);
        float stride2Cos = Mth.cos(limbSwing * 1.3324f);
        float breath = Mth.sin(ageInTicks * 0.09f);
        float idleLook = Mth.sin(ageInTicks * 0.045f) * 0.05f;

        float walkFL = stride1 * amp;
        float walkFR = Mth.cos(limbSwing * 0.6662f + Mth.PI) * amp;

        legFL.xRot = walkFL;
        legFR.xRot = walkFR;
        legBL.xRot = walkFR;
        legBR.xRot = walkFL;
        legFLLower.xRot = Math.max(0f, -walkFL) * 0.55f;
        legFRLower.xRot = Math.max(0f, -walkFR) * 0.55f;
        legBLLower.xRot = Math.max(0f, -walkFR) * 0.55f;
        legBRLower.xRot = Math.max(0f, -walkFL) * 0.55f;

        // Whole-body gallop bounce, rock & subtle lateral sway (clearly visible in both 1st and 3rd person)
        root.y = -Math.abs(stride2) * 1.15f * amp;
        root.xRot = stride2Cos * 0.048f * amp;
        root.zRot = stride1 * 0.032f * amp;

        // Athletic neck & head counter-bob + living idle breathing/look
        neck.xRot = 0.40f + breath * 0.025f + stride2Cos * 0.16f * amp;
        neck.yRot = idleLook * 0.45f;
        neck.zRot = stride1 * 0.055f * amp;

        head.yRot = Mth.clamp(netHeadYaw * Mth.DEG_TO_RAD, -0.7f, 0.7f) + idleLook * 0.55f + stride1 * 0.045f * amp;
        head.xRot = Mth.clamp(headPitch * Mth.DEG_TO_RAD, -0.5f, 0.5f) - Mth.cos(limbSwing * 1.3324f - 0.5f) * 0.12f * amp + breath * 0.02f;
        head.zRot = -stride1 * 0.045f * amp;

        if (entity.getPawTicks() > 0) {
            float t = ageInTicks * 0.65f;
            root.y = 0.6f;
            root.xRot = 0.06f;
            neck.xRot = 1.05f + Mth.sin(t) * 0.1f;
            legFR.xRot = -0.65f + Mth.sin(t * 1.4f) * 0.45f;
            legFRLower.xRot = 0.7f;
        } else if (entity.getPranceTicks() > 0) {
            float p = ageInTicks * 0.55f;
            root.y = -Math.abs(Mth.sin(p)) * 1.5f;
            legFL.xRot = -0.55f + Mth.sin(p) * 0.45f;
            legFR.xRot = -0.55f + Mth.sin(p + Mth.PI) * 0.45f;
            legFLLower.xRot = 0.65f;
            legFRLower.xRot = 0.65f;
            neck.xRot = 0.20f + Mth.sin(p * 2f) * 0.10f;
            head.xRot -= Mth.cos(p * 2f) * 0.08f;
        }
        tail.xRot = 0.4f + Mth.sin(ageInTicks * 0.15f) * 0.1f + Math.abs(stride1) * 0.15f * amp;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.entity.WinterPeddlerEntity;
import net.minecraft.client.model.HierarchicalModel;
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
 * Custom folklore model for the Winter Peddler (Коробейник):
 * sheepskin Shuba, tall crimson fur Ushanka, rosy bearded face, and strapped Wooden Peddler Tray (Короб)
 * overflowing with festive trinkets & ribbons.
 */
public class WinterPeddlerModel extends HierarchicalModel<WinterPeddlerEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("winter_peddler"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tray;

    public WinterPeddlerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.tray = root.getChild("tray");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Head + Nose + Tall Crimson Fur Ushanka
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0f, -10.0f, -4.0f, 8.0f, 10.0f, 8.0f),
                PartPose.offset(0.0f, 0.0f, 0.0f));
        head.addOrReplaceChild("nose",
                CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-1.0f, -3.0f, -6.0f, 2.0f, 4.0f, 2.0f),
                PartPose.ZERO);
        head.addOrReplaceChild("ushanka",
                CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-5.0f, -12.0f, -5.0f, 10.0f, 6.0f, 10.0f, new CubeDeformation(0.05f)),
                PartPose.ZERO);

        // Sheepskin Shuba Coat Body
        root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.0f, 0.0f, -3.0f, 8.0f, 12.0f, 6.0f, new CubeDeformation(0.45f)),
                PartPose.offset(0.0f, 0.0f, 0.0f));

        // Arms gently holding the strapped Wooden Peddler Tray
        root.addOrReplaceChild("arms",
                CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-7.5f, 1.0f, -2.5f, 3.5f, 8.0f, 4.0f)
                        .texOffs(28, 34).mirror().addBox(4.0f, 1.0f, -2.5f, 3.5f, 8.0f, 4.0f),
                PartPose.offsetAndRotation(0.0f, 1.5f, -0.5f, -0.58f, 0.0f, 0.0f));

        // Strapped Wooden Peddler Tray (Короб) + overflowing colorful baubles & ribbons
        PartDefinition tray = root.addOrReplaceChild("tray",
                CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-6.0f, 6.0f, -9.0f, 12.0f, 4.0f, 6.0f),
                PartPose.offset(0.0f, 0.0f, 0.0f));
        tray.addOrReplaceChild("trinkets",
                CubeListBuilder.create()
                        .texOffs(36, 52).addBox(-5.0f, 3.5f, -8.2f, 10.0f, 3.0f, 4.4f),
                PartPose.ZERO);

        // Legs & Valenki Felt Boots
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(44, 34).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f),
                PartPose.offset(-2.0f, 12.0f, 0.0f));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(44, 34).mirror().addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f),
                PartPose.offset(2.0f, 12.0f, 0.0f));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(WinterPeddlerEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662f) * 1.15f * limbSwingAmount;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662f + Mth.PI) * 1.15f * limbSwingAmount;
        // Subtle joyful bounce of the strapped tray as he walks
        this.tray.y = Math.abs(Mth.sin(limbSwing * 0.6662f)) * 0.6f * limbSwingAmount;
    }
}

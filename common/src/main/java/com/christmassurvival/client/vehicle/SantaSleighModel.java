package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.SantaSleighEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Santa's Royal Flying Sleigh model from {@link SantaSleighMesh}: ornate body, golden curled runners, 2 wide velvet
 * benches, rear 54-slot trunk with hinged animated lid, physically swinging brass lanterns, and 5 golden bells.
 */
public class SantaSleighModel extends EntityModel<SantaSleighEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ChristmasSurvival.id("santa_sleigh"), "main");

    private final ModelPart root;
    private final ModelPart trunkLid;
    private final ModelPart lanternLeft;
    private final ModelPart lanternRight;
    private final ModelPart[] bells = new ModelPart[5];

    public SantaSleighModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.trunkLid = root.getChild("trunk_lid");
        this.lanternLeft = root.getChild("lantern_left");
        this.lanternRight = root.getChild("lantern_right");
        ModelPart bellsGroup = root.getChild("bells");
        for (int i = 0; i < bells.length; i++) {
            bells[i] = bellsGroup.getChild("bell" + i);
        }
    }

    @Override
    public void setupAnim(SantaSleighEntity sleigh, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    /** Animates the 54-slot rear trunk lid (0 = closed, 1 = wide open ~78 deg). */
    public void setLidOpenness(float openness) {
        float eased = 1f - (1f - openness) * (1f - openness) * (1f - openness);
        trunkLid.xRot = eased * (78f * Mth.DEG_TO_RAD);
    }

    /** Physically swings both side lanterns and all 5 front bells using inertia spring angles (radians). */
    public void swingFixtures(float fore, float side, float ageTicks) {
        float gentleSway = Mth.sin(ageTicks * 0.12f) * 0.04f;
        lanternLeft.xRot = Mth.clamp(fore * 0.9f, -0.55f, 0.55f);
        lanternLeft.zRot = Mth.clamp(side * 1.1f + gentleSway, -0.55f, 0.55f);
        lanternRight.xRot = Mth.clamp(fore * 0.9f, -0.55f, 0.55f);
        lanternRight.zRot = Mth.clamp(side * 1.1f - gentleSway, -0.55f, 0.55f);
        for (int i = 0; i < bells.length; i++) {
            float lag = 1f + 0.12f * i;
            bells[i].xRot = fore * lag;
            bells[i].zRot = side * (1.8f - lag * 0.5f);
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(poseStack, buffer, light, overlay, color);
    }
}

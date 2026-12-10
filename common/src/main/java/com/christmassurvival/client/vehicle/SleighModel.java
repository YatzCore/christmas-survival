package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.SleighEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * The cutter sleigh from {@link SleighMesh}: body, dash scroll, runners, benches (or the chest), the optional Sled
 * Bells strap, and the rigging: shafts for one animal or a pole with a neck yoke for a pair, swung about the dash.
 */
public class SleighModel extends EntityModel<SleighEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ChristmasSurvival.id("sleigh"), "main");
    public static final ModelLayerLocation CHEST_LAYER = new ModelLayerLocation(ChristmasSurvival.id("chest_sleigh"), "main");

    private final ModelPart root;
    private final ModelPart shafts;
    private final ModelPart pole;
    private final ModelPart bells;
    private final ModelPart[] bell = new ModelPart[4];

    public SleighModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.shafts = root.getChild("shafts");
        this.pole = root.getChild("pole");
        this.bells = root.getChild("bells");
        for (int i = 0; i < bell.length; i++) bell[i] = bells.getChild("bell" + i);
    }

    @Override
    public void setupAnim(SleighEntity sleigh, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        bells.visible = sleigh.hasBells();
    }

    /**
     * Shows the shafts for one animal, the pole for two (nothing for none), aimed {@code yawRelDeg} right of the
     * nose (vanilla sign) and {@code pitchDeg} relative to the body (vanilla sign: negative = up).
     */
    public void setRigging(int animals, float yawRelDeg, float pitchDeg) {
        shafts.visible = animals == 1;
        pole.visible = animals >= 2;
        // the renderer flips x and y: +yRot swings the tip to the sleigh's right, +xRot lifts it
        for (ModelPart p : new ModelPart[]{shafts, pole}) {
            p.yRot = yawRelDeg * Mth.DEG_TO_RAD;
            p.xRot = -pitchDeg * Mth.DEG_TO_RAD;
        }
    }

    /** Swings the bells: {@code fore} about the strap (fore-aft), {@code side} sideways, radians. */
    public void swingBells(float fore, float side) {
        for (int i = 0; i < bell.length; i++) {
            float lag = 1f + 0.14f * i;
            bell[i].xRot = fore * lag;
            bell[i].zRot = side * (2f - lag);
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(poseStack, buffer, light, overlay, color);
    }
}

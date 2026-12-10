package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public class TroikaHorseModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ChristmasSurvival.id("troika"), "horse");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart legFL;
    private final ModelPart legFLower;
    private final ModelPart legFR;
    private final ModelPart legFRower;
    private final ModelPart legBL;
    private final ModelPart legBLower;
    private final ModelPart legBR;
    private final ModelPart legBRower;

    public TroikaHorseModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.legFL = root.getChild("leg_fl");
        this.legFLower = legFL.getChild("leg_fl_lower");
        this.legFR = root.getChild("leg_fr");
        this.legFRower = legFR.getChild("leg_fr_lower");
        this.legBL = root.getChild("leg_bl");
        this.legBLower = legBL.getChild("leg_bl_lower");
        this.legBR = root.getChild("leg_br");
        this.legBRower = legBR.getChild("leg_br_lower");
    }

    public void poseGallop(float phase, float intensity, float yawOffsetRad) {
        float amp = 0.65f * intensity;
        float fl = Mth.sin(phase) * amp;
        float fr = Mth.sin(phase + 0.55f) * amp;
        float bl = Mth.sin(phase + (float) Math.PI) * amp;
        float br = Mth.sin(phase + (float) Math.PI + 0.55f) * amp;

        this.legFL.xRot = fl;
        this.legFLower.xRot = Math.max(0f, -fl) * 0.7f;
        this.legFR.xRot = fr;
        this.legFRower.xRot = Math.max(0f, -fr) * 0.7f;
        this.legBL.xRot = bl;
        this.legBLower.xRot = Math.max(0f, bl) * 0.55f;
        this.legBR.xRot = br;
        this.legBRower.xRot = Math.max(0f, br) * 0.55f;

        this.head.xRot = 0.18f + Mth.cos(phase) * 0.12f * intensity;
        this.head.yRot = yawOffsetRad * 0.5f;
        this.tail.xRot = 0.35f + 0.45f * intensity + Mth.sin(phase * 2.0f) * 0.12f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public class TroikaSleighModel extends Model {
    public static final ModelLayerLocation SLEIGH_LAYER = new ModelLayerLocation(ChristmasSurvival.id("troika"), "sleigh");
    public static final ModelLayerLocation DUGA_LAYER = new ModelLayerLocation(ChristmasSurvival.id("troika"), "duga");

    private final ModelPart root;
    private final ModelPart lanternL;
    private final ModelPart lanternR;

    public TroikaSleighModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.lanternL = root.getChild("lantern_l");
        this.lanternR = root.getChild("lantern_r");
    }

    public void swayLanterns(float ageTicks) {
        float sway = Mth.sin(ageTicks * 0.16f) * 0.12f;
        this.lanternL.zRot = sway;
        this.lanternR.zRot = -sway;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}

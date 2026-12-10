package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Articulated 3D Reindeer model from {@link SantaSleighMesh#createReindeerLayer()}: full 4-leg wave-gallop with
 * hinged lower knees/hooves, neck & head bob, climb/dive pitch, and tail flick.
 */
public class ReindeerModel extends Model {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ChristmasSurvival.id("santa_reindeer"), "main");

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart legFL, legFLLower;
    private final ModelPart legFR, legFRLower;
    private final ModelPart legBL, legBLLower;
    private final ModelPart legBR, legBRLower;

    public ReindeerModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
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

    /**
     * Poses one reindeer for its wave-gallop phase, speed intensity [0..1.5], flight pitch, and turn look-ahead.
     */
    public void poseGallop(float phase, float intensity, float flightPitchRad, float lookYawRad, boolean turbo) {
        float amp = Mth.clamp(0.32f + intensity * (turbo ? 0.82f : 0.62f), 0.32f, 1.15f);

        // Asymmetric sky-gallop: front legs reach & tuck together slightly staggered, hind legs push off opposite!
        float fl = Mth.sin(phase);
        float fr = Mth.sin(phase + 0.45f);
        float bl = Mth.sin(phase + Mth.PI + 0.25f);
        float br = Mth.sin(phase + Mth.PI + 0.70f);

        legFL.xRot = fl * amp - (turbo ? 0.15f : 0f);
        legFLLower.xRot = Math.max(0f, -fl) * (amp * 0.95f);

        legFR.xRot = fr * amp - (turbo ? 0.15f : 0f);
        legFRLower.xRot = Math.max(0f, -fr) * (amp * 0.95f);

        legBL.xRot = bl * amp + (turbo ? 0.18f : 0f);
        legBLLower.xRot = -Math.max(0f, bl) * (amp * 0.75f);

        legBR.xRot = br * amp + (turbo ? 0.18f : 0f);
        legBRLower.xRot = -Math.max(0f, br) * (amp * 0.75f);

        // Proud neck & head bob in rhythm with the gallop, leaning forward aerodynamically in turbo!
        float bob = Mth.sin(phase + 0.8f) * (0.08f + intensity * 0.08f);
        neck.xRot = 0.35f + (turbo ? 0.24f : 0.06f) + bob - flightPitchRad * 0.35f;
        head.xRot = -0.25f - (turbo ? 0.16f : 0f) - bob * 0.6f;
        head.yRot = Mth.clamp(lookYawRad * 0.55f, -0.45f, 0.45f);
        tail.xRot = -0.4f + Mth.sin(phase * 1.5f) * 0.18f;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(poseStack, buffer, light, overlay, color);
    }
}

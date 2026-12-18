package com.christmassurvival.client.entity;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.season.ChristmasSeason;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;

import java.util.UUID;

/**
 * Renders cozy deterministic per-villager winter hats (fur Ushanka with earflaps or striped knit Beanie
 * with pom-pom) and a wrapped wool scarf during active winter.
 */
public class VillagerWinterWardrobeLayer extends RenderLayer<Villager, VillagerModel<Villager>> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ChristmasSurvival.id("villager_winter_wardrobe"), "main");
    private static final ResourceLocation TEXTURE =
            ChristmasSurvival.id("textures/entity/villager_winter_wardrobe.png");

    /** 5 festive wool palettes (ARGB) assigned deterministically per villager UUID. */
    public static final int[] PALETTES = {
            0xFFC82D32, // Festive Crimson
            0xFF2B7A4B, // Pine Green
            0xFF2D65A6, // Frost Blue
            0xFFD99A2E, // Golden Ochre
            0xFF8C2D56  // Cranberry Plum
    };

    private static final int FUR_TRIM_COLOR = 0xFFEDE2CE;

    private final ModelPart ushankaCrown;
    private final ModelPart ushankaFur;
    private final ModelPart beanieCap;
    private final ModelPart beaniePom;
    private final ModelPart scarfCollar;
    private final ModelPart scarfTail;

    public VillagerWinterWardrobeLayer(RenderLayerParent<Villager, VillagerModel<Villager>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER_LOCATION);
        this.ushankaCrown = root.getChild("ushanka_crown");
        this.ushankaFur = root.getChild("ushanka_fur");
        this.beanieCap = root.getChild("beanie_cap");
        this.beaniePom = root.getChild("beanie_pom");
        this.scarfCollar = root.getChild("scarf_collar");
        this.scarfTail = root.getChild("scarf_tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Ushanka crown (knit wool UV 0..31) — sits snug over Villager head (-4,-10,-4 to 4,0,4)
        root.addOrReplaceChild("ushanka_crown",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5f, -11.2f, -4.5f, 9.0f, 3.2f, 9.0f, new CubeDeformation(0.05f)),
                PartPose.ZERO);

        // Ushanka fur brim + hanging earflaps (sheepskin UV 32..63)
        root.addOrReplaceChild("ushanka_fur",
                CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-4.8f, -9.0f, -4.9f, 9.6f, 2.4f, 1.4f) // Front fur flap
                        .texOffs(32, 8).addBox(-5.2f, -9.0f, -2.5f, 1.4f, 5.2f, 5.0f) // Left earflap
                        .texOffs(32, 8).addBox(3.8f, -9.0f, -2.5f, 1.4f, 5.2f, 5.0f)  // Right earflap
                        .texOffs(32, 18).addBox(-4.8f, -9.0f, 3.6f, 9.6f, 2.6f, 1.4f), // Back fur brim
                PartPose.ZERO);

        // Striped Knit Beanie cap
        root.addOrReplaceChild("beanie_cap",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5f, -11.4f, -4.5f, 9.0f, 3.6f, 9.0f, new CubeDeformation(0.08f))
                        .texOffs(0, 14).addBox(-4.8f, -8.5f, -4.8f, 9.6f, 1.6f, 9.6f),
                PartPose.ZERO);

        // Fluffy pom-pom on top of beanie
        root.addOrReplaceChild("beanie_pom",
                CubeListBuilder.create()
                        .texOffs(36, 4).addBox(-1.6f, -13.6f, -1.6f, 3.2f, 2.6f, 3.2f),
                PartPose.ZERO);

        // Cozy wrapped wool scarf around shoulders (body-aligned at Y=0..3)
        root.addOrReplaceChild("scarf_collar",
                CubeListBuilder.create()
                        .texOffs(0, 12).addBox(-4.8f, -0.3f, -3.6f, 9.6f, 2.4f, 7.2f, new CubeDeformation(0.15f)),
                PartPose.ZERO);

        root.addOrReplaceChild("scarf_tail",
                CubeListBuilder.create()
                        .texOffs(4, 18).addBox(1.2f, 1.8f, -4.1f, 2.4f, 5.4f, 1.0f),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Deterministic palette color (ARGB) from a villager's UUID. */
    public static int paletteFor(UUID uuid) {
        int idx = Math.floorMod((int) (uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits()), PALETTES.length);
        return PALETTES[idx];
    }

    /** Deterministic hat choice: true = fur Ushanka, false = striped knit Beanie. */
    public static boolean wearsUshanka(UUID uuid) {
        return (uuid.getLeastSignificantBits() & 1L) == 0L;
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            Villager villager,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (!ChristmasSeason.isClientActive() || !ModConfig.get().villagerWinterWardrobe) return;
        if (villager.isInvisible() || villager.isSleeping()) return;

        int woolColor = paletteFor(villager.getUUID());
        boolean ushanka = wearsUshanka(villager.getUUID());
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        ModelPart head = this.getParentModel().getHead();

        // 1. Hat (synced tightly to VillagerModel head)
        poseStack.pushPose();
        if (villager.isBaby()) {
            poseStack.scale(0.75f, 0.75f, 0.75f);
            poseStack.translate(0.0f, 1.0f, 0.0f);
        }
        head.translateAndRotate(poseStack);
        if (ushanka) {
            ushankaCrown.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, woolColor);
            ushankaFur.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, FUR_TRIM_COLOR);
        } else {
            beanieCap.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, woolColor);
            beaniePom.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, FUR_TRIM_COLOR);
        }
        poseStack.popPose();

        // 2. Wrapped wool scarf around collar & chest
        poseStack.pushPose();
        if (villager.isBaby()) {
            poseStack.scale(0.5f, 0.5f, 0.5f);
            poseStack.translate(0.0f, 1.5f, 0.0f);
        }
        scarfCollar.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, woolColor);
        scarfTail.render(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY, woolColor);
        poseStack.popPose();
    }
}

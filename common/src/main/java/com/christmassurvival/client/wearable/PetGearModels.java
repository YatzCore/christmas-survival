package com.christmassurvival.client.wearable;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Reindeer Tack, vanilla pet overlays, and 3D pet winter costume layers/textures. */
public final class PetGearModels {
    public static final ModelLayerLocation TACK = new ModelLayerLocation(ChristmasSurvival.id("pet/reindeer_tack"), "main");
    public static final ResourceLocation TACK_TEXTURE = ChristmasSurvival.id("textures/entity/pet/reindeer_tack.png");
    public static final ResourceLocation TACK_GLOW = ChristmasSurvival.id("textures/entity/pet/reindeer_tack_glow.png");
    public static final ResourceLocation WOLF_BAND = ChristmasSurvival.id("textures/entity/pet/jingle_collar_wolf_band.png");
    public static final ResourceLocation WOLF_BELL = ChristmasSurvival.id("textures/entity/pet/jingle_collar_wolf_bell.png");
    public static final ResourceLocation WOLF_HARNESS = ChristmasSurvival.id("textures/entity/pet/wolf_harness_bells.png");
    public static final ResourceLocation CAT_BAND = ChristmasSurvival.id("textures/entity/pet/jingle_collar_cat_band.png");
    public static final ResourceLocation CAT_BELL = ChristmasSurvival.id("textures/entity/pet/jingle_collar_cat_bell.png");

    private static final Map<String, ModelLayerLocation> COSTUME_LAYERS = new HashMap<>();
    private static Map<String, PetCostumeModel> bakedCostumes = Map.of();

    static {
        for (PetCostumeMeshes.Spec spec : PetCostumeMeshes.SPECS) {
            COSTUME_LAYERS.put(spec.id(), new ModelLayerLocation(ChristmasSurvival.id("pet/costume/" + spec.id()), "main"));
        }
    }

    private PetGearModels() {}

    public static void registerCostumeLayers(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> registrar) {
        for (PetCostumeMeshes.Spec spec : PetCostumeMeshes.SPECS) {
            registrar.accept(COSTUME_LAYERS.get(spec.id()), () -> PetCostumeMeshes.create(spec.id()));
        }
    }

    public static void bakeCostumes(EntityModelSet models) {
        Map<String, PetCostumeModel> out = new HashMap<>();
        for (PetCostumeMeshes.Spec spec : PetCostumeMeshes.SPECS) {
            out.put(spec.id(), new PetCostumeModel(spec, models.bakeLayer(COSTUME_LAYERS.get(spec.id()))));
        }
        bakedCostumes = out;
    }

    @Nullable
    public static PetCostumeModel costume(String id) {
        return bakedCostumes.get(id);
    }

    public static ResourceLocation costumeTexture(String name) {
        return ChristmasSurvival.id("textures/entity/pet/costume/" + name + ".png");
    }

    public static LayerDefinition createTack() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // same pose as HorseModel's head_parts; copied from the live model every frame
        PartDefinition head = root.addOrReplaceChild("head_parts", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 4.0F, -12.0F, (float) (Math.PI / 6), 0.0F, 0.0F));
        for (int side : new int[]{-1, 1}) {
            boolean mirror = side < 0;
            String s = side > 0 ? "left" : "right";
            // beam rises behind the ear, a tine angles outward, a tip climbs from the tine
            PartDefinition beam = head.addOrReplaceChild(s + "_antler",
                    CubeListBuilder.create().texOffs(0, 0).mirror(mirror).addBox(-0.5F, -5.0F, -0.5F, 1, 5, 1),
                    PartPose.offsetAndRotation(2.0F * side, -12.5F, 3.5F, -0.25F, 0.0F, 0.3F * side));
            beam.addOrReplaceChild(s + "_tine",
                    CubeListBuilder.create().texOffs(0, 8).mirror(mirror).addBox(side > 0 ? 0.0F : -2.0F, -0.5F, -0.5F, 2, 1, 1),
                    PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, -0.35F * side));
            beam.addOrReplaceChild(s + "_tip",
                    CubeListBuilder.create().texOffs(8, 8).mirror(mirror).addBox(-0.5F, -2.0F, -0.5F, 1, 2, 1),
                    PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.4F * side));
        }
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(0, 12).addBox(-1.0F, -10.5F, -7.6F, 2, 2, 1),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }
}

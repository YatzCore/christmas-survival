package com.christmassurvival.client.wearable;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Model-layer locations and textures of the worn wearable meshes, plus the baked set. */
public final class WearableModels {
    private static final Map<String, ModelLayerLocation> LAYERS = new HashMap<>();
    private static final Map<String, WearableMeshes.Spec> SPECS = new HashMap<>();
    private static Map<String, WearableModel> baked = Map.of();

    static {
        for (WearableMeshes.Spec spec : WearableMeshes.SPECS) {
            LAYERS.put(spec.id(), new ModelLayerLocation(ChristmasSurvival.id("wearable/" + spec.id()), "main"));
            SPECS.put(spec.id(), spec);
        }
    }

    private WearableModels() {}

    /** Loader hook: register every wearable and pet-gear/costume LayerDefinition. */
    public static void registerLayers(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> registrar) {
        for (WearableMeshes.Spec spec : WearableMeshes.SPECS) {
            registrar.accept(LAYERS.get(spec.id()), () -> WearableMeshes.create(spec.id()));
        }
        registrar.accept(PetGearModels.TACK, PetGearModels::createTack);
        PetGearModels.registerCostumeLayers(registrar);
    }

    /** Bakes all meshes (called whenever a renderer layer is created, i.e. on resource reload). */
    public static void bake(EntityModelSet models) {
        Map<String, WearableModel> out = new HashMap<>();
        for (WearableMeshes.Spec spec : WearableMeshes.SPECS) {
            out.put(spec.id(), new WearableModel(spec, models.bakeLayer(LAYERS.get(spec.id()))));
        }
        baked = out;
    }

    @Nullable
    public static WearableModel get(String id) {
        return baked.get(id);
    }

    public static boolean has(String id) {
        return SPECS.containsKey(id);
    }

    public static ResourceLocation texture(String name) {
        return ChristmasSurvival.id("textures/wearable/" + name + ".png");
    }
}

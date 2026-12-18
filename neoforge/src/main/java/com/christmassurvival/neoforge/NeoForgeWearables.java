package com.christmassurvival.neoforge;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.wearable.ArmorStats;
import com.christmassurvival.wearable.ModArmorMaterials;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the wearables on NeoForge: armor materials, data components, then the items. */
final class NeoForgeWearables {
    static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ChristmasSurvival.MOD_ID);
    static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ChristmasSurvival.MOD_ID);
    static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ChristmasSurvival.MOD_ID);

    private NeoForgeWearables() {}

    static void register(IEventBus modBus, DeferredRegister<Item> items) {
        for (ArmorStats stats : ArmorStats.values()) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> holder = ARMOR_MATERIALS.register(stats.id(), () -> ModArmorMaterials.create(stats));
            switch (stats) {
                case KNIT -> ModArmorMaterials.KNIT = () -> holder;
                case LINEN -> ModArmorMaterials.LINEN = () -> holder;
                case FROST -> ModArmorMaterials.FROST = () -> holder;
                case FUR -> ModArmorMaterials.FUR = () -> holder;
                case SANTA -> ModArmorMaterials.SANTA = () -> holder;
                case KRAMPUS -> ModArmorMaterials.KRAMPUS = () -> holder;
            }
        }

        ModDataComponents.PINNED_TRINKETS = COMPONENTS.register("pinned_trinkets", ModDataComponents::createPinnedTrinkets);
        ModDataComponents.SWEATER_PATTERN = COMPONENTS.register("sweater_pattern", ModDataComponents::createSweaterPattern);
        ModDataComponents.LIGHT_LINK = COMPONENTS.register("light_link", ModDataComponents::createLightLink);
        ModDataComponents.LIGHT_STRUNG = COMPONENTS.register("light_strung", ModDataComponents::createLightStrung);
        ModDataComponents.SLED_BELLS = COMPONENTS.register("sled_bells", ModDataComponents::createSledBells);
        ModDataComponents.WET = COMPONENTS.register("wet", ModDataComponents::createWet);
        ModDataComponents.GIFT_PAYLOAD = COMPONENTS.register("gift_payload", ModDataComponents::createGiftPayload);
        ModDataComponents.FISH_CATCH = COMPONENTS.register("fish_catch", ModDataComponents::createFishCatch);
        ModDataComponents.COOKED_FISH = COMPONENTS.register("cooked_fish", ModDataComponents::createCookedFish);
        ModDataComponents.SPARKLER_TICKS = COMPONENTS.register("sparkler_ticks", ModDataComponents::createSparklerTicks);
        ModDataComponents.HAND_WARMER_TICKS = COMPONENTS.register("hand_warmer_ticks", ModDataComponents::createHandWarmerTicks);
        ModDataComponents.WISHLIST_DATA = COMPONENTS.register("wishlist_data", ModDataComponents::createWishlistData);
        ModDataComponents.DENIED_DATA = COMPONENTS.register("denied_data", ModDataComponents::createDeniedData);

        com.christmassurvival.wearable.ModRecipeSerializers.SWEATER_PATTERN = RECIPE_SERIALIZERS.register("sweater_pattern",
                com.christmassurvival.wearable.ModRecipeSerializers::createSweaterPattern);
        com.christmassurvival.wearable.ModRecipeSerializers.PIN_TRINKET = RECIPE_SERIALIZERS.register("pin_trinket",
                com.christmassurvival.wearable.ModRecipeSerializers::createPinTrinket);
        com.christmassurvival.wearable.ModRecipeSerializers.UNPIN_TRINKET = RECIPE_SERIALIZERS.register("unpin_trinket",
                com.christmassurvival.wearable.ModRecipeSerializers::createUnpinTrinket);
        com.christmassurvival.wearable.ModRecipeSerializers.LIGHT_STRUNG = RECIPE_SERIALIZERS.register("light_strung",
                com.christmassurvival.wearable.ModRecipeSerializers::createLightStrung);
        com.christmassurvival.vehicle.ModVehicles.UPGRADE_SHAPED = RECIPE_SERIALIZERS.register("vehicle_upgrade_shaped",
                com.christmassurvival.vehicle.VehicleUpgradeShapedRecipe.Serializer::new);
        com.christmassurvival.vehicle.ModVehicles.UPGRADE_SHAPELESS = RECIPE_SERIALIZERS.register("vehicle_upgrade_shapeless",
                com.christmassurvival.vehicle.VehicleUpgradeShapelessRecipe.Serializer::new);
        com.christmassurvival.wearable.ModRecipeSerializers.WRAP_GIFT = RECIPE_SERIALIZERS.register("wrap_gift",
                com.christmassurvival.wearable.ModRecipeSerializers::createWrapGift);

        for (ModWearables.Ref<?> ref : ModWearables.ALL) {
            ref.bind(items.register(ref.id(), ref.factory()));
        }

        ARMOR_MATERIALS.register(modBus);
        COMPONENTS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
    }
}

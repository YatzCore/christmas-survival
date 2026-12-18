package com.christmassurvival.fabric;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.wearable.ArmorStats;
import com.christmassurvival.wearable.ModArmorMaterials;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;

/** Registers the wearables on Fabric: armor materials, data components, then the items. */
final class FabricWearables {
    private FabricWearables() {}

    static void register() {
        for (ArmorStats stats : ArmorStats.values()) {
            Holder<ArmorMaterial> holder = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
                    ChristmasSurvival.id(stats.id()), ModArmorMaterials.create(stats));
            switch (stats) {
                case KNIT -> ModArmorMaterials.KNIT = () -> holder;
                case LINEN -> ModArmorMaterials.LINEN = () -> holder;
                case FROST -> ModArmorMaterials.FROST = () -> holder;
                case FUR -> ModArmorMaterials.FUR = () -> holder;
                case SANTA -> ModArmorMaterials.SANTA = () -> holder;
                case KRAMPUS -> ModArmorMaterials.KRAMPUS = () -> holder;
            }
        }

        var pinned = component("pinned_trinkets", ModDataComponents.createPinnedTrinkets());
        var sweater = component("sweater_pattern", ModDataComponents.createSweaterPattern());
        var lightLink = component("light_link", ModDataComponents.createLightLink());
        var lightStrung = component("light_strung", ModDataComponents.createLightStrung());
        ModDataComponents.PINNED_TRINKETS = () -> pinned;
        ModDataComponents.SWEATER_PATTERN = () -> sweater;
        ModDataComponents.LIGHT_LINK = () -> lightLink;
        ModDataComponents.LIGHT_STRUNG = () -> lightStrung;
        var sledBells = component("sled_bells", ModDataComponents.createSledBells());
        ModDataComponents.SLED_BELLS = () -> sledBells;
        var wet = component("wet", ModDataComponents.createWet());
        ModDataComponents.WET = () -> wet;
        var giftPayload = component("gift_payload", ModDataComponents.createGiftPayload());
        ModDataComponents.GIFT_PAYLOAD = () -> giftPayload;
        var fishCatch = component("fish_catch", ModDataComponents.createFishCatch());
        ModDataComponents.FISH_CATCH = () -> fishCatch;
        var cookedFish = component("cooked_fish", ModDataComponents.createCookedFish());
        ModDataComponents.COOKED_FISH = () -> cookedFish;
        var sparklerTicks = component("sparkler_ticks", ModDataComponents.createSparklerTicks());
        ModDataComponents.SPARKLER_TICKS = () -> sparklerTicks;
        var handWarmerTicks = component("hand_warmer_ticks", ModDataComponents.createHandWarmerTicks());
        ModDataComponents.HAND_WARMER_TICKS = () -> handWarmerTicks;
        var wishlistData = component("wishlist_data", ModDataComponents.createWishlistData());
        ModDataComponents.WISHLIST_DATA = () -> wishlistData;
        var deniedData = component("denied_data", ModDataComponents.createDeniedData());
        ModDataComponents.DENIED_DATA = () -> deniedData;

        var sweaterRecipe = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("sweater_pattern"),
                com.christmassurvival.wearable.ModRecipeSerializers.createSweaterPattern());
        com.christmassurvival.wearable.ModRecipeSerializers.SWEATER_PATTERN = () -> sweaterRecipe;
        var pinRecipe = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("pin_trinket"),
                com.christmassurvival.wearable.ModRecipeSerializers.createPinTrinket());
        com.christmassurvival.wearable.ModRecipeSerializers.PIN_TRINKET = () -> pinRecipe;
        var unpinRecipe = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("unpin_trinket"),
                com.christmassurvival.wearable.ModRecipeSerializers.createUnpinTrinket());
        com.christmassurvival.wearable.ModRecipeSerializers.UNPIN_TRINKET = () -> unpinRecipe;
        var strungRecipe = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("light_strung"),
                com.christmassurvival.wearable.ModRecipeSerializers.createLightStrung());
        com.christmassurvival.wearable.ModRecipeSerializers.LIGHT_STRUNG = () -> strungRecipe;
        var upgradeShaped = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("vehicle_upgrade_shaped"),
                new com.christmassurvival.vehicle.VehicleUpgradeShapedRecipe.Serializer());
        com.christmassurvival.vehicle.ModVehicles.UPGRADE_SHAPED = () -> upgradeShaped;
        var upgradeShapeless = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("vehicle_upgrade_shapeless"),
                new com.christmassurvival.vehicle.VehicleUpgradeShapelessRecipe.Serializer());
        com.christmassurvival.vehicle.ModVehicles.UPGRADE_SHAPELESS = () -> upgradeShapeless;
        var wrapGift = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("wrap_gift"),
                com.christmassurvival.wearable.ModRecipeSerializers.createWrapGift());
        com.christmassurvival.wearable.ModRecipeSerializers.WRAP_GIFT = () -> wrapGift;

        for (ModWearables.Ref<?> ref : ModWearables.ALL) {
            Item item = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id(ref.id()), ref.factory().get());
            ref.bind(() -> item);
        }
    }

    private static <T> DataComponentType<T> component(String name, DataComponentType<T> type) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ChristmasSurvival.id(name), type);
    }
}

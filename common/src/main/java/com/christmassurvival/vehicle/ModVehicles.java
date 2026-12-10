package com.christmassurvival.vehicle;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.function.Supplier;

/** The sled's and sleighs' entity types and items. Each loader registers them and binds the suppliers. */
public final class ModVehicles {
    public static Supplier<EntityType<SledEntity>> SLED;
    public static Supplier<SledItem> SLED_ITEM;
    public static Supplier<EntityType<SleighEntity>> SLEIGH;
    public static Supplier<EntityType<ChestSleighEntity>> CHEST_SLEIGH;
    public static Supplier<EntityType<SantaSleighEntity>> SANTA_SLEIGH;
    public static Supplier<EntityType<LedyankaEntity>> LEDYANKA;
    public static Supplier<EntityType<TroikaEntity>> TROIKA;
    public static Supplier<SledItem> SLEIGH_ITEM;
    public static Supplier<SledItem> CHEST_SLEIGH_ITEM;
    public static Supplier<SledItem> SANTA_SLEIGH_ITEM;
    public static Supplier<SledItem> LEDYANKA_ITEM;
    public static Supplier<SledItem> TROIKA_ITEM;
    /** Recipe serializers for crafting a vehicle up while keeping its dye, bells and name. */
    public static Supplier<net.minecraft.world.item.crafting.RecipeSerializer<VehicleUpgradeShapedRecipe>> UPGRADE_SHAPED;
    public static Supplier<net.minecraft.world.item.crafting.RecipeSerializer<VehicleUpgradeShapelessRecipe>> UPGRADE_SHAPELESS;

    private ModVehicles() {}

    public static EntityType.Builder<SledEntity> sledBuilder() {
        return EntityType.Builder.<SledEntity>of(SledEntity::new, MobCategory.MISC)
                .sized(0.75f, 0.45f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<SleighEntity> sleighBuilder() {
        return EntityType.Builder.<SleighEntity>of(SleighEntity::new, MobCategory.MISC)
                .sized(1.4f, 0.9f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<ChestSleighEntity> chestSleighBuilder() {
        return EntityType.Builder.<ChestSleighEntity>of(ChestSleighEntity::new, MobCategory.MISC)
                .sized(1.4f, 0.9f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<SantaSleighEntity> santaSleighBuilder() {
        return EntityType.Builder.<SantaSleighEntity>of(SantaSleighEntity::new, MobCategory.MISC)
                .sized(1.6f, 1.15f)
                .clientTrackingRange(16);
    }

    public static EntityType.Builder<LedyankaEntity> ledyankaBuilder() {
        return EntityType.Builder.<LedyankaEntity>of(LedyankaEntity::new, MobCategory.MISC)
                .sized(0.75f, 0.35f)
                .clientTrackingRange(10);
    }

    public static EntityType.Builder<TroikaEntity> troikaBuilder() {
        return EntityType.Builder.<TroikaEntity>of(TroikaEntity::new, MobCategory.MISC)
                .sized(1.55f, 0.95f)
                .clientTrackingRange(12);
    }

    public static SledItem createSledItem() {
        return new SledItem(new net.minecraft.world.item.Item.Properties().stacksTo(1), () -> SLED.get());
    }

    public static SledItem createSleighItem() {
        return new SledItem(new net.minecraft.world.item.Item.Properties().stacksTo(1), () -> SLEIGH.get());
    }

    public static SledItem createChestSleighItem() {
        return new SledItem(new net.minecraft.world.item.Item.Properties().stacksTo(1), () -> CHEST_SLEIGH.get());
    }

    public static SledItem createSantaSleighItem() {
        return new SledItem(new net.minecraft.world.item.Item.Properties()
                .stacksTo(1)
                .rarity(net.minecraft.world.item.Rarity.EPIC), () -> SANTA_SLEIGH.get());
    }

    public static SledItem createLedyankaItem() {
        return new SledItem(new net.minecraft.world.item.Item.Properties().stacksTo(1), () -> LEDYANKA.get());
    }

    public static SledItem createTroikaItem() {
        return new SledItem(new net.minecraft.world.item.Item.Properties().stacksTo(1), () -> TROIKA.get());
    }
}

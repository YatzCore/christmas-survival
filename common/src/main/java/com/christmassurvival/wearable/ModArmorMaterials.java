package com.christmassurvival.wearable;

import com.christmassurvival.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The four wearable armor materials. Each registers with an <b>empty</b> texture-layer list, so the
 * vanilla armor layer draws nothing and our 3D wearables layer draws the item instead.
 * Loaders assign the holder suppliers before any wearable item is constructed.
 */
public final class ModArmorMaterials {
    public static Supplier<Holder<ArmorMaterial>> KNIT;
    public static Supplier<Holder<ArmorMaterial>> LINEN;
    public static Supplier<Holder<ArmorMaterial>> FROST;
    public static Supplier<Holder<ArmorMaterial>> FUR;
    public static Supplier<Holder<ArmorMaterial>> SANTA;
    public static Supplier<Holder<ArmorMaterial>> KRAMPUS;

    private ModArmorMaterials() {}

    public static Holder<ArmorMaterial> holder(ArmorStats stats) {
        Supplier<Holder<ArmorMaterial>> s = switch (stats) {
            case KNIT -> KNIT;
            case LINEN -> LINEN;
            case FROST -> FROST;
            case FUR -> FUR;
            case SANTA -> SANTA;
            case KRAMPUS -> KRAMPUS;
        };
        if (s == null) throw new IllegalStateException("Armor material " + stats.id() + " used before registration");
        return s.get();
    }

    public static ArmorMaterial create(ArmorStats stats) {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            defense.put(type, stats.defense(type));
        }
        return new ArmorMaterial(
                defense,
                stats.enchantability(),
                switch (stats) {
                    case KNIT, LINEN, FUR, SANTA -> SoundEvents.ARMOR_EQUIP_LEATHER;
                    case FROST -> SoundEvents.ARMOR_EQUIP_CHAIN;
                    case KRAMPUS -> SoundEvents.ARMOR_EQUIP_NETHERITE;
                },
                switch (stats) {
                    case KNIT, LINEN, FUR -> () -> Ingredient.of(ItemTags.WOOL);
                    case FROST -> () -> Ingredient.of(Items.PACKED_ICE);
                    case SANTA -> () -> Ingredient.of(Items.RED_WOOL);
                    case KRAMPUS -> () -> Ingredient.of(ModItems.CURSED_COAL.get());
                },
                List.of(),
                stats.toughness(),
                stats.knockbackResistance()
        );
    }
}

package com.christmassurvival.wearable;

import net.minecraft.world.item.ArmorItem;

/**
 * Plain armor numbers for the four wearable materials. All balance tuning lives here
 * ({@link ModArmorMaterials} only turns these into vanilla {@code ArmorMaterial}s).
 */
public enum ArmorStats {
    //        helm chest legs boots tough  kb    dur  ench
    KNIT("knit",       2, 5, 4, 1, 0.0f, 0.0f, 10, 17),
    LINEN("linen",     1, 1, 1, 1, 0.0f, 0.0f, 6, 15),
    FROST("frost",     2, 6, 5, 2, 0.5f, 0.0f, 16, 12),
    FUR("fur",         2, 6, 5, 2, 0.5f, 0.0f, 18, 15),
    SANTA("santa",     3, 7, 6, 3, 1.5f, 0.0f, 25, 22),
    KRAMPUS("krampus", 3, 8, 6, 3, 3.0f, 0.1f, 37, 14);

    private final String id;
    private final int helmet;
    private final int chestplate;
    private final int leggings;
    private final int boots;
    private final float toughness;
    private final float knockbackResistance;
    private final int durabilityMultiplier;
    private final int enchantability;

    ArmorStats(String id, int helmet, int chestplate, int leggings, int boots,
               float toughness, float knockbackResistance, int durabilityMultiplier, int enchantability) {
        this.id = id;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.durabilityMultiplier = durabilityMultiplier;
        this.enchantability = enchantability;
    }

    public String id() { return id; }
    public int helmet() { return helmet; }
    public int chestplate() { return chestplate; }
    public int leggings() { return leggings; }
    public int boots() { return boots; }
    public float toughness() { return toughness; }
    public float knockbackResistance() { return knockbackResistance; }
    public int durabilityMultiplier() { return durabilityMultiplier; }
    public int enchantability() { return enchantability; }

    public int total() {
        return helmet + chestplate + leggings + boots;
    }

    public int defense(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> helmet;
            case CHESTPLATE, BODY -> chestplate;
            case LEGGINGS -> leggings;
            case BOOTS -> boots;
        };
    }
}

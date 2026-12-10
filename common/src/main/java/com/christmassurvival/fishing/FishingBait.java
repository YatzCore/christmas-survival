package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Classifies existing vanilla and mod items usable as winter ice-fishing bait.
 */
public enum FishingBait {
    NONE("none", 1.00f),
    GRAIN("grain", 0.78f),
    LIVE_FISH("live_fish", 0.64f),
    BERRY("berry", 0.82f),
    BUG("bug", 0.70f);

    private final String id;
    /** Multiplier on bite wait time (< 1.0 = faster bites). */
    private final float waitMultiplier;

    FishingBait(String id, float waitMultiplier) {
        this.id = id;
        this.waitMultiplier = waitMultiplier;
    }

    public String id() { return id; }
    public float waitMultiplier() { return waitMultiplier; }

    public static FishingBait byId(String id) {
        if (id == null) return NONE;
        for (FishingBait b : values()) {
            if (b.id.equals(id)) return b;
        }
        return NONE;
    }

    public static FishingBait fromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return NONE;
        return fromItem(stack.getItem());
    }

    public static FishingBait fromItem(Item item) {
        if (item == null) return NONE;
        if (item == Items.BREAD || item == Items.WHEAT || item == Items.WHEAT_SEEDS) {
            return GRAIN;
        }
        if (item == Items.COD || item == Items.SALMON
                || (ModItems.FROST_SMELT != null && item == ModItems.FROST_SMELT.get())
                || (ModItems.PERCH != null && item == ModItems.PERCH.get())) {
            return LIVE_FISH;
        }
        if (item == Items.SWEET_BERRIES || item == Items.GLOW_BERRIES
                || (ModItems.DRIED_FRUIT != null && item == ModItems.DRIED_FRUIT.get())) {
            return BERRY;
        }
        if (item == Items.SPIDER_EYE || item == Items.ROTTEN_FLESH) {
            return BUG;
        }
        return NONE;
    }
}

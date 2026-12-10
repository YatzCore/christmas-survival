package com.christmassurvival.food;

import com.christmassurvival.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pure treat-value rules for offerings left on Stockings or under Christmas Trees.
 */
public final class SantaTreatRules {
    public static final int BASE_TREAT_POINTS = 20;
    public static final int UPGRADED_TREAT_POINTS = 30;
    public static final int PLATE_TREAT_POINTS = 40;
    public static final int GARLAND_TREAT_BONUS = 15;

    private SantaTreatRules() {}

    public static boolean isSantaTreat(ItemStack stack) {
        return treatPoints(stack, false) > 0;
    }

    public static boolean returnsEmptyBucket(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.MILK_BUCKET);
    }

    public static int treatPoints(ItemStack stack, boolean hasGarland) {
        if (stack == null || stack.isEmpty()) return 0;
        int base = 0;
        if (stack.is(Items.COOKIE) || stack.is(Items.MILK_BUCKET)) {
            base = BASE_TREAT_POINTS;
        } else if ((ModItems.SUGAR_COOKIE != null && stack.is(ModItems.SUGAR_COOKIE.get()))
                || (ModItems.GINGERBREAD_MAN != null && stack.is(ModItems.GINGERBREAD_MAN.get()))) {
            base = UPGRADED_TREAT_POINTS;
        }
        if (base <= 0) return 0;
        return pointsWithGarland(base, hasGarland);
    }

    public static int pointsWithGarland(int basePoints, boolean hasGarland) {
        if (basePoints <= 0) return 0;
        return hasGarland ? basePoints + GARLAND_TREAT_BONUS : basePoints;
    }
}

package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pure mood, offering, fuel-stretch, warning, and mischief rules for Domovoi & Bannik spirits.
 */
public final class HearthSpiritRules {
    public enum Kind { DOMOVOI, BANNIK }

    public static final int MIN_MOOD = -100;
    public static final int MAX_MOOD = 100;
    public static final int HAPPY_THRESHOLD = 25;
    public static final int MISCHIEF_THRESHOLD = -25;
    public static final int FUEL_STRETCH_BONUS = 25;
    public static final int WARN_COOLDOWN_TICKS = 20 * 45;

    private HearthSpiritRules() {}

    public static int clampMood(int mood) {
        return Math.max(MIN_MOOD, Math.min(MAX_MOOD, mood));
    }

    public static boolean isHappy(int mood) {
        return mood >= HAPPY_THRESHOLD;
    }

    public static boolean isMischievous(int mood) {
        return mood <= MISCHIEF_THRESHOLD;
    }

    /** Mood increase for hand-feeding or offering an item to a Domovoi or Bannik (0 if not liked). */
    public static int offeringMoodDelta(Kind kind, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        Item item = stack.getItem();
        if (kind == Kind.DOMOVOI) {
            if (ModItems.KASHA != null && item == ModItems.KASHA.get()) return 35;
            if ((ModItems.MILK_AND_COOKIES_PLATE != null && item == ModItems.MILK_AND_COOKIES_PLATE.get())
                    || (ModItems.SUGAR_COOKIE != null && item == ModItems.SUGAR_COOKIE.get())
                    || (ModItems.PRYANIKI != null && item == ModItems.PRYANIKI.get())
                    || (ModItems.BLINY != null && item == ModItems.BLINY.get())) {
                return 25;
            }
            if ((ModItems.HOT_COCOA != null && item == ModItems.HOT_COCOA.get())
                    || (ModItems.SAMOVAR_TEA != null && item == ModItems.SAMOVAR_TEA.get())
                    || item == Items.MILK_BUCKET || item == Items.COOKIE) {
                return 20;
            }
            return 0;
        }
        // BANNIK
        if ((ModItems.VENIK != null && item == ModItems.VENIK.get())
                || (ModItems.OAK_VENIK != null && item == ModItems.OAK_VENIK.get())
                || (ModItems.NETTLE_VENIK != null && item == ModItems.NETTLE_VENIK.get())) {
            return 35;
        }
        if (item == Items.HONEY_BOTTLE) return 30;
        if ((ModItems.KASHA != null && item == ModItems.KASHA.get())
                || (ModItems.BORSCHT != null && item == ModItems.BORSCHT.get())
                || (ModItems.UKHA != null && item == ModItems.UKHA.get())) {
            return 28;
        }
        if ((ModItems.UZVAR != null && item == ModItems.UZVAR.get())
                || (ModItems.SAMOVAR_TEA != null && item == ModItems.SAMOVAR_TEA.get())
                || (ModItems.BLINY != null && item == ModItems.BLINY.get())
                || (ModItems.PIROZHKI != null && item == ModItems.PIROZHKI.get())
                || (ModItems.PRYANIKI != null && item == ModItems.PRYANIKI.get())
                || (ModItems.COZONAC != null && item == ModItems.COZONAC.get())
                || (ModItems.BANITSA != null && item == ModItems.BANITSA.get())) {
            return 22;
        }
        if ((ModItems.SUGAR_COOKIE != null && item == ModItems.SUGAR_COOKIE.get())
                || (ModItems.SMOKED_WINTER_FISH != null && item == ModItems.SMOKED_WINTER_FISH.get())
                || (ModItems.DRIED_WINTER_FISH != null && item == ModItems.DRIED_WINTER_FISH.get())
                || item == Items.BREAD || item == Items.COOKIE
                || item == Items.SWEET_BERRIES || item == Items.APPLE) {
            return 18;
        }
        return 0;
    }

    /** Shy nocturnal spawn chance per 30-second check inside a warm cabin or banya. */
    public static float spawnChance(boolean isNight, boolean playerClose) {
        if (isNight) {
            return playerClose ? 0.020f : 0.075f;
        }
        return playerClose ? 0.003f : 0.012f;
    }

    public static boolean shouldExtendFuel(int mood, int fuelTicks) {
        return isHappy(mood) && fuelTicks > 20;
    }

    public static boolean shouldWarnOfDanger(int mood, boolean threatActive, long ticksSinceLastWarning) {
        return isHappy(mood) && threatActive && ticksSinceLastWarning >= WARN_COOLDOWN_TICKS;
    }
}

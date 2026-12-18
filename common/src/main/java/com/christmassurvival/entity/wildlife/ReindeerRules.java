package com.christmassurvival.entity.wildlife;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pure taming, antler shedding, aurora prance, and deep-snow team rules for Wild Reindeer (Олени).
 */
public final class ReindeerRules {
    public static final int ANTLER_SHED_INTERVAL_TICKS = 20 * 60 * 6; // ~6 minutes between winter sheds
    public static final int ANTLER_REGROW_TICKS = 20 * 60 * 4;        // ~4 minutes to regrow
    public static final double DEEP_SNOW_TEAM_BONUS = 1.04;
    public static final double UPHILL_TORQUE_BONUS = 0.70;

    private ReindeerRules() {}

    public static boolean isReindeerFood(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item == Items.GLOW_LICHEN
                || item == Items.CARROT
                || item == Items.APPLE
                || item == Items.GOLDEN_APPLE
                || item == Items.SWEET_BERRIES
                || item == Items.WHEAT;
    }

    /** Probability of taming on one feed: Glow Lichen is their favorite winter forage. */
    public static float tameChance(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0f;
        Item item = stack.getItem();
        if (item == Items.GOLDEN_APPLE) return 1.0f;
        if (item == Items.GLOW_LICHEN) return 0.50f;
        if (item == Items.CARROT || item == Items.APPLE) return 0.34f;
        if (item == Items.SWEET_BERRIES || item == Items.WHEAT) return 0.20f;
        return 0f;
    }

    public static boolean canShedAntler(boolean adult, boolean hasAntlers, boolean winterActive) {
        return adult && hasAntlers && winterActive;
    }

    public static boolean shouldPranceUnderAurora(boolean tamed, boolean auroraActive, boolean isNight, boolean skyVisible) {
        return tamed && auroraActive && isNight && skyVisible;
    }

    /**
     * Reindeer teams keep steady traction through deep 4+ layer snow and powder snow
     * without rocketing uncontrollably across flat ground.
     */
    public static double deepSnowTeamMultiplier(double reindeerFraction, boolean snowOrPowderSurface, int snowLayers) {
        if (reindeerFraction <= 0.0 || !snowOrPowderSurface) return 1.0;
        double f = Math.max(0.0, Math.min(1.0, reindeerFraction));
        if (snowLayers >= 4) {
            return 1.0 + (DEEP_SNOW_TEAM_BONUS - 1.0) * f;
        }
        return 1.0 + 0.02 * f;
    }

    /** Reindeer are sturdy alpine draft animals: strong extra torque climbing snowy hills. */
    public static double uphillTorqueMultiplier(double reindeerFraction) {
        double f = Math.max(0.0, Math.min(1.0, reindeerFraction));
        return 1.0 + UPHILL_TORQUE_BONUS * f;
    }

    /** Preserves momentum smoothly when stepping up uneven snow drifts and slopes. */
    public static double stepMomentumKeep(double reindeerFraction, double baseKeep) {
        double f = Math.max(0.0, Math.min(1.0, reindeerFraction));
        double clampedBase = Math.max(0.0, Math.min(1.0, baseKeep));
        return clampedBase + (0.96 - clampedBase) * 0.75 * f;
    }
}

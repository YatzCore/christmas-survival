package com.christmassurvival.fishing;

import org.jetbrains.annotations.Nullable;

/**
 * Pure weight- and trophy-scaling math for smoked and cured winter fish (no Minecraft runtime dependency).
 */
public final class FishFoodRules {
    public record Stats(
            int portions,
            int totalNutrition,
            float saturationModifier,
            float frostClear,
            float glowGain,
            float drySoaked,
            float visualScale,
            boolean fastEat
    ) {}

    private FishFoodRules() {}

    /** Median fallback weight (kg) when a raw fish has no catch metadata (e.g. Creative inventory). */
    public static float defaultWeightKg(@Nullable WinterFishSpecies species) {
        if (species == null) return 0.65f;
        return switch (species) {
            case FROST_SMELT -> 0.14f;
            case PERCH -> 0.65f;
            case BURBOT -> 2.60f;
            case PIKE -> 4.20f;
            case STURGEON -> 11.50f;
        };
    }

    /** Number of table portions (1..6) a cooked or cured fish yields based on weight in kg. */
    public static int portionsForWeight(float weightKg) {
        if (weightKg < 0.4f) return 1;
        if (weightKg < 1.5f) return 2;
        if (weightKg < 4.5f) return 3;
        if (weightKg < 10.0f) return 4;
        if (weightKg < 18.0f) return 5;
        return 6;
    }

    /** Clamped visual scale for the 3D carved fish platter renderer (0.68x .. 1.28x). */
    public static float visualScale(float weightKg) {
        double norm = Math.min(1.0, Math.sqrt(Math.max(0.05f, weightKg) / 24.0));
        return (float) (0.68 + norm * 0.60);
    }

    /** Computes nutrition, saturation, warmth, portion count, and visual scale for a cooked/cured winter fish. */
    public static Stats compute(float rawWeightKg, boolean trophy, boolean cured) {
        float w = Math.max(0.05f, rawWeightKg);
        int portions = portionsForWeight(w);
        int smokedNut = Math.max(5, Math.min(28, 4 + (int) Math.round(Math.min(20.0, Math.sqrt(w) * 4.4)) + (trophy ? 2 : 0)));
        int totalNut = cured ? Math.max(4, (int) Math.round(smokedNut * 0.85)) : smokedNut;
        float saturation = cured ? (trophy ? 0.85f : 0.75f) : (trophy ? 0.95f : 0.85f);
        float frostClear = cured ? 0f : 15f + portions * 5f;
        float glowGain = cured ? 0f : 20f + portions * 6f;
        float drySoaked = cured ? 0f : 5f + portions * 2f;
        return new Stats(portions, totalNut, saturation, frostClear, glowGain, drySoaked, visualScale(w), cured);
    }
}

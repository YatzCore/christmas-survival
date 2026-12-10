package com.christmassurvival.food;

/**
 * Pure math and layout rules for placeable foods and mug clusters (no Minecraft runtime dependency).
 */
public final class PlacedFoodRules {
    public static final int MAX_MUGS = 4;
    public static final int MAX_BLINY = 4;

    private static final double[][][] MUG_LAYOUTS = {
            // 1 mug: centered
            {{0.50, 0.50}},
            // 2 mugs: side by side
            {{0.30, 0.50}, {0.70, 0.50}},
            // 3 mugs: cozy triangle
            {{0.30, 0.32}, {0.70, 0.34}, {0.50, 0.70}},
            // 4 mugs: 2x2 table cluster
            {{0.28, 0.28}, {0.72, 0.28}, {0.28, 0.72}, {0.72, 0.72}}
    };

    private static final float[] SLOT_YAW_JITTER = {0f, 18f, -15f, 26f};

    private PlacedFoodRules() {}

    /**
     * Splits total integer nutrition across {@code totalServings} bites/servings so the exact sum equals
     * {@code totalNutrition}. Remainder points go to the earliest servings.
     */
    public static int sliceNutrition(int totalNutrition, int totalServings, int servingIndex) {
        if (totalNutrition <= 0 || totalServings <= 0) return 0;
        if (servingIndex < 0 || servingIndex >= totalServings) return 0;
        int base = totalNutrition / totalServings;
        int rem = totalNutrition % totalServings;
        return servingIndex < rem ? base + 1 : base;
    }

    /** Splits a total warmth component evenly across {@code totalServings}. */
    public static float sliceWarmth(float totalWarmth, int totalServings) {
        if (totalWarmth <= 0f || totalServings <= 0) return 0f;
        return totalWarmth / totalServings;
    }

    /**
     * Returns the local {@code [x, z]} position in {@code [0, 1]} block coordinates for {@code slotIndex}
     * inside a mug cluster of size {@code count} (1..4), rotated by {@code facing2D} (0..3).
     */
    public static double[] mugSlotOffset(int count, int slotIndex, int facing2D) {
        int clampedCount = Math.max(1, Math.min(MAX_MUGS, count));
        int clampedSlot = Math.max(0, Math.min(clampedCount - 1, slotIndex));
        double[] raw = MUG_LAYOUTS[clampedCount - 1][clampedSlot];
        double dx = raw[0] - 0.5;
        double dz = raw[1] - 0.5;
        int rot = Math.floorMod(facing2D, 4);
        double rx;
        double rz;
        switch (rot) {
            case 1 -> { rx = -dz; rz = dx; }
            case 2 -> { rx = -dx; rz = -dz; }
            case 3 -> { rx = dz; rz = -dx; }
            default -> { rx = dx; rz = dz; }
        }
        return new double[]{0.5 + rx, 0.5 + rz};
    }

    /** Organic Y-rotation in degrees for a mug slot inside a cluster. */
    public static float mugSlotYaw(int slotIndex, int facing2D) {
        float base = Math.floorMod(facing2D, 4) * 90f;
        float jitter = SLOT_YAW_JITTER[Math.floorMod(slotIndex, SLOT_YAW_JITTER.length)];
        return base + jitter;
    }

    /**
     * Finds the index of the mug slot closest to {@code (localX, localZ)} among slots where {@code eligible[i]} is true.
     * Returns {@code -1} if no slot is eligible.
     */
    public static int nearestMugSlot(double localX, double localZ, int count, int facing2D, boolean[] eligible) {
        if (eligible == null || count <= 0) return -1;
        int n = Math.min(Math.min(count, MAX_MUGS), eligible.length);
        int best = -1;
        double bestDistSq = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            if (!eligible[i]) continue;
            double[] pos = mugSlotOffset(count, i, facing2D);
            double dx = localX - pos[0];
            double dz = localZ - pos[1];
            double distSq = dx * dx + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = i;
            }
        }
        return best;
    }
}

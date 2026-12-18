package com.christmassurvival.thermal;

/**
 * Pure Winter Greenhouse validation and cold crop growth modulation rules.
 */
public final class GreenhouseRules {
    public static final float MIN_GLASS_FRACTION = 0.25f;
    public static final float MIN_WARMTH_C = 10.0f;
    public static final float HARD_GROWTH_SKIP_OUTDOOR = 0.90f;
    public static final float NORMAL_GROWTH_SKIP_OUTDOOR = 0.75f;
    public static final float BONUS_GREENHOUSE_GROWTH = 0.35f;

    private GreenhouseRules() {}

    public static boolean isGreenhouseValid(RoomScan.Seal seal, int glassCeilingCount, int totalCeilingCount, float airTempC) {
        if (seal != RoomScan.Seal.SEALED || totalCeilingCount <= 0) return false;
        float glassRatio = (float) glassCeilingCount / totalCeilingCount;
        return glassRatio >= MIN_GLASS_FRACTION && airTempC >= MIN_WARMTH_C;
    }

    public static boolean shouldSkipOutdoorGrowth(boolean winterActive, boolean hardMode, boolean inGreenhouse,
                                                  float airTempC, float roll) {
        if (!winterActive || inGreenhouse || airTempC >= 2.0f) return false;
        float skipChance = hardMode ? HARD_GROWTH_SKIP_OUTDOOR : NORMAL_GROWTH_SKIP_OUTDOOR;
        return roll < skipChance;
    }
}

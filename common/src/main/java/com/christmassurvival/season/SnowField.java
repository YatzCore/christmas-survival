package com.christmassurvival.season;

/** Pure wind-shaped snow target rules: drifts pile in the lee of obstacles and scour off exposed crests. */
public final class SnowField {
    private SnowField() {}

    /** Wind exposure facts for one column, each in [0,1]. */
    public record WindFacts(float lee, float scour, float slope) {}

    /** Heights are heightmap Y: h0 here, up1..up3 upwind at distance 1..3, down3 downwind at distance 3. */
    public static WindFacts windFacts(int h0, int up1, int up2, int up3, int down3) {
        // Lee decays with the distance d of the nearest upwind obstacle: 1 - (d - 1) / 3
        float lee = 0f;
        if (up1 - h0 >= 1) {
            lee = 1f;
        } else if (up2 - h0 >= 1) {
            lee = 1f - 1f / 3f;
        } else if (up3 - h0 >= 1) {
            lee = 1f - 2f / 3f;
        }
        float scour = clamp01((h0 - (up3 + down3) / 2f) / 3f);
        float slope = clamp01(Math.abs(up1 - h0) / 2f);
        return new WindFacts(lee, scour, slope);
    }

    public static int targetLayers(float snowfall, WindFacts f, float noise01) {
        if (snowfall <= 0.015f) return 0;
        float m = Math.max(0.4f, Math.min(1.8f, 1f + 0.45f * f.lee() - 0.35f * f.scour() - 0.10f * f.slope()));
        int v = Math.round(snowfall * m + (noise01 - 0.5f) * 0.8f);
        return Math.max(0, Math.min(7, v));
    }

    /** Banked drift height against walls/doors (moved unchanged from WorldSnowEngine.computeTargetLayers). */
    public static int bankedLayers(float snowfall, float noise01, int base) {
        if (snowfall >= 1.65f) {
            float bankHeight = snowfall * (2.20f + 0.95f * noise01);
            return Math.max(base + 2, Math.min(14, Math.round(bankHeight)));
        }
        return base;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}

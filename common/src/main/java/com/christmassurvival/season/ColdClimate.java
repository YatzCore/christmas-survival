package com.christmassurvival.season;

/** Pure climate model: reference temperatures, cold-accumulation bands, drift wind and ice epoch. */
public final class ColdClimate {
    public static final float[] BAND_OFFSETS = {-10, -8, -6, -4, -2, 0, 2, 4, 6, 8, 10};
    public static final int BANDS = 11;
    public static final float COLD_MAX = 400f;
    public static final float TICK_HOURS = 1f / 1000f;

    private ColdClimate() {
    }

    public static float phaseBaseC(WinterWeatherPhase p, boolean seasonOn) {
        if (!seasonOn) {
            return 8f;
        }
        return switch (p) {
            case CLEAR -> -5f;
            case LIGHT_SNOW -> -3f;
            case HEAVY_SNOW -> -6f;
            case BLIZZARD -> -12f;
            case BLIZZARD_EASING -> -9f;
            case AFTER_BLIZZARD_CALM -> -14f;
        };
    }

    public static float diurnalC(WinterWeatherPhase p, boolean seasonOn, long dayTime) {
        float amp = (!seasonOn || !p.isSnowing()) ? 5f : 1.5f;
        long t = ((dayTime % 24000L) + 24000L) % 24000L;
        return (float) (amp * Math.cos(2.0 * Math.PI * (t - 8000L) / 24000.0));
    }

    public static float localOffsetC(float biomeBaseTemp, int y) {
        return (biomeBaseTemp - 0.25f) * 8f - Math.max(0, y - 64) / 16f;
    }

    public static float refTempC(WinterWeatherPhase p, boolean seasonOn, long dayTime) {
        return phaseBaseC(p, seasonOn) + diurnalC(p, seasonOn, dayTime);
    }

    /**
     * The air a body feels and a thermometer reads in the open (the snow-cover bands keep their own, milder
     * reference). In the season the weather sets it: a heavy snowfall is a hard frost, a blizzard a bitter one, and
     * the calm after a blizzard the coldest of all; the biome only nudges it (a warm biome is a few degrees milder,
     * not a thaw), and high ground is colder. Out of season it is the plain reference.
     */
    /**
     * Late autumn before the first snow: mild days and cooling nights, the whole of it sliding from about +8 °C toward
     * a frosty +1 °C as {@code progress} goes from 0 to 1, so the first snow comes on a freezing night.
     */
    public static float preludeAirC(float progress, long dayTime, float biomeBaseTemp, int y) {
        float p = Math.max(0f, Math.min(1f, progress));
        return 8f - 7f * p + diurnalC(WinterWeatherPhase.CLEAR, false, dayTime) + localOffsetC(biomeBaseTemp, y);
    }

    public static float airC(WinterWeatherPhase p, boolean seasonOn, long dayTime, float biomeBaseTemp, int y) {
        if (!seasonOn) return refTempC(p, false, dayTime) + localOffsetC(biomeBaseTemp, y);
        float base = switch (p) {
            case CLEAR -> -8f;
            case LIGHT_SNOW -> -7f;
            case HEAVY_SNOW -> -11f;
            case BLIZZARD -> -18f;
            case BLIZZARD_EASING -> -14f;
            case AFTER_BLIZZARD_CALM -> -17f;
        };
        float biome = Math.max(-6f, Math.min(3f, (biomeBaseTemp - 0.25f) * 4f));
        return base + diurnalC(p, true, dayTime) + biome - Math.max(0, y - 64) / 16f;
    }

    public static void advanceBands(float[] bandCold, float refTemp, boolean seasonOn, float dtHours) {
        for (int i = 0; i < BANDS; i++) {
            float t = refTemp + BAND_OFFSETS[i];
            float v = bandCold[i];
            if (seasonOn) {
                v += Math.max(0f, -t) * dtHours;
            } else {
                v -= t * dtHours;
            }
            bandCold[i] = Math.max(0f, Math.min(COLD_MAX, v));
        }
    }

    public static float localCold(float[] bandCold, float offsetC) {
        if (offsetC <= BAND_OFFSETS[0]) {
            return bandCold[0];
        }
        if (offsetC >= BAND_OFFSETS[BANDS - 1]) {
            return bandCold[BANDS - 1];
        }
        for (int i = 0; i < BANDS - 1; i++) {
            float lo = BAND_OFFSETS[i];
            float hi = BAND_OFFSETS[i + 1];
            if (offsetC <= hi) {
                float f = (offsetC - lo) / (hi - lo);
                return bandCold[i] + (bandCold[i + 1] - bandCold[i]) * f;
            }
        }
        return bandCold[BANDS - 1];
    }

    public static float[] seedBands(float worldSnowDepth) {
        float[] out = new float[BANDS];
        for (int i = 0; i < BANDS; i++) {
            float v = worldSnowDepth * 40f - Math.max(0f, BAND_OFFSETS[i]) * 4f;
            out[i] = Math.max(0f, Math.min(COLD_MAX, v));
        }
        return out;
    }

    public static int iceEpoch(float[] bandCold) {
        float sum = 0f;
        for (int i = 0; i < BANDS; i++) {
            sum += bandCold[i];
        }
        float mean = sum / BANDS;
        return mean == 0f ? 0 : 1 + Math.round(mean / COLD_MAX * 200f);
    }

    public static void blendDriftWind(float[] drift, float dirX, float dirZ, float windIntensity, boolean snowing) {
        if (!snowing) {
            return;
        }
        float k = 0.0005f * windIntensity;
        drift[0] += (dirX - drift[0]) * k;
        drift[1] += (dirZ - drift[1]) * k;
    }

    public static float[] unitDrift(float[] drift) {
        float len = (float) Math.sqrt(drift[0] * drift[0] + drift[1] * drift[1]);
        if (!(len >= 1e-4f)) {
            return new float[]{1f, 0f};
        }
        return new float[]{drift[0] / len, drift[1] / len};
    }

    public static boolean needsIceWork(boolean seasonOn, int chunkIceEpoch, int targetIceEpoch) {
        return seasonOn ? chunkIceEpoch != targetIceEpoch : chunkIceEpoch > 0;
    }
}

package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import static com.christmassurvival.season.WinterWeatherPhase.*;
import static org.junit.jupiter.api.Assertions.*;

class ColdClimateTest {
    @Test void calmNightIsColdestClearAfternoonWarmest() {
        float calmNight = ColdClimate.refTempC(AFTER_BLIZZARD_CALM, true, 20000);
        float clearNoonish = ColdClimate.refTempC(CLEAR, true, 8000);
        assertEquals(-19f, calmNight, 0.01f);
        assertEquals(0f, clearNoonish, 0.01f);
        assertEquals(-12f + 1.5f, ColdClimate.refTempC(BLIZZARD, true, 8000), 0.01f);
    }
    @Test void localOffsetFromBiomeAndAltitude() {
        assertEquals(4.4f, ColdClimate.localOffsetC(0.8f, 64), 0.01f);    // plains
        assertEquals(-2f, ColdClimate.localOffsetC(0.0f, 64), 0.01f);     // snowy plains
        assertEquals(-2f - 4f, ColdClimate.localOffsetC(0.0f, 128), 0.01f);
        assertEquals(-2f, ColdClimate.localOffsetC(0.0f, 30), 0.01f);     // no bonus below 64
    }
    @Test void seasonOnColdNeverShrinks() {
        float[] b = new float[ColdClimate.BANDS];
        b[10] = 50f;
        ColdClimate.advanceBands(b, 0f, true, 1f);      // 0°C ref: +10 band is warm
        assertEquals(50f, b[10], 1e-4);                 // unchanged, not melted
        assertEquals(10f, b[0], 1e-4);                  // −10 band gained 10 FDH
    }
    @Test void seasonOffWarmBandsDecay() {
        float[] b = new float[ColdClimate.BANDS];
        java.util.Arrays.fill(b, 100f);
        ColdClimate.advanceBands(b, 8f, false, 1f);
        assertEquals(102f, b[0], 1e-4);  // −10 band: t = −2, still freezing, grows
        assertEquals(82f, b[10], 1e-4);  // +10 band: t = 18, thaws
    }
    @Test void localColdInterpolatesAndClamps() {
        float[] b = new float[ColdClimate.BANDS];
        for (int i = 0; i < b.length; i++) b[i] = i * 10f;
        assertEquals(55f, ColdClimate.localCold(b, 1f), 1e-4);
        assertEquals(0f, ColdClimate.localCold(b, -99f), 1e-4);
        assertEquals(100f, ColdClimate.localCold(b, 99f), 1e-4);
    }
    @Test void seedMatchesDepth() {
        assertArrayEquals(new float[ColdClimate.BANDS], ColdClimate.seedBands(0f));
        float[] s = ColdClimate.seedBands(4f);
        assertEquals(160f, s[0], 1e-4);
        assertEquals(120f, s[10], 1e-4);
    }
    @Test void iceEpochZeroOnlyWhenNoCold() {
        assertEquals(0, ColdClimate.iceEpoch(new float[ColdClimate.BANDS]));
        float[] b = new float[ColdClimate.BANDS]; b[0] = 0.01f;
        assertEquals(1, ColdClimate.iceEpoch(b));
    }
    @Test void iceWorkWhileIdleWhenEpochBehind() {
        assertTrue(ColdClimate.needsIceWork(true, 10, 11));
        assertFalse(ColdClimate.needsIceWork(true, 11, 11));
        assertTrue(ColdClimate.needsIceWork(false, 5, 0));
        assertFalse(ColdClimate.needsIceWork(false, 0, 0));
    }
    @Test void driftWindNeverNaN() {
        assertArrayEquals(new float[]{1f, 0f}, ColdClimate.unitDrift(new float[]{0f, 0f}));
        float[] d = {1f, 0f};
        ColdClimate.blendDriftWind(d, 0f, 1f, 1f, false);
        assertArrayEquals(new float[]{1f, 0f}, d);
        ColdClimate.blendDriftWind(d, 0f, 1f, 1f, true);
        assertTrue(d[1] > 0f && !Float.isNaN(d[0]));
    }

    @org.junit.jupiter.api.Test
    void heavySnowIsAHardFrostEvenInPlains() {
        float plainsHeavy = ColdClimate.airC(WinterWeatherPhase.HEAVY_SNOW, true, 8000, 0.8f, 64);
        assertTrue(plainsHeavy <= -7f, "heavy snow in plains should be a hard frost, got " + plainsHeavy);
        float plainsBlizzard = ColdClimate.airC(WinterWeatherPhase.BLIZZARD, true, 20000, 0.8f, 64);
        assertTrue(plainsBlizzard < plainsHeavy - 5f, "a blizzard is much colder than snowfall");
        float desert = ColdClimate.airC(WinterWeatherPhase.HEAVY_SNOW, true, 8000, 2.0f, 64);
        assertTrue(desert < 0f, "even a warm biome freezes in heavy snow, got " + desert);
        float coldest = ColdClimate.airC(WinterWeatherPhase.AFTER_BLIZZARD_CALM, true, 20000, 0.0f, 64);
        assertTrue(coldest >= -24f, "a stove house must still be heatable, got " + coldest);
        assertEquals(ColdClimate.refTempC(WinterWeatherPhase.CLEAR, false, 8000) + ColdClimate.localOffsetC(0.8f, 64),
                ColdClimate.airC(WinterWeatherPhase.CLEAR, false, 8000, 0.8f, 64), 1e-4f);
    }
}

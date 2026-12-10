package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WinterPreludeTest {
    private static final int DAY = WinterPrelude.DAY;

    @Test
    void announcementsComeInOrder() {
        assertEquals(WinterPrelude.STAGE_INTRO, WinterPrelude.stageFor(3L * DAY));
        assertEquals(WinterPrelude.STAGE_INTRO, WinterPrelude.stageFor(2L * DAY + 1));
        assertEquals(WinterPrelude.STAGE_TWO_DAYS, WinterPrelude.stageFor(2L * DAY));
        assertEquals(WinterPrelude.STAGE_ONE_DAY, WinterPrelude.stageFor(DAY));
        assertEquals(WinterPrelude.STAGE_CLOUDS, WinterPrelude.stageFor(WinterPrelude.CLOUDS_TICKS));
        assertEquals(WinterPrelude.STAGE_DONE, WinterPrelude.stageFor(0));
        long last = -1;
        for (long r = 3L * DAY; r >= 0; r -= 100) {
            int s = WinterPrelude.stageFor(r);
            assertTrue(s >= last, "stages never go back");
            last = s;
        }
    }

    @Test
    void airCoolsThroughThePreludeAndMeetsWinter() {
        assertEquals(0f, WinterPrelude.progress(3L * DAY, 3), 1e-4f);
        assertEquals(1f, WinterPrelude.progress(0, 3), 1e-4f);
        // plains at noon: mild at the start, near freezing by the end, and winter's first day is colder still
        float start = ColdClimate.preludeAirC(0f, 6000, 0.8f, 64);
        float end = ColdClimate.preludeAirC(1f, 6000, 0.8f, 64);
        float endNight = ColdClimate.preludeAirC(1f, 18000, 0.8f, 64);
        assertTrue(start > 10f, "late autumn starts mild, got " + start);
        assertTrue(end < start - 5f, "it cools day by day");
        assertTrue(endNight < 2f, "the last night is close to frost, got " + endNight);
        float winter = ColdClimate.airC(WinterWeatherPhase.LIGHT_SNOW, true, 18000, 0.8f, 64);
        assertTrue(winter < endNight, "the first snow is colder than the last autumn night");
    }

    @Test
    void russianPluralForms() {
        assertEquals("one", WinterPrelude.pluralForm(1));
        assertEquals("few", WinterPrelude.pluralForm(3));
        assertEquals("many", WinterPrelude.pluralForm(5));
        assertEquals("many", WinterPrelude.pluralForm(11));
        assertEquals("one", WinterPrelude.pluralForm(21));
        assertEquals("many", WinterPrelude.pluralForm(12));
    }
}

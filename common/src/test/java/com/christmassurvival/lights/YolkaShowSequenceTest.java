package com.christmassurvival.lights;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class YolkaShowSequenceTest {
    @Test
    void showPhasesTransitionFromBlackoutToRunupToComboToFinale() {
        var blackout = YolkaShowSequence.bulb(YolkaShowSequence.Kind.SHOW_CLASSIC, 10f, 0);
        assertEquals(0.0f, blackout.brightness(), 0.001f);

        var runup = YolkaShowSequence.bulb(YolkaShowSequence.Kind.SHOW_CLASSIC, 100f, 0);
        assertTrue(runup.brightness() > 0.0f);

        var combo = YolkaShowSequence.bulb(YolkaShowSequence.Kind.SHOW_CLASSIC, 400f, 1);
        assertTrue(combo.brightness() > 0.0f);

        var kremlinFinale = YolkaShowSequence.bulb(YolkaShowSequence.Kind.SHOW_KREMLIN, 1050f, 0);
        assertTrue(kremlinFinale.brightness() > 0.0f);
        assertTrue(kremlinFinale.rgb() == 0xD4141A || kremlinFinale.rgb() == 0xFFD700
                || kremlinFinale.rgb() == 0xE82424 || kremlinFinale.rgb() == 0xFFCC33);
    }

    @Test
    void flickersHaveShortBoundedDurations() {
        assertEquals(20, YolkaShowSequence.Kind.FLICKER_1.durationTicks());
        assertEquals(25, YolkaShowSequence.Kind.FLICKER_2.durationTicks());
        assertEquals(1200, YolkaShowSequence.Kind.SHOW_CLASSIC.durationTicks());
        assertEquals(1200, YolkaShowSequence.Kind.SHOW_KREMLIN.durationTicks());
        assertEquals(0.0f, YolkaShowSequence.bulb(YolkaShowSequence.Kind.FLICKER_1, 20f, 0).brightness());
    }
}

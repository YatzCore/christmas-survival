package com.christmassurvival.lights;

import com.christmassurvival.lights.LightColors.Preset;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LightShowTest {
    private static final int[] P = LightColors.palette(Preset.CLASSIC, List.of());

    @Test
    void powerOffIsDark() {
        assertEquals(0.0f, LightShow.bulb(LightMode.STEADY, P, 5, 1f, false, 0, 0).brightness());
    }

    @Test
    void steadyIsFullAndStill() {
        assertEquals(1.0f, LightShow.bulb(LightMode.STEADY, P, 5, 1f, true, 0, 0).brightness(), 1e-4);
        assertEquals(1.0f, LightShow.bulb(LightMode.STEADY, P, 5, 1f, true, 137, 0).brightness(), 1e-4);
    }

    @Test
    void brightnessScales() {
        assertEquals(0.4f, LightShow.bulb(LightMode.STEADY, P, 5, 0.4f, true, 0, 3).brightness(), 0.001);
    }

    @Test
    void chaseMoves() {
        assertNotEquals(brightest(LightMode.CHASE, 0), brightest(LightMode.CHASE, 40));
    }

    @Test
    void fadeIsUniform() {
        float b0 = LightShow.bulb(LightMode.FADE, P, 5, 1f, true, 57, 0).brightness();
        for (int i = 1; i < 12; i++) {
            assertEquals(b0, LightShow.bulb(LightMode.FADE, P, 5, 1f, true, 57, i).brightness(), 1e-5);
        }
    }

    @Test
    void coloursAlternatePerBulb() {
        int[] rg = LightColors.palette(Preset.RED_GREEN, List.of());
        assertNotEquals(LightShow.bulb(LightMode.STEADY, rg, 5, 1f, true, 0, 0).rgb(),
                LightShow.bulb(LightMode.STEADY, rg, 5, 1f, true, 0, 1).rgb());
    }

    @Test
    void speedFasterChangesMore() {
        float slow = Math.abs(LightShow.bulb(LightMode.WAVES, P, 1, 1f, true, 10, 3).brightness()
                - LightShow.bulb(LightMode.WAVES, P, 1, 1f, true, 15, 3).brightness());
        float fast = Math.abs(LightShow.bulb(LightMode.WAVES, P, 10, 1f, true, 10, 3).brightness()
                - LightShow.bulb(LightMode.WAVES, P, 10, 1f, true, 15, 3).brightness());
        assertTrue(fast > slow, "fast " + fast + " slow " + slow);
    }

    @Test
    void blockGlowStableWithin10Ticks() {
        assertEquals(LightShow.blockGlow(LightMode.CYCLE, P, 5, 100, 2, 12),
                LightShow.blockGlow(LightMode.CYCLE, P, 5, 109, 2, 12));
    }

    @Test
    void classicMatchesToday() {
        assertEquals(7, P.length);
        assertEquals(0xFF242E, P[0]); // WallLightsRenderer Ruby Red (1.00, 0.14, 0.18)
    }

    private static int brightest(LightMode mode, float t) {
        int best = 0;
        float bestB = -1;
        for (int i = 0; i < 12; i++) {
            float b = LightShow.bulb(mode, P, 5, 1f, true, t, i).brightness();
            if (b > bestB) {
                bestB = b;
                best = i;
            }
        }
        return best;
    }
}

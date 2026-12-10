package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FrostRulesTest {
    @Test
    void frostGrowsWithTheCold() {
        assertEquals(0f, FrostRules.coldness(5f));
        assertEquals(0f, FrostRules.coldness(-1f));
        assertTrue(FrostRules.coldness(-5f) > 0f && FrostRules.coldness(-5f) < 1f, "a clear winter day: some ferns");
        assertTrue(FrostRules.coldness(-10f) > FrostRules.coldness(-5f), "a winter night: more");
        assertEquals(1f, FrostRules.coldness(-20f), "a blizzard: the whole pane");
    }

    @Test
    void aStoveKeepsTheWindowsClear() {
        assertEquals(0f, FrostRules.heatFactor(2f));
        assertTrue(FrostRules.heatFactor(6f) > 0f && FrostRules.heatFactor(6f) < 1f);
        assertEquals(1f, FrostRules.heatFactor(20f));
    }

    @Test
    void frostCreepsInAndThawsFaster() {
        float f = 0f;
        int grow = 0;
        while (f < 1f) {
            f = FrostRules.approach(f, 1f);
            grow++;
        }
        int thaw = 0;
        while (f > 0f) {
            f = FrostRules.approach(f, 0f);
            thaw++;
        }
        assertTrue(grow > 400 && grow < 800, "about half a minute to frost over: " + grow);
        assertTrue(thaw < grow, "a lit stove thaws it faster than it grew");
        assertEquals(0.5f, FrostRules.approach(0.5f, 0.5f));
    }

    @Test
    void peepholeFreezesOverFasterInHardFrost() {
        assertEquals(0.25f, FrostRules.holeRadius(0.25f, 0f, 0.5f));
        assertTrue(FrostRules.holeRadius(0.25f, 1000f, 1f) < FrostRules.holeRadius(0.25f, 1000f, 0.2f));
        assertEquals(0f, FrostRules.holeRadius(0.25f, 5000f, 0f));
    }
}

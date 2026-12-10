package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InsulationRulesTest {
    @Test
    void scarfBlocksDryBlizzardButLosesInsulationWhenSoaked() {
        float scarfOnly = InsulationRules.totalInsulation(
                true, false, false, false, false, false, false, 0, 0, 0);
        assertEquals(0.85f, scarfOnly, 0.001f);
        assertTrue(scarfOnly >= InsulationRules.BLIZZARD_IMMUNITY_THRESHOLD);

        float wet = InsulationRules.effectiveInsulation(scarfOnly, 50f);
        assertEquals(0.85f * 0.35f, wet, 0.001f);
        assertTrue(wet < InsulationRules.BLIZZARD_IMMUNITY_THRESHOLD);
    }

    @Test
    void snowflakeFullSetExceedsBlizzardImmunityThreshold() {
        float raw = InsulationRules.totalInsulation(
                false, true, true, false, false, false, false, 0, 0, 0);
        assertTrue(raw >= InsulationRules.BLIZZARD_IMMUNITY_THRESHOLD);
    }

    @Test
    void fullSantaSuitCapsAtOneHundredPercent() {
        float raw = InsulationRules.totalInsulation(
                false, false, false, false, false, false, true, 3, 0, 0);
        assertEquals(1.0f, raw, 0.001f);
    }

    @Test
    void fullFurSetExceedsBlizzardImmunityThresholdWithoutDoubleCounting() {
        float ushankaOnly = InsulationRules.totalInsulation(
                false, false, false, false, false, false, false, 0, 0, 0, true, false, false);
        assertEquals(0.25f, ushankaOnly, 0.001f);

        float fullFurSet = InsulationRules.totalInsulation(
                false, false, false, false, false, false, false, 0, 0, 0, true, true, true);
        assertEquals(0.90f, fullFurSet, 0.001f);
        assertTrue(fullFurSet >= InsulationRules.BLIZZARD_IMMUNITY_THRESHOLD);
    }
}

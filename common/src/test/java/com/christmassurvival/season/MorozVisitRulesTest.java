package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MorozVisitRulesTest {
    @Test
    void blizzardChanceDoublesOnNewYearsEve() {
        assertEquals(0.04f, MorozVisitRules.blizzardChance(0.04f, LocalDate.of(2026, 12, 20)), 0.0001f);
        assertEquals(0.08f, MorozVisitRules.blizzardChance(0.04f, LocalDate.of(2026, 12, 31)), 0.0001f);
        assertEquals(0.08f, MorozVisitRules.blizzardChance(0.04f, LocalDate.of(2027, 1, 1)), 0.0001f);
    }

    @Test
    void summonRequiresNightRedStarAndCooldown() {
        assertTrue(MorozVisitRules.canSummon(true, true, 10, -999, 3));
        assertFalse(MorozVisitRules.canSummon(false, true, 10, -999, 3));
        assertFalse(MorozVisitRules.canSummon(true, false, 10, -999, 3));
        assertFalse(MorozVisitRules.canSummon(true, true, 12, 10, 3));
        assertTrue(MorozVisitRules.canSummon(true, true, 13, 10, 3));
    }

    @Test
    void threeShoutsWithinThirtySecondsTriggers() {
        assertFalse(MorozVisitRules.hasThreeShouts(List.of(100L, 200L), 250L, 600L));
        assertFalse(MorozVisitRules.hasThreeShouts(List.of(100L, 800L, 900L), 900L, 600L));
        assertTrue(MorozVisitRules.hasThreeShouts(List.of(400L, 600L, 900L), 900L, 600L));
    }
}

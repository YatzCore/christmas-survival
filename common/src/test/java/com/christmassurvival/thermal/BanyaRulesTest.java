package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BanyaRulesTest {
    private static final float DT = 0.5f;

    /** Steps until the condition holds, returning the seconds it took (fails after 10 minutes). */
    private static float stepUntil(BanyaRules.State s, int steam, boolean shelf, boolean towel, BanyaRules.Cooling c,
                                   java.util.function.Predicate<BanyaRules.State> done, long[] clock) {
        float t = 0;
        while (!done.test(s)) {
            BanyaRules.step(s, steam, shelf, towel, c, DT, clock[0] += 10);
            t += DT;
            assertTrue(t < 600, "never reached the condition");
        }
        return t;
    }

    @Test
    void strongerSteamUpperShelfHeatFasterAndTowelSoftens() {
        assertTrue(BanyaRules.heatGainPerSecond(3, false, false) > BanyaRules.heatGainPerSecond(1, false, false));
        assertTrue(BanyaRules.heatGainPerSecond(2, true, false) > BanyaRules.heatGainPerSecond(2, false, false));
        assertTrue(BanyaRules.heatGainPerSecond(2, false, true) < BanyaRules.heatGainPerSecond(2, false, false));
        assertEquals(0f, BanyaRules.heatGainPerSecond(0, true, false));

        long[] clock = {0};
        float toHot = stepUntil(new BanyaRules.State(), 2, false, false, BanyaRules.Cooling.AIR,
                st -> st.heat >= BanyaRules.HOT, clock);
        assertTrue(toHot >= 10 && toHot <= 30, "medium steam should take 10-30 s to get hot, took " + toHot);
    }

    @Test
    void roundCountsOnlyAfterGettingHotThenCoolingDown() {
        BanyaRules.State s = new BanyaRules.State();
        long[] clock = {0};
        // Warm but never hot: cooling off counts nothing
        stepUntil(s, 1, false, false, BanyaRules.Cooling.AIR, st -> st.heat >= 30, clock);
        stepUntil(s, 0, false, false, BanyaRules.Cooling.AIR, st -> st.heat <= 0, clock);
        assertEquals(0, s.rounds);

        stepUntil(s, 3, false, false, BanyaRules.Cooling.AIR, st -> st.heat >= BanyaRules.HOT, clock);
        int round = 0;
        while (round == 0) round = BanyaRules.step(s, 0, false, false, BanyaRules.Cooling.AIR, DT, clock[0] += 10);
        assertEquals(1, round);
        assertFalse(s.contrast, "air cooling is not a contrast");
    }

    @Test
    void snowAndIceHoleCoolFastAndCountAsContrast() {
        BanyaRules.State s = new BanyaRules.State();
        long[] clock = {0};
        stepUntil(s, 3, true, false, BanyaRules.Cooling.AIR, st -> st.heat >= 70, clock);
        float snow = stepUntil(s, 0, false, false, BanyaRules.Cooling.SNOW, st -> st.rounds == 1, clock);
        assertTrue(s.contrast);

        BanyaRules.State a = new BanyaRules.State();
        stepUntil(a, 3, true, false, BanyaRules.Cooling.AIR, st -> st.heat >= 70, clock);
        float air = stepUntil(a, 0, false, false, BanyaRules.Cooling.AIR, st -> st.rounds == 1, clock);
        assertTrue(snow < air / 3, "snow " + snow + " vs air " + air);

        BanyaRules.State ice = new BanyaRules.State();
        stepUntil(ice, 3, true, false, BanyaRules.Cooling.AIR, st -> st.heat >= 70, clock);
        assertEquals(1, BanyaRules.step(ice, 0, false, false, BanyaRules.Cooling.ICE_HOLE, DT, clock[0] += 10));
        assertTrue(ice.contrast);
    }

    @Test
    void roundsCapAtThreeAndAreForgottenAfterALongBreak() {
        BanyaRules.State s = new BanyaRules.State();
        long[] clock = {0};
        for (int i = 0; i < 5; i++) {
            stepUntil(s, 3, false, false, BanyaRules.Cooling.AIR, st -> st.heat >= BanyaRules.HOT, clock);
            stepUntil(s, 0, false, false, BanyaRules.Cooling.WATER, st -> st.heat <= 0, clock);
        }
        assertEquals(BanyaRules.MAX_ROUNDS, s.rounds);
        // A fourth cycle earns nothing more
        stepUntil(s, 3, false, false, BanyaRules.Cooling.AIR, st -> st.heat >= BanyaRules.HOT, clock);
        int extra = 0;
        while (s.heat > 0) extra = Math.max(extra, BanyaRules.step(s, 0, false, false, BanyaRules.Cooling.WATER, DT, clock[0] += 10));
        assertEquals(0, extra, "rounds past the third must not reward again");
        clock[0] += BanyaRules.ROUND_MEMORY_TICKS + 1;
        BanyaRules.step(s, 0, false, false, BanyaRules.Cooling.AIR, DT, clock[0]);
        assertEquals(0, s.rounds);
    }

    @Test
    void stagesFollowHeat() {
        assertEquals(BanyaRules.Stage.COOL, BanyaRules.Stage.of(0));
        assertEquals(BanyaRules.Stage.WARM, BanyaRules.Stage.of(20));
        assertEquals(BanyaRules.Stage.HOT, BanyaRules.Stage.of(BanyaRules.HOT));
        assertEquals(BanyaRules.Stage.SCALDING, BanyaRules.Stage.of(85));
        assertEquals(BanyaRules.Stage.BURNING, BanyaRules.Stage.of(100));
    }

    @Test
    void overheatAndStingsNeverTakeHealthBelowOneHeart() {
        for (float hp = 0f; hp <= 20f; hp += 0.25f) {
            assertTrue(hp - BanyaRules.overheatDamage(hp) >= Math.min(hp, BanyaRules.MIN_HEALTH) - 1e-4f, "overheat at " + hp);
            assertTrue(hp - BanyaRules.stingDamage(hp, 0.5f) >= Math.min(hp, BanyaRules.MIN_HEALTH) - 1e-4f, "sting at " + hp);
        }
        assertEquals(0.5f, BanyaRules.stingDamage(20f, 0.5f), 1e-6f);
        assertEquals(0f, BanyaRules.stingDamage(2f, 0.5f), 1e-6f);
    }

    @Test
    void cappedMeleeHitNeverKillsEvenWithACrit() {
        float[] swings = {0.2f, 0.5f, 1.0f, 7.0f, 25.0f};
        for (float base : swings) {
            for (float hp = 0.5f; hp <= 40f; hp += 0.25f) {
                float preCrit = base + BanyaRules.cappedHitBonus(base, hp, 0.5f);
                assertTrue(preCrit >= 0f);
                assertTrue(preCrit <= 0.5f + 1e-6f, "nettle hit too strong: " + preCrit);
                assertTrue(preCrit <= base + 1e-6f, "a weak swing must not get stronger");
                float crit = preCrit * BanyaRules.CRIT_MARGIN;
                assertTrue(hp - crit >= Math.min(hp, BanyaRules.MIN_HEALTH) - 1e-4f, "lethal at hp " + hp + " base " + base);
            }
            assertEquals(0f, base + BanyaRules.cappedHitBonus(base, 20f, 0f), 1e-6f, "birch and oak only slap");
        }
    }

    @Test
    void douseFinishesARoundRightNextToTheStove() {
        BanyaRules.State s = new BanyaRules.State();
        long[] clock = {0};
        stepUntil(s, 3, false, false, BanyaRules.Cooling.AIR, st -> st.heat >= 40, clock);
        assertFalse(BanyaRules.douse(s, clock[0]), "warm but never hot: no contrast");
        stepUntil(s, 3, false, false, BanyaRules.Cooling.AIR, st -> st.heat >= BanyaRules.HOT + 10, clock);
        float before = s.heat;
        assertTrue(BanyaRules.douse(s, clock[0]));
        assertEquals(before - BanyaRules.DOUSE_COOL, s.heat, 1e-4);
        assertTrue(s.contrast);
        // Still standing in steam: the douse holds the heat off and the round completes
        int round = 0;
        for (int i = 0; i < 10 && round == 0; i++) {
            round = BanyaRules.step(s, 3, false, false, BanyaRules.Cooling.AIR, DT, clock[0] += 10);
        }
        assertEquals(1, round, "dousing in the steam room should finish the round");
        assertTrue(s.contrast, "the douse counts as a cold contrast");
        // After the douse wears off the steam heats again
        clock[0] += BanyaRules.DOUSE_TICKS;
        float h = s.heat;
        BanyaRules.step(s, 3, false, false, BanyaRules.Cooling.AIR, DT, clock[0] += 10);
        assertTrue(s.heat > h);
    }

    @Test
    void rewardMultiplierStacksAndIsCapped() {
        assertEquals(1f, BanyaRules.rewardMultiplier(false, false, false), 1e-6);
        assertEquals(1.5f, BanyaRules.rewardMultiplier(true, false, false), 1e-6);
        assertTrue(BanyaRules.rewardMultiplier(true, true, false) > BanyaRules.rewardMultiplier(true, false, false));
        assertTrue(BanyaRules.rewardMultiplier(true, true, true) <= BanyaRules.REWARD_CAP);
        assertEquals(1.25f, BanyaRules.rewardMultiplier(false, true, false), 1e-6);
    }
}

package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThermalRulesTest {
    @Test
    void blizzardBuildsFrostSlowlyWhenUninsulated() {
        ThermalState st = new ThermalState();
        ThermalRules.Exposure blizzard = new ThermalRules.Exposure(true, false, false, false, false);
        for (int i = 0; i < 12; i++) {
            ThermalRules.stepPlayer(st, blizzard, 0f, 0.5f);
        }
        assertTrue(st.frost > 20f && st.frost < 40f, "Expected steady frost buildup: " + st.frost);
        assertEquals(ThermalState.FrostStage.CHILLED, st.stage());
    }

    @Test
    void highInsulationBlocksDryBlizzardCompletely() {
        ThermalState st = new ThermalState();
        ThermalRules.Exposure blizzard = new ThermalRules.Exposure(true, false, false, false, false);
        for (int i = 0; i < 20; i++) {
            ThermalRules.stepPlayer(st, blizzard, 0.90f, 0.5f);
        }
        assertEquals(0f, st.frost, 0.001f);
    }

    @Test
    void soakedLakeWaterChillsEvenThroughFullWinterGear() {
        ThermalState st = new ThermalState();
        ThermalRules.Exposure water = new ThermalRules.Exposure(false, false, true, false, false);
        for (int i = 0; i < 10; i++) {
            ThermalRules.stepPlayer(st, water, 1.0f, 0.5f);
        }
        assertTrue(st.soaked >= 90f, "Expected player to become soaked");
        assertTrue(st.frost > 20f, "Soaked icy water should chill through clothes: " + st.frost);
    }

    @Test
    void hearthGlowAbsorbsColdAndMeltsFrost() {
        ThermalState st = new ThermalState(50f, 80f, 40f, false, 0);
        ThermalRules.Exposure blizzard = new ThermalRules.Exposure(true, false, false, false, false);
        for (int i = 0; i < 6; i++) {
            ThermalRules.stepPlayer(st, blizzard, 0f, 0.5f);
        }
        assertTrue(st.frost < 25f, "Hearth Glow should melt existing frost: " + st.frost);
        assertTrue(st.soaked < 20f, "Hearth Glow should dry soaked clothes: " + st.soaked);
        assertTrue(st.hearthGlow < 80f, "Hearth Glow reserve should be spent absorbing cold");
    }

    @Test
    void mercyFrostbiteNeverReducesHealthBelowOneHeart() {
        assertTrue(ThermalRules.shouldApplyMercyDamage(95f, 10.0f));
        assertEquals(1.0f, ThermalRules.mercyDamageAmount(10.0f), 0.001f);
        assertEquals(0.5f, ThermalRules.mercyDamageAmount(2.5f), 0.001f);
        assertFalse(ThermalRules.shouldApplyMercyDamage(100f, 2.0f));
        assertEquals(0f, ThermalRules.mercyDamageAmount(2.0f), 0.001f);
    }

    @Test
    void mobCrystallizesAtFullFrostAndThawsSafelyNearWarmPlayer() {
        ThermalState mob = new ThermalState();
        ThermalRules.Exposure blizzard = new ThermalRules.Exposure(true, false, false, false, false);
        ThermalRules.MobStepResult last = ThermalRules.MobStepResult.NONE;
        for (int i = 0; i < 40 && !mob.crystallized; i++) {
            last = ThermalRules.stepMob(mob, blizzard, 0.5f);
        }
        assertTrue(mob.crystallized);
        assertEquals(ThermalRules.MobStepResult.CRYSTALLIZED, last);

        // Warm player rescues the crystal-frozen mob safely
        ThermalRules.Exposure warmRescue = new ThermalRules.Exposure(true, false, false, false, true);
        ThermalRules.MobStepResult rescueResult = ThermalRules.MobStepResult.NONE;
        for (int i = 0; i < 20 && mob.crystallized; i++) {
            rescueResult = ThermalRules.stepMob(mob, warmRescue, 0.5f);
        }
        assertFalse(mob.crystallized);
        assertEquals(ThermalRules.MobStepResult.THAWED_SAFELY, rescueResult);
        assertTrue(mob.thawGraceTicks > 0);
    }

    @Test
    void pickaxeDealsDoubleShatterBonus() {
        assertEquals(12.0f, ThermalRules.shatterDamage(6.0f, true), 0.001f);
        assertEquals(9.0f, ThermalRules.shatterDamage(5.0f, false), 0.001f);
        assertEquals(8.0f, ThermalRules.shatterDamage(2.0f, true), 0.001f);
    }

    @Test
    void banyaSteamDriesInstantlyAndRaisesGlowAbovePassiveCap() {
        ThermalState st = new ThermalState(40f, 60f, 80f, false, 0);
        ThermalRules.Exposure banya = new ThermalRules.Exposure(false, false, false, true, false, true);
        for (int i = 0; i < 6; i++) {
            ThermalRules.stepPlayer(st, banya, 0f, 0.5f);
        }
        assertEquals(0f, st.soaked, 0.001f);
        assertEquals(0f, st.frost, 0.001f);
        assertTrue(st.hearthGlow > ThermalRules.HEARTH_PASSIVE_GLOW_CAP);
        assertTrue(st.hearthGlow <= ThermalRules.BANYA_GLOW_CAP);
    }

    @Test
    void hardenedCutsFrostBuildupBySeventyFivePercent() {
        ThermalState normal = new ThermalState();
        ThermalState hardened = new ThermalState();
        ThermalRules.Exposure blizzard = new ThermalRules.Exposure(true, false, false, false, false);
        for (int i = 0; i < 10; i++) {
            ThermalRules.stepPlayer(normal, blizzard, 0f, 0.5f, false);
            ThermalRules.stepPlayer(hardened, blizzard, 0f, 0.5f, true);
        }
        assertEquals(normal.frost * 0.25f, hardened.frost, 0.01f);
    }

    private static ThermalRules.Exposure air(float c) {
        return new ThermalRules.Exposure(false, false, false, false, false, false, c);
    }

    @Test
    void freezingAirChillsTheUndressedAndSparesTheDressed() {
        ThermalState bare = new ThermalState();
        ThermalState dressed = new ThermalState();
        for (int i = 0; i < 120; i++) {   // one minute at -20 °C
            ThermalRules.stepPlayer(bare, air(-20f), 0f, 0.5f);
            ThermalRules.stepPlayer(dressed, air(-20f), 1.1f, 0.5f);
        }
        assertTrue(bare.frost > 20f && bare.frost < 30f, "about chilled after a minute bare: " + bare.frost);
        assertEquals(0f, dressed.frost, 0.001f, "shuba, ushanka, valenki and mittens keep -20 out");
    }

    @Test
    void mildAirDoesNothingAndAColderNightIsWorse() {
        ThermalState mild = new ThermalState();
        ThermalState cold = new ThermalState();
        ThermalState bitter = new ThermalState();
        for (int i = 0; i < 60; i++) {
            ThermalRules.stepPlayer(mild, air(4f), 0f, 0.5f);
            ThermalRules.stepPlayer(cold, air(-8f), 0f, 0.5f);
            ThermalRules.stepPlayer(bitter, air(-25f), 0f, 0.5f);
        }
        assertEquals(0f, mild.frost, 0.001f);
        assertTrue(cold.frost > 0f && bitter.frost > cold.frost * 2f);
        assertEquals(0f, ThermalRules.airColdPerSecond(Float.NaN));
    }

    @Test
    void wetInFrostyAirIsDangerousEvenWithoutABlizzard() {
        ThermalState dry = new ThermalState();
        ThermalState wet = new ThermalState();
        wet.soaked = 60f;
        for (int i = 0; i < 20; i++) {
            ThermalRules.stepPlayer(dry, air(-15f), 0.5f, 0.5f);
            ThermalRules.stepPlayer(wet, air(-15f), 0.5f, 0.5f);
        }
        assertTrue(wet.frost > dry.frost + 10f, "wet " + wet.frost + " vs dry " + dry.frost);
    }

    @Test
    void aRoofTakesTheWindOffAndACellarStaysAboveFreezing() {
        assertEquals(-20f, AirTemperature.shelteredC(-20f, true, 0), 0.001f);
        assertEquals(-14f, AirTemperature.shelteredC(-20f, false, 0), 0.001f);
        assertEquals(AirTemperature.CELLAR_C, AirTemperature.shelteredC(-20f, false, 20), 0.001f);
        assertTrue(AirTemperature.shelteredC(-20f, false, 6) < 0f && AirTemperature.shelteredC(-20f, false, 6) > -14f);
    }

    @Test
    void blizzardProofClothesKeepFrostyAirOut() {
        ThermalState st = new ThermalState();
        for (int i = 0; i < 240; i++) ThermalRules.stepPlayer(st, air(-20f), InsulationRules.BLIZZARD_IMMUNITY_THRESHOLD, 0.5f);
        assertEquals(0f, st.frost, 0.001f);
    }

    @Test
    void blizzardFrostFadesInMildFrostButNotInBitterCold() {
        ThermalState mild = new ThermalState();
        ThermalState bitter = new ThermalState();
        mild.frost = 60f;
        bitter.frost = 60f;
        for (int i = 0; i < 20; i++) {
            ThermalRules.stepPlayer(mild, air(-6f), 0.5f, 0.5f);   // 0.0125/s after clothes: the body wins
            ThermalRules.stepPlayer(bitter, air(-25f), 0f, 0.5f);
        }
        assertTrue(mild.frost < 20f, "thawing: " + mild.frost);
        assertTrue(bitter.frost > 60f, "still freezing: " + bitter.frost);
    }

    @Test
    void aThermometerCreepsTowardTheAirInsteadOfJumping() {
        float r = -15f;
        r = AirTemperature.lag(r, 20f, 1f);
        assertTrue(r > -15f && r < -12f, "one second in: " + r);
        float twenty = -15f;
        for (int i = 0; i < 20; i++) twenty = AirTemperature.lag(twenty, 20f, 1f);
        assertEquals(-15f + 35f * 0.632f, twenty, 0.5f);
        float minute = twenty;
        for (int i = 0; i < 200; i++) minute = AirTemperature.lag(minute, 20f, 1f);
        assertEquals(20f, minute, 0.001f, "settles exactly, never overshoots");
        assertEquals(7f, AirTemperature.lag(Float.NaN, 7f, 1f), "a new thermometer reads the air at once");
        assertEquals(AirTemperature.lag(0f, 10f, 2f), AirTemperature.lag(AirTemperature.lag(0f, 10f, 1f), 10f, 1f), 0.001f);
    }

    @Test
    void eachFireWarmsByItsOwnHeatAndReach() {
        float camp = HeatSources.contribution(HeatSources.CAMPFIRE, 1.0);
        float torch = HeatSources.contribution(HeatSources.TORCH, 1.0);
        float furnace = HeatSources.contribution(HeatSources.FURNACE, 1.0);
        assertEquals(1f, HeatSources.warmth(camp), 0.001f, "a campfire at arm's length warms you through");
        assertTrue(HeatSources.warmth(torch) < 0.1f, "a torch barely takes the edge off: " + torch);
        assertTrue(furnace > torch && furnace < camp);
        assertTrue(HeatSources.contribution(HeatSources.SOUL_CAMPFIRE, 1.0) < camp, "the soul flame burns cooler");
        assertTrue(HeatSources.contribution(HeatSources.LAVA, 1.0) > camp, "lava scorches");
        // fades with distance, gone at the reach
        float near = HeatSources.contribution(HeatSources.CAMPFIRE, 2.0);
        float far = HeatSources.contribution(HeatSources.CAMPFIRE, 4.0);
        assertTrue(camp > near && near > far && far > 0f);
        assertEquals(0f, HeatSources.contribution(HeatSources.CAMPFIRE, 6.0));
        assertEquals(0f, HeatSources.contribution(HeatSources.TORCH, 2.5));
    }

    @Test
    void severalFiresAddUpButNeverPastTheCap() {
        HeatSources.Sum two = new HeatSources.Sum();
        two.add(3f);
        two.add(3f);
        assertEquals(4f, two.lift(), 0.001f, "the strongest in full, a third of the other");
        HeatSources.Sum lavaLake = new HeatSources.Sum();
        for (int i = 0; i < 40; i++) lavaLake.add(30f);
        assertEquals(HeatSources.MAX_LIFT_C, lavaLake.lift(), 0.001f);
    }

    @Test
    void aWeakFireOnlySlowsTheBlizzardAStrongOneStopsIt() {
        ThermalState none = new ThermalState(), half = new ThermalState(), full = new ThermalState();
        full.frost = 50f;
        for (int i = 0; i < 20; i++) {
            ThermalRules.stepPlayer(none, new ThermalRules.Exposure(true, false, false, false, false, false, Float.NaN, 0f), 0f, 0.5f);
            ThermalRules.stepPlayer(half, new ThermalRules.Exposure(true, false, false, true, false, false, Float.NaN, 0.5f), 0f, 0.5f);
            ThermalRules.stepPlayer(full, new ThermalRules.Exposure(true, false, false, true, false, false, Float.NaN, 1f), 0f, 0.5f);
        }
        assertTrue(none.frost > 40f, "bare in a blizzard: " + none.frost);
        assertTrue(half.frost < none.frost / 2f, "by a small fire: " + half.frost);
        assertEquals(0f, full.frost, 0.001f, "at the campfire it melts away");
        assertTrue(full.hearthGlow > half.hearthGlow);
    }

    @Test
    void aFireMeltsFartherOnAMildDayThanInABlizzard() {
        float mild = HeatMelt.meltRadius(HeatSources.CAMPFIRE, -3f);
        float bitter = HeatMelt.meltRadius(HeatSources.CAMPFIRE, -20f);
        assertTrue(mild > 3.5f && mild < HeatSources.CAMPFIRE.reach(), "mild: " + mild);
        assertTrue(bitter > 0f && bitter < 1.5f, "blizzard: " + bitter);
        assertTrue(HeatMelt.meltRadius(HeatSources.FURNACE, -3f) < mild, "a furnace melts less than a campfire");
        assertEquals(0f, HeatMelt.meltRadius(HeatSources.CANDLE, -10f), "a candle can't melt frozen ground");
        assertTrue(HeatMelt.meltChance(20f, 4f, 30f) > HeatMelt.meltChance(5f, 4f, 30f));
        assertEquals(0f, HeatMelt.meltChance(3f, 4f, 30f));
    }

    @Test
    void aMobByAFarFireFreezesSlowerAndAtTheFireThaws() {
        ThermalState cold = new ThermalState(), small = new ThermalState(), fire = new ThermalState();
        fire.frost = 60f;
        for (int i = 0; i < 20; i++) {
            ThermalRules.stepMob(cold, new ThermalRules.Exposure(true, false, false, false, false, false, Float.NaN, 0f), 0.5f);
            ThermalRules.stepMob(small, new ThermalRules.Exposure(true, false, false, false, false, false, Float.NaN, 0.1f), 0.5f);
            ThermalRules.stepMob(fire, new ThermalRules.Exposure(true, false, false, true, false, false, Float.NaN, 1f), 0.5f);
        }
        assertTrue(small.frost < cold.frost && small.frost > 0f, cold.frost + " vs " + small.frost);
        assertEquals(0f, fire.frost, 0.001f);
    }

    private static float frostAfter(ThermalRules.Exposure exp, float insulation, float seconds, boolean hard) {
        ThermalState st = new ThermalState();
        for (float t = 0; t < seconds; t += 0.5f) ThermalRules.stepPlayer(st, exp, insulation, 0.5f, false, hard);
        return st.frost;
    }

    @Test
    void hardModeColdBitesFasterAndHarder() {
        ThermalRules.Exposure frost = new ThermalRules.Exposure(false, false, false, false, false, false, -15f);
        float normal = frostAfter(frost, 0f, 60f, false);
        float hard = frostAfter(frost, 0f, 60f, true);
        assertTrue(hard > normal * 1.4f, "hard mode should freeze a bare body much faster: " + hard + " vs " + normal);
    }

    @Test
    void hardModeNeedsAFullSetAgainstABlizzard() {
        ThermalRules.Exposure blizzard = new ThermalRules.Exposure(true, false, false, false, false, false, -21f);
        assertEquals(0f, frostAfter(blizzard, 0.9f, 120f, false), 1e-3f, "normal: ushanka, shuba and valenki are enough");
        assertTrue(frostAfter(blizzard, 0.9f, 120f, true) > 25f, "hard: three pieces are not enough in a blizzard");
        assertEquals(0f, frostAfter(blizzard, 1.0f, 300f, true), 1e-3f, "hard: a full set still keeps the blizzard out");
    }

    @Test
    void hardModeIsStillSurvivable() {
        // Well dressed in a hard heavy snowfall (about -14 °C): no frost builds up
        ThermalRules.Exposure snow = new ThermalRules.Exposure(false, false, false, false, false, false, -14f);
        assertTrue(frostAfter(snow, 0.9f, 600f, true) < 1f, "dressed warmly you can work outside in hard snow");
        // A warm house thaws you even in hard mode
        ThermalState st = new ThermalState();
        st.frost = 90f;
        ThermalRules.Exposure house = new ThermalRules.Exposure(false, false, false, true, false, false, 20f, 1f);
        for (int i = 0; i < 20; i++) ThermalRules.stepPlayer(st, house, 0f, 0.5f, false, true);
        assertTrue(st.frost < 10f, "a warm house thaws a frozen body within seconds, got " + st.frost);
    }
}

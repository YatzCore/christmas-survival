package com.christmassurvival.fishing;

import com.christmassurvival.season.WinterWeatherPhase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IceFishingRulesTest {
    @Test
    void searchTakesTimeEvenWithPerfectTackleAndConstantJigging() {
        assertEquals(280, IceFishingRules.computeBiteTicks(0, FishingBait.NONE, 0, false, 0));
        assertEquals(560, IceFishingRules.computeBiteTicks(0, FishingBait.NONE, 0, false, 1));
        int fastest = IceFishingRules.computeBiteTicks(3, FishingBait.LIVE_FISH, 0, true, 0);
        assertTrue(fastest >= 180);
        assertTrue(IceFishingRules.computeBiteTicks(3, FishingBait.LIVE_FISH, 2, true, 0) > fastest);
        int remaining = fastest, budget = fastest / 6, elapsed = 0;
        while (remaining > 0) {
            remaining--;
            if (++elapsed % IceFishingRules.JIG_COOLDOWN_TICKS == 0) {
                int saved = IceFishingRules.jigSavings(remaining, budget);
                remaining -= saved;
                budget -= saved;
            }
        }
        assertEquals(fastest - fastest / 6, elapsed);
        assertEquals(0, IceFishingRules.jigSavings(8, 18));
        assertEquals(1, IceFishingRules.jigSavings(IceFishingRules.APPROACH_TICKS + 1, 18));
        assertEquals(0, IceFishingRules.jigSavings(200, 0));
    }


    @Test
    void shallowWaterNeverSpawnsDeepSpecies() {
        for (int i = 0; i < 100; i++) {
            double r = i / 100.0;
            WinterFishSpecies sp = IceFishingRules.rollSpecies(1, true, WinterWeatherPhase.BLIZZARD,
                    FishingBait.LIVE_FISH, true, 3, r);
            assertTrue(sp == WinterFishSpecies.PERCH || sp == WinterFishSpecies.FROST_SMELT,
                    "Depth 1 must only spawn Perch or Frost Smelt, got " + sp);
        }
    }

    @Test
    void deepLakeBlizzardNightSpawnsBurbotAndSturgeon() {
        int burbot = 0;
        int sturgeon = 0;
        for (int i = 0; i < 1000; i++) {
            WinterFishSpecies sp = IceFishingRules.rollSpecies(6, true, WinterWeatherPhase.BLIZZARD,
                    FishingBait.LIVE_FISH, false, 3, i / 1000.0);
            if (sp == WinterFishSpecies.BURBOT) burbot++;
            if (sp == WinterFishSpecies.STURGEON) sturgeon++;
        }
        assertTrue(burbot > 200, "Night blizzard deep water should strongly favor Burbot, got " + burbot);
        assertTrue(sturgeon > 50, "Deep water with Luck III should yield Royal Sturgeon, got " + sturgeon);
    }

    @Test
    void tipUpWithLiveFishStronglyFavorsPike() {
        int pike = 0;
        for (int i = 0; i < 1000; i++) {
            WinterFishSpecies sp = IceFishingRules.rollSpecies(3, false, WinterWeatherPhase.CLEAR,
                    FishingBait.LIVE_FISH, true, 0, i / 1000.0);
            if (sp == WinterFishSpecies.PIKE) pike++;
        }
        assertTrue(pike > 500, "Daytime Tip-Up with live fish should strongly favor Pike, got " + pike);
    }

    @Test
    void weightRollRespectsBoundsAndLuckBias() {
        for (WinterFishSpecies sp : WinterFishSpecies.values()) {
            float low = IceFishingRules.rollWeightKg(sp, 0, 0.0);
            float high = IceFishingRules.rollWeightKg(sp, 0, 1.0);
            float mid0 = IceFishingRules.rollWeightKg(sp, 0, 0.5);
            float mid3 = IceFishingRules.rollWeightKg(sp, 3, 0.5);
            assertEquals(sp.minWeightKg(), low, 0.01f);
            assertEquals(sp.maxWeightKg(), high, 0.01f);
            assertTrue(mid3 > mid0, "Luck III should increase median fish weight for " + sp);
        }
    }

    @Test
    void tugOfWarSweetSpotReelingCatchesFishInReasonableTime() {
        IceFishingRules.TugState state = new IceFishingRules.TugState();
        IceFishingRules.TugOutcome outcome = IceFishingRules.TugOutcome.ONGOING;
        int ticks = 0;
        while (outcome == IceFishingRules.TugOutcome.ONGOING && ticks < 200) {
            boolean reel = state.tension < 0.62f;
            outcome = IceFishingRules.stepTug(state, reel, true, WinterFishSpecies.STURGEON.tugDifficulty(), 0.5);
            ticks++;
        }
        assertEquals(IceFishingRules.TugOutcome.CAUGHT, outcome);
        assertTrue(ticks >= 40 && ticks <= 130, "Expected ~2-6.5s fight, took " + ticks + " ticks");
    }

    @Test
    void tugOfWarOverTensionSnapsAndSlackEscapes() {
        IceFishingRules.TugState snapState = new IceFishingRules.TugState();
        IceFishingRules.TugOutcome snapOutcome = IceFishingRules.TugOutcome.ONGOING;
        for (int t = 0; t < 120 && snapOutcome == IceFishingRules.TugOutcome.ONGOING; t++) {
            snapOutcome = IceFishingRules.stepTug(snapState, true, false, 1.2f, 0.5);
        }
        assertEquals(IceFishingRules.TugOutcome.SNAPPED, snapOutcome);

        IceFishingRules.TugState slackState = new IceFishingRules.TugState();
        IceFishingRules.TugOutcome slackOutcome = IceFishingRules.TugOutcome.ONGOING;
        for (int t = 0; t < 160 && slackOutcome == IceFishingRules.TugOutcome.ONGOING; t++) {
            slackOutcome = IceFishingRules.stepTug(slackState, false, false, 1.0f, 0.5);
        }
        assertEquals(IceFishingRules.TugOutcome.ESCAPED, slackOutcome);
    }

    @Test
    void slushNeverFreezesInsideTentOrNearHeat() {
        assertEquals(0f, IceFishingRules.slushFreezeChance(WinterWeatherPhase.BLIZZARD, true, false, false));
        assertEquals(0f, IceFishingRules.slushFreezeChance(WinterWeatherPhase.BLIZZARD, false, true, false));
        assertTrue(IceFishingRules.slushFreezeChance(WinterWeatherPhase.BLIZZARD, false, false, false)
                > IceFishingRules.slushFreezeChance(WinterWeatherPhase.CLEAR, false, false, false));
    }

    @Test
    void releasingDuringSturgeonSurgeAlwaysDropsTension() {
        IceFishingRules.TugState state = new IceFishingRules.TugState();
        state.surging = true;
        state.surgeTimer = 20;
        state.tension = 0.90f;
        IceFishingRules.TugOutcome outcome = IceFishingRules.TugOutcome.ONGOING;
        for (int t = 0; t < 10 && outcome == IceFishingRules.TugOutcome.ONGOING; t++) {
            outcome = IceFishingRules.stepTug(state, false, false, WinterFishSpecies.STURGEON.tugDifficulty(), 0.5);
        }
        assertEquals(IceFishingRules.TugOutcome.ONGOING, outcome);
        assertTrue(state.tension < 0.70f,
                "Releasing during a Sturgeon surge must drop tension reliably, got " + state.tension);
    }

    @Test
    void unbaitedTipUpIsSlowerThanBaitedTipUpAndActiveRod() {
        int unbaitedTipUp = IceFishingRules.computeTipUpStrikeTicks(FishingBait.NONE, 4, 0.5);
        int baitedTipUp = IceFishingRules.computeTipUpStrikeTicks(FishingBait.LIVE_FISH, 4, 0.5);
        int activeRod = IceFishingRules.computeBiteTicks(0, FishingBait.NONE, 0, false, 0.5);
        assertTrue(unbaitedTipUp > baitedTipUp * 1.8,
                "Unbaited Tip-Up (" + unbaitedTipUp + ") should be much slower than baited Tip-Up (" + baitedTipUp + ")");
        assertTrue(activeRod < baitedTipUp,
                "Active rod (" + activeRod + ") should bite faster than passive Tip-Up (" + baitedTipUp + ")");
    }

    @Test
    void unbaitedTipUpDoesNotFarmPredatorsLikeBaitedTipUp() {
        int unbaitedPike = 0;
        int baitedPike = 0;
        for (int i = 0; i < 1000; i++) {
            double r = i / 1000.0;
            if (IceFishingRules.rollSpecies(3, false, WinterWeatherPhase.CLEAR, FishingBait.NONE, true, 0, r) == WinterFishSpecies.PIKE) {
                unbaitedPike++;
            }
            if (IceFishingRules.rollSpecies(3, false, WinterWeatherPhase.CLEAR, FishingBait.LIVE_FISH, true, 0, r) == WinterFishSpecies.PIKE) {
                baitedPike++;
            }
        }
        assertTrue(baitedPike > unbaitedPike * 2,
                "Baited Tip-Up (" + baitedPike + ") should catch >2x as many Pike as unbaited (" + unbaitedPike + ")");
    }

    private static int[] rodCounts(int depth, boolean night, WinterWeatherPhase phase, FishingLure lure) {
        int[] n = new int[WinterFishSpecies.values().length];
        for (int i = 0; i < 2000; i++) {
            n[IceFishingRules.rollRodSpecies(depth, night, phase, lure, 0, i / 2000.0).ordinal()]++;
        }
        return n;
    }

    @Test
    void eachLureDrawsItsOwnFish() {
        int[] bare = rodCounts(5, true, WinterWeatherPhase.LIGHT_SNOW, FishingLure.NONE);
        int[] jig = rodCounts(5, true, WinterWeatherPhase.LIGHT_SNOW, FishingLure.MORMYSHKA);
        int[] spoon = rodCounts(5, true, WinterWeatherPhase.LIGHT_SNOW, FishingLure.BLESNA);
        int[] knock = rodCounts(5, true, WinterWeatherPhase.LIGHT_SNOW, FishingLure.STUKALKA);
        int perch = WinterFishSpecies.PERCH.ordinal(), smelt = WinterFishSpecies.FROST_SMELT.ordinal();
        int pike = WinterFishSpecies.PIKE.ordinal(), burbot = WinterFishSpecies.BURBOT.ordinal();
        int sturgeon = WinterFishSpecies.STURGEON.ordinal();
        assertTrue(jig[perch] + jig[smelt] > (bare[perch] + bare[smelt]) * 1.15, "mormyshka should bring perch and smelt");
        assertTrue(spoon[pike] > bare[pike] * 2, "blesna should bring pike: " + spoon[pike] + " vs " + bare[pike]);
        assertTrue(knock[burbot] > bare[burbot] * 1.5, "stukalka should bring burbot");
        assertTrue(knock[sturgeon] > bare[sturgeon], "stukalka should bring sturgeon");
        assertTrue(spoon[smelt] < bare[smelt] / 2, "smelt ignore a spoon");
    }

    @Test
    void bareRodFishesAtThePlainOdds() {
        for (int i = 0; i < 200; i++) {
            double r = i / 200.0;
            assertEquals(IceFishingRules.rollSpecies(4, false, WinterWeatherPhase.CLEAR, FishingBait.NONE, false, 1, r),
                    IceFishingRules.rollRodSpecies(4, false, WinterWeatherPhase.CLEAR, FishingLure.NONE, 1, r));
        }
    }

    @Test
    void lureNeverMakesShallowWaterDeep() {
        for (FishingLure lure : FishingLure.values()) {
            for (int i = 0; i < 200; i++) {
                WinterFishSpecies sp = IceFishingRules.rollRodSpecies(1, true, WinterWeatherPhase.BLIZZARD, lure, 3, i / 200.0);
                assertTrue(sp.minDepth() <= 1, lure + " brought " + sp + " to 1 m of water");
            }
        }
    }

    @Test
    void baitSetsTheWaitAndEveryBaitBeatsNone() {
        int none = IceFishingRules.computeBiteTicks(0, FishingBait.NONE, 0, false, 0.5);
        for (FishingBait b : FishingBait.values()) {
            if (b == FishingBait.NONE) continue;
            assertTrue(IceFishingRules.computeBiteTicks(0, b, 0, false, 0.5) < none, b + " should bite sooner than no bait");
        }
        assertTrue(IceFishingRules.computeBiteTicks(0, FishingBait.LIVE_FISH, 0, false, 0.5)
                < IceFishingRules.computeBiteTicks(0, FishingBait.BERRY, 0, false, 0.5), "live fish is the quickest bait");
    }

    @Test
    void lureFittedHalvesJunkOnTheRod() {
        int bareJunk = 0, lureJunk = 0;
        for (int i = 0; i < 1000; i++) {
            if (IceFishingRules.rollRodCategory(0, 2, false, i / 1000.0) == IceFishingRules.CatchCategory.JUNK) bareJunk++;
            if (IceFishingRules.rollRodCategory(0, 2, true, i / 1000.0) == IceFishingRules.CatchCategory.JUNK) lureJunk++;
        }
        assertTrue(lureJunk < bareJunk, "a lure should draw less junk: " + lureJunk + " vs " + bareJunk);
    }
}

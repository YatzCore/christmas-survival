package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import static com.christmassurvival.season.WinterWeatherPhase.*;
import static org.junit.jupiter.api.Assertions.*;

class SnowRulesTest {
    @Test
    void growOnlyWhileSnowing() {
        for (WinterWeatherPhase p : new WinterWeatherPhase[]{LIGHT_SNOW, HEAVY_SNOW, BLIZZARD, BLIZZARD_EASING}) {
            assertEquals(SnowMode.GROW, SnowMode.resolve(true, p, 1.0f, 1.001f, false, false), p.name());
        }
        assertEquals(SnowMode.IDLE, SnowMode.resolve(true, AFTER_BLIZZARD_CALM, 3.0f, 3.0f, false, false));
        assertEquals(SnowMode.IDLE, SnowMode.resolve(true, CLEAR, 1.5f, 1.5f, false, false));
    }

    @Test
    void clearWithFallingDepthSettles() {
        assertEquals(SnowMode.SETTLE, SnowMode.resolve(true, CLEAR, 1.50f, 1.49f, false, false));
    }

    @Test
    void seasonOffThaws() {
        for (WinterWeatherPhase p : WinterWeatherPhase.values()) {
            assertEquals(SnowMode.THAW, SnowMode.resolve(false, p, 1.0f, 0.99f, false, false), p.name());
            assertEquals(SnowMode.THAW, SnowMode.resolve(false, p, 1.0f, 0.99f, true, false), p.name());
        }
    }

    @Test
    void settleLatchForcesSettleWhileSnowing() {
        assertEquals(SnowMode.SETTLE, SnowMode.resolve(true, BLIZZARD, 3.0f, 1.0f, true, false));
    }

    @Test
    void layerStep() {
        assertEquals(1, SnowRules.nextLayersToward(0, 1));
        assertEquals(3, SnowRules.nextLayersToward(2, 3));
        assertEquals(3, SnowRules.nextLayersToward(2, 4));
        assertEquals(4, SnowRules.nextLayersToward(1, 4));
        assertEquals(5, SnowRules.nextLayersToward(5, 5));
        assertEquals(6, SnowRules.nextLayersToward(6, 3));
    }

    @Test
    void settleStepMirrorsGrowStep() {
        assertEquals(4, SnowRules.nextLayersDown(5, 4));
        assertEquals(4, SnowRules.nextLayersDown(5, 3));
        assertEquals(2, SnowRules.nextLayersDown(5, 2));
        assertEquals(1, SnowRules.nextLayersDown(8, 1));
        assertEquals(3, SnowRules.nextLayersDown(3, 3));
        assertEquals(2, SnowRules.nextLayersDown(2, 6));
    }

    @Test
    void naturalSettleStepsOneLayerLatchJumps() {
        assertEquals(7, SnowRules.settleStep(8, 3, false));
        assertEquals(3, SnowRules.settleStep(8, 3, true));
        assertEquals(3, SnowRules.settleStep(3, 3, false));
        assertEquals(2, SnowRules.settleStep(2, 5, true));
    }

    @Test
    void settleKeepsBankedDrifts() {
        // Upper drift block on an 8-layer base keeps (target - 8) layers instead of vanishing
        assertEquals(4, SnowRules.settleDesired(12, true));
        assertEquals(0, SnowRules.settleDesired(7, true));
        // Base block keeps at least one layer and at most 8
        assertEquals(8, SnowRules.settleDesired(12, false));
        assertEquals(1, SnowRules.settleDesired(0, false));
        assertEquals(5, SnowRules.settleDesired(5, false));
    }

    @Test
    void latchVisitsEveryChunk() {
        assertTrue(SnowRules.skipVisit(SnowMode.SETTLE, 108, 111, false));
        assertFalse(SnowRules.skipVisit(SnowMode.SETTLE, 108, 111, true));
    }

    @Test
    void epochAfterCycleByMode() {
        // GROW stamps the epoch the cycle started at
        assertEquals(120, SnowRules.epochAfterCycle(SnowMode.GROW, false, 115, 120, 123));
        // THAW steps down by 6 toward zero
        assertEquals(124, SnowRules.epochAfterCycle(SnowMode.THAW, false, 130, 130, 0));
        assertEquals(0, SnowRules.epochAfterCycle(SnowMode.THAW, false, 4, 4, 0));
        // Natural settle steps down by 4, never below the target, and leaves lagging chunks alone
        assertEquals(126, SnowRules.epochAfterCycle(SnowMode.SETTLE, false, 130, 130, 111));
        assertEquals(111, SnowRules.epochAfterCycle(SnowMode.SETTLE, false, 113, 113, 111));
        assertEquals(105, SnowRules.epochAfterCycle(SnowMode.SETTLE, false, 105, 105, 111));
        // A latched settle jumps straight to the target, and leaves lagging chunks alone
        assertEquals(111, SnowRules.epochAfterCycle(SnowMode.SETTLE, true, 140, 140, 111));
        assertEquals(105, SnowRules.epochAfterCycle(SnowMode.SETTLE, true, 105, 105, 111));
    }

    @Test
    void growLatchForcesGrowUnderClearSkies() {
        assertEquals(SnowMode.GROW, SnowMode.resolve(true, CLEAR, 1.0f, 1.0f, false, true));
        assertEquals(SnowMode.GROW, SnowMode.resolve(true, AFTER_BLIZZARD_CALM, 3.0f, 3.0f, false, true));
        assertEquals(SnowMode.THAW, SnowMode.resolve(false, CLEAR, 1.0f, 1.0f, false, true));
    }

    @Test
    void iceEpochStampsOnlyWhenNoCellCanAdvance() {
        // Season on: a cycle in which some cell could still advance leaves the chunk behind (wake sentinel)
        assertEquals(SnowRules.ICE_EPOCH_WAKE, SnowRules.iceEpochAfterCycle(true, 40, 55, true, false));
        assertEquals(SnowRules.ICE_EPOCH_WAKE, SnowRules.iceEpochAfterCycle(true, 55, 55, true, false));
        assertEquals(55, SnowRules.iceEpochAfterCycle(true, 40, 55, false, false));
        assertEquals(0, SnowRules.iceEpochAfterCycle(true, 40, 0, false, false));
    }

    @Test
    void wakeSentinelNeverEqualsAnIceTarget() {
        float[] max = new float[ColdClimate.BANDS];
        java.util.Arrays.fill(max, ColdClimate.COLD_MAX);
        assertTrue(ColdClimate.iceEpoch(max) < SnowRules.ICE_EPOCH_WAKE);
        assertTrue(SnowRules.ICE_EPOCH_WAKE <= 255);
        assertTrue(ColdClimate.needsIceWork(true, SnowRules.ICE_EPOCH_WAKE, ColdClimate.iceEpoch(max)));
    }

    @Test
    void lightCutoffIsSharedByLiveAndCatchUp() {
        assertEquals(14, SnowRules.lightCutoff(BLIZZARD, 0.5f));
        assertEquals(14, SnowRules.lightCutoff(CLEAR, 2.35f));
        assertEquals(10, SnowRules.lightCutoff(HEAVY_SNOW, 2.3f));
        assertEquals(10, SnowRules.lightCutoff(CLEAR, 0f));
    }

    @Test
    void iceCatchUpOnSendOnlyForLargeGaps() {
        assertFalse(SnowRules.iceCatchUpOnSend(0, 0));
        assertFalse(SnowRules.iceCatchUpOnSend(57, 57));
        assertTrue(SnowRules.iceCatchUpOnSend(0, 3));
        assertTrue(SnowRules.iceCatchUpOnSend(SnowRules.ICE_EPOCH_WAKE, 57));
        assertFalse(SnowRules.iceCatchUpOnSend(55, 57));
        assertFalse(SnowRules.iceCatchUpOnSend(60, 57));
        assertTrue(SnowRules.iceCatchUpOnSend(53, 57));
        assertTrue(SnowRules.iceCatchUpOnSend(61, 57));
    }

    @Test
    void retreatEventuallyOnlyWhereSeasonOffBandsWarm() {
        assertTrue(SnowRules.canEventuallyRetreat(true, -12f));
        assertTrue(SnowRules.canEventuallyRetreat(false, 0f));
        assertTrue(SnowRules.canEventuallyRetreat(false, -6f));
        assertFalse(SnowRules.canEventuallyRetreat(false, -7f));  // interpolates the -8 band, mean 0 C: never decays
        assertFalse(SnowRules.canEventuallyRetreat(false, -9f));
        assertFalse(SnowRules.canEventuallyRetreat(false, -15f));
        assertTrue(SnowRules.canEventuallyRetreat(false, 12f));
    }

    @Test
    void edgeCellsWakeTheChunksOnTheirSides() {
        assertEquals(0, SnowRules.edgeWakeOffsets(5, 7).length);
        assertArrayEquals(new int[][]{{-1, 0}}, SnowRules.edgeWakeOffsets(0, 7));
        assertArrayEquals(new int[][]{{1, 0}}, SnowRules.edgeWakeOffsets(15, 3));
        assertArrayEquals(new int[][]{{0, -1}}, SnowRules.edgeWakeOffsets(4, 0));
        assertArrayEquals(new int[][]{{0, 1}}, SnowRules.edgeWakeOffsets(4, 15));
        assertArrayEquals(new int[][]{{-1, 0}, {0, 1}}, SnowRules.edgeWakeOffsets(0, 15));
    }

    @Test
    void iceEpochSeasonOffClearsOnceNoRetreatableIceIsLeft() {
        assertEquals(0, SnowRules.iceEpochAfterCycle(false, 90, 90, false, false));
        assertEquals(90, SnowRules.iceEpochAfterCycle(false, 90, 90, false, true));
        assertEquals(90, SnowRules.iceEpochAfterCycle(false, 90, 90, true, true));
        // A chunk visited for snow only, holding engine ice, starts getting ice visits
        assertEquals(1, SnowRules.iceEpochAfterCycle(false, 0, 120, false, true));
    }

    @Test
    void rateScalesAndClamps() {
        assertEquals(0, SnowRules.columnsPerTick(0));
        assertEquals(16, SnowRules.columnsPerTick(1));
        assertEquals(210, SnowRules.columnsPerTick(450));
        assertEquals(250, SnowRules.columnsPerTick(5000));
    }

    @Test
    void thawSkipsChunksAlreadyAtTarget() {
        assertTrue(SnowRules.skipVisit(SnowMode.THAW, 0, 0, false));
        assertFalse(SnowRules.skipVisit(SnowMode.THAW, 130, 0, false));
        assertTrue(SnowRules.skipVisit(SnowMode.SETTLE, 111, 111, false));
        assertFalse(SnowRules.skipVisit(SnowMode.GROW, 140, 120, false));
    }

    @Test
    void snowEpochRevisionIsBumpedAndFitsAByte() {
        assertEquals(0, SnowRules.targetSnowEpoch(0f));
        assertEquals(0, SnowRules.targetSnowEpoch(0.04f));
        assertEquals(SnowRules.SNOW_EPOCH_BASE + 1, SnowRules.targetSnowEpoch(0.1f));
        assertEquals(SnowRules.SNOW_EPOCH_BASE + 45, SnowRules.targetSnowEpoch(9f));
        assertTrue(SnowRules.SNOW_EPOCH_BASE > 145, "new base must clear the old revision (100 + 45)");
        assertTrue(SnowRules.SNOW_EPOCH_BASE + 45 < SnowRules.ICE_EPOCH_WAKE + 1);
        assertTrue(SnowRules.SNOW_EPOCH_BASE + 45 <= 255);
    }

    @Test
    void oldRevisionEpochsAreRecognised() {
        assertFalse(SnowRules.isOldSnowRevision(0));
        assertTrue(SnowRules.isOldSnowRevision(1));     // legacy (no offset)
        assertTrue(SnowRules.isOldSnowRevision(45));
        assertTrue(SnowRules.isOldSnowRevision(101));   // previous revision (offset 100)
        assertTrue(SnowRules.isOldSnowRevision(145));
        assertFalse(SnowRules.isOldSnowRevision(SnowRules.SNOW_EPOCH_BASE + 1));
        assertFalse(SnowRules.isOldSnowRevision(SnowRules.SNOW_EPOCH_BASE + 45));
    }

    @Test
    void columnBehindANeighbourAtItsTargetIsRaised() {
        assertTrue(SnowRules.raiseTowardNeighbour(3, 5, 5));
        assertTrue(SnowRules.raiseTowardNeighbour(4, 5, 7));
        assertFalse(SnowRules.raiseTowardNeighbour(5, 5, 7), "already at target");
        assertFalse(SnowRules.raiseTowardNeighbour(6, 5, 9), "above target: never removes");
        assertFalse(SnowRules.raiseTowardNeighbour(3, 5, 4), "neighbour below this column's target");
        assertFalse(SnowRules.raiseTowardNeighbour(0, 0, 4), "no target");
    }

    @Test
    void dryChunksSkipEverythingInSeasonButStillRetreatAfter() {
        assertTrue(SnowRules.skipDryChunk(true, true, true), "season on: dry water never freezes");
        assertTrue(SnowRules.skipDryChunk(true, true, false));
        assertTrue(SnowRules.skipDryChunk(true, false, false), "season off, no ice work: nothing to thaw");
        assertFalse(SnowRules.skipDryChunk(true, false, true), "season off: existing engine ice may still retreat");
        assertFalse(SnowRules.skipDryChunk(false, true, true));
    }
}

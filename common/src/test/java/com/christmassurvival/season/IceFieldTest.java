package com.christmassurvival.season;

import static com.christmassurvival.season.IceField.Stage.LAKE;
import static com.christmassurvival.season.IceField.Stage.THIN;
import static com.christmassurvival.season.IceField.Stage.WATER;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.christmassurvival.season.IceField.Stage;
import org.junit.jupiter.api.Test;

class IceFieldTest {
    @Test
    void shallowFreezesBeforeDeep() {
        assertEquals(THIN, IceField.targetStage(30f, 1, false, 0));
        assertEquals(WATER, IceField.targetStage(30f, 3, false, 0));
    }

    @Test
    void flowingFreezesLast() {
        assertEquals(WATER, IceField.targetStage(100f, 1, true, 0));
    }

    @Test
    void thickensWithSqrtAndSnowSlowsIt() {
        assertEquals(LAKE, IceField.targetStage(61f, 1, false, 0));
        assertEquals(THIN, IceField.targetStage(61f, 1, false, 8));
    }

    @Test
    void frontNeedsShoreOrIce() {
        assertEquals(WATER, IceField.nextStage(WATER, THIN, false, true, false));
        assertEquals(THIN, IceField.nextStage(WATER, THIN, true, true, false));
        assertEquals(THIN, IceField.nextStage(WATER, LAKE, true, true, false));
        assertEquals(LAKE, IceField.nextStage(THIN, LAKE, false, true, false));
    }

    @Test
    void noMidSeasonRetreat() {
        assertEquals(LAKE, IceField.nextStage(LAKE, WATER, true, true, true));
    }

    @Test
    void retreatOnlyEngineIce() {
        assertEquals(THIN, IceField.nextStage(LAKE, WATER, true, false, true));
        assertEquals(THIN, IceField.nextStage(THIN, WATER, false, false, true));
        assertEquals(WATER, IceField.nextStage(THIN, WATER, true, false, true));
        assertEquals(THIN, IceField.nextStage(THIN, WATER, true, false, false));
    }

    @Test
    void retreatHysteresis() {
        // thr(1) = 12, gate = 9.6
        assertEquals(true, IceField.retreatTarget(9f, 1, false));
        assertEquals(false, IceField.retreatTarget(10f, 1, false));
    }

    @Test
    void catchUpEqualsRepeatedLiveVisits() {
        int w = 6;
        int[] depth = {1, 1, 2, 3, 5, 8};
        float[] cold = {60f, 60f, 60f, 60f, 60f, 60f};
        boolean[] flowing = new boolean[w];
        boolean[] shore = {true, false, false, false, false, false};

        Stage[] settled = {WATER, WATER, WATER, WATER, WATER, WATER};
        int passes = IceField.settleGrid(settled, cold, depth, flowing, shore, w, 1);

        Stage[] live = {WATER, WATER, WATER, WATER, WATER, WATER};
        for (int sweep = 0; sweep < 20; sweep++) {
            boolean changed = false;
            for (int i = 0; i < w; i++) {
                boolean touches = shore[i]
                        || (i > 0 && live[i - 1] != WATER)
                        || (i < w - 1 && live[i + 1] != WATER);
                Stage n = IceField.nextStage(live[i],
                        IceField.targetStage(cold[i], depth[i], flowing[i], 0), touches, true, false);
                if (n != live[i]) {
                    live[i] = n;
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
        }
        Stage[] expected = {THIN, THIN, THIN, THIN, WATER, WATER};
        assertArrayEquals(expected, settled);
        assertArrayEquals(expected, live);
        assertEquals(true, passes >= 1 && passes <= 16);
    }

    @Test
    void canAdvanceNeedsHigherTargetAndAFrontForOpenWater() {
        assertTrue(IceField.canAdvance(IceField.Stage.WATER, IceField.Stage.THIN, true));
        assertFalse(IceField.canAdvance(IceField.Stage.WATER, IceField.Stage.LAKE, false));
        assertTrue(IceField.canAdvance(IceField.Stage.THIN, IceField.Stage.LAKE, false));
        assertFalse(IceField.canAdvance(IceField.Stage.THIN, IceField.Stage.THIN, true));
        assertFalse(IceField.canAdvance(IceField.Stage.LAKE, IceField.Stage.WATER, true));
    }

    @Test
    void settleGridHonoursSnowOnTop() {
        // depth 1, still: threshold 12; cold 62 -> (62-12) = 50 >= 49 thickens bare, but not under 8 layers
        float[] cold = {62f, 62f};
        int[] depth = {1, 1};
        boolean[] flowing = {false, false};
        boolean[] shore = {true, true};
        IceField.Stage[] grid = {IceField.Stage.WATER, IceField.Stage.WATER};
        IceField.settleGrid(grid, cold, depth, flowing, shore, new int[]{0, 8}, 2, 1);
        assertEquals(IceField.Stage.LAKE, grid[0]);
        assertEquals(IceField.Stage.THIN, grid[1]);
        // The old overload means no snow
        IceField.Stage[] bare = {IceField.Stage.WATER, IceField.Stage.WATER};
        IceField.settleGrid(bare, cold, depth, flowing, shore, 2, 1);
        assertEquals(IceField.Stage.LAKE, bare[1]);
    }

    @Test
    void anyCanAdvanceIsFalseOnceSettledAndForUnreachablePockets() {
        float[] cold = {100f, 100f, 100f};
        int[] depth = {1, 1, 1};
        boolean[] flowing = new boolean[3];
        int[] snow = new int[3];
        IceField.Stage[] grid = {IceField.Stage.WATER, IceField.Stage.WATER, IceField.Stage.WATER};
        boolean[] shore = {true, false, false};
        assertTrue(IceField.anyCanAdvance(grid, cold, depth, flowing, shore, snow, 3, 1));
        IceField.settleGrid(grid, cold, depth, flowing, shore, snow, 3, 1);
        assertFalse(IceField.anyCanAdvance(grid, cold, depth, flowing, shore, snow, 3, 1));
        // cold enough but no shore or ice anywhere: nothing can advance now
        IceField.Stage[] pocket = {IceField.Stage.WATER, IceField.Stage.WATER, IceField.Stage.WATER};
        assertFalse(IceField.anyCanAdvance(pocket, cold, depth, flowing, new boolean[3], snow, 3, 1));
    }

    @Test
    void settleGridCapStopsAtThinIce() {
        float[] cold = {100f, 100f};
        int[] depth = {1, 1};
        boolean[] flowing = new boolean[2];
        boolean[] shore = {true, false};
        int[] snow = new int[2];
        Stage[] grid = {WATER, WATER};
        IceField.settleGrid(grid, cold, depth, flowing, shore, snow, THIN, 2, 1);
        assertEquals(THIN, grid[0]);
        assertEquals(THIN, grid[1]);
        Stage[] lake = {LAKE, WATER};
        IceField.settleGrid(lake, cold, depth, flowing, shore, snow, THIN, 2, 1);
        assertEquals(LAKE, lake[0]); // a cap never lowers existing ice
        IceField.settleGrid(grid, cold, depth, flowing, shore, snow, 2, 1);
        assertEquals(LAKE, grid[1]);
    }

    @Test
    void retreatTreatsCrackedThinIceAsThinButGrowthIgnoresIt() {
        assertEquals(THIN, IceField.thinIceStage(0, false));
        assertEquals(null, IceField.thinIceStage(1, false));
        assertEquals(null, IceField.thinIceStage(2, false));
        assertEquals(THIN, IceField.thinIceStage(0, true));
        assertEquals(THIN, IceField.thinIceStage(1, true));
        assertEquals(THIN, IceField.thinIceStage(2, true));
    }

    @Test
    void litWaterIsCappedAtThinIceWhereVanillaIceWouldMelt() {
        // vanilla IceBlock melts when block light > 11 - lightBlock; ice blocks 1 light
        assertEquals(LAKE, IceField.maxStageForLight(10, 1));
        assertEquals(THIN, IceField.maxStageForLight(11, 1));
        assertEquals(THIN, IceField.maxStageForLight(13, 1));
        assertEquals(LAKE, IceField.maxStageForLight(11, 0));
        assertEquals(THIN, IceField.maxStageForLight(12, 0));
        assertEquals(THIN, IceField.cap(LAKE, THIN));
        assertEquals(WATER, IceField.cap(WATER, THIN));
        assertEquals(LAKE, IceField.cap(LAKE, LAKE));
    }

    @Test
    void perCellCapStopsLitCellsAtThinAndTheyDoNotCountAsPending() {
        float[] cold = {100f, 100f};
        int[] depth = {1, 1};
        boolean[] flowing = new boolean[2];
        boolean[] shore = {true, false};
        int[] snow = new int[2];
        Stage[] caps = {LAKE, THIN};
        Stage[] grid = {WATER, WATER};
        IceField.settleGrid(grid, cold, depth, flowing, shore, snow, caps, 2, 1);
        assertEquals(LAKE, grid[0]);
        assertEquals(THIN, grid[1]);
        // the lit cell's capped target is reached: nothing is pending, so the chunk can be stamped done
        assertFalse(IceField.anyCanAdvance(grid, cold, depth, flowing, shore, snow, caps, 2, 1));
        assertTrue(IceField.anyCanAdvance(new Stage[]{LAKE, WATER}, cold, depth, flowing, shore, snow, caps, 2, 1));
    }
}

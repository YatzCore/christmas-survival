package com.christmassurvival.worldgen;

import com.christmassurvival.tree.TreeStage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FirFitTest {
    @Test
    void footprintFollowsTheBoughs() {
        assertEquals(1, FirFit.footprint(TreeStage.SMALL));
        assertEquals(1, FirFit.footprint(TreeStage.MEDIUM));
        assertEquals(2, FirFit.footprint(TreeStage.BIG));
        assertEquals(2, FirFit.footprint(TreeStage.HUGE));
    }

    @Test
    void coneNarrowsUpwards() {
        for (TreeStage s : TreeStage.values()) {
            int prev = Integer.MAX_VALUE;
            for (int dy = 0; dy <= s.getHeightBlocks(); dy++) {
                int r = FirFit.reachAt(s, dy);
                assertTrue(r <= prev, s + " widens at " + dy);
                prev = r;
            }
            assertEquals(FirFit.footprint(s), FirFit.reachAt(s, 0));
            assertEquals(0, FirFit.reachAt(s, s.getHeightBlocks()));
        }
    }
}

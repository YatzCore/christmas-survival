package com.christmassurvival.thermal;

import com.christmassurvival.block.PechPart;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChimneyTraceTest {
    /** A small world: chimney cells, solid cells, and a roof height (sky above it). */
    private static final class World implements ChimneyTrace.Cells {
        final Set<String> chimney = new HashSet<>(), solid = new HashSet<>();
        int roofY = Integer.MAX_VALUE;

        World pipe(int x, int y, int z) {
            chimney.add(x + "," + y + "," + z);
            return this;
        }

        World solid(int x, int y, int z) {
            solid.add(x + "," + y + "," + z);
            return this;
        }

        public boolean loaded(int x, int y, int z) {
            return true;
        }

        public boolean chimney(int x, int y, int z) {
            return chimney.contains(x + "," + y + "," + z);
        }

        public boolean open(int x, int y, int z) {
            return !chimney(x, y, z) && !solid.contains(x + "," + y + "," + z);
        }

        public boolean sky(int x, int y, int z) {
            return y > roofY;
        }
    }

    @Test
    void flueUnderTheSkyDrawsWithoutAChimney() {
        World w = new World();
        w.roofY = 0;
        var r = ChimneyTrace.trace(0, 1, 0, w);
        assertEquals(ChimneyTrace.Draught.OUTDOORS, r.draught());
        assertTrue(r.draught().good);
        assertEquals(1, r.exitY());
    }

    @Test
    void flueUnderARoofSmokesIntoTheRoom() {
        World w = new World();
        w.roofY = 4;
        var r = ChimneyTrace.trace(0, 1, 0, w);
        assertEquals(ChimneyTrace.Draught.NONE, r.draught());
        assertFalse(r.draught().good);
    }

    @Test
    void aBlockOnTheFlueBlocksIt() {
        assertEquals(ChimneyTrace.Draught.BLOCKED, ChimneyTrace.trace(0, 1, 0, new World().solid(0, 2, 0)).draught());
    }

    @Test
    void smokeGoesUpTheChimneyAndOutOfItsTop() {
        World w = new World().pipe(0, 2, 0).pipe(0, 3, 0).pipe(0, 4, 0).pipe(0, 5, 0);
        w.roofY = 4;   // the chimney pierces the roof
        var r = ChimneyTrace.trace(0, 1, 0, w);
        assertEquals(ChimneyTrace.Draught.CHIMNEY, r.draught());
        assertEquals(5, r.exitY());
        assertEquals(4, r.length());
    }

    @Test
    void aChimneyMayTurnSideways() {
        // up two, over two (a horizontal run under a beam), then up again
        World w = new World().pipe(0, 2, 0).pipe(0, 3, 0).pipe(1, 3, 0).pipe(2, 3, 0).pipe(2, 4, 0).pipe(2, 5, 0)
                .solid(0, 4, 0);
        var r = ChimneyTrace.trace(0, 1, 0, w);
        assertEquals(ChimneyTrace.Draught.CHIMNEY, r.draught());
        assertEquals(2, r.exitX());
        assertEquals(5, r.exitY());
    }

    @Test
    void aCappedChimneyIsBlocked() {
        World w = new World().pipe(0, 2, 0).pipe(0, 3, 0).solid(0, 4, 0);
        assertEquals(ChimneyTrace.Draught.BLOCKED, ChimneyTrace.trace(0, 1, 0, w).draught());
    }

    @Test
    void aChimneyLoopEnds() {
        World w = new World();
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) w.pipe(x, 2, z);
        w.solid(0, 3, 0).solid(1, 3, 0).solid(2, 3, 0).solid(0, 3, 1).solid(1, 3, 1).solid(2, 3, 1).solid(0, 3, 2).solid(1, 3, 2).solid(2, 3, 2);
        var r = ChimneyTrace.trace(0, 1, 0, w);
        assertEquals(ChimneyTrace.Draught.BLOCKED, r.draught());
        assertTrue(r.length() <= ChimneyTrace.MAX_LENGTH);
    }

    // ---- stove layout ---------------------------------------------------------------------------------------

    @Test
    void stovePartsFillA2x2x2BlockBehindAndRightOfTheController() {
        int[][] facings = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int[] f : facings) {
            Set<String> cells = new HashSet<>();
            for (PechPart p : PechPart.values()) {
                int[] o = p.offset(f[0], f[1]);
                cells.add(o[0] + "," + o[1] + "," + o[2]);
                // the front row is the controller's row: one step toward the mouth leaves the stove
                if (p.back == 0) assertNull(p.neighbour(0, -1, 0));
                // a world step from each part lands on the part the local maths says
                for (int[] d : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                    int[] l = PechPart.localStep(f[0], f[1], d[0], d[1], d[2]);
                    PechPart n = p.neighbour(l[0], l[1], l[2]);
                    if (n == null) continue;
                    int[] no = n.offset(f[0], f[1]);
                    assertArrayEquals(new int[]{o[0] + d[0], o[1] + d[1], o[2] + d[2]}, no);
                }
            }
            assertEquals(8, cells.size());
            // the back row is one step away from the mouth (against the facing)
            int[] back = PechPart.BASE_LEFT.offset(f[0], f[1]);
            assertArrayEquals(new int[]{-f[0], 0, -f[1]}, back);
        }
        // seen from the front of a north-facing stove (looking south), "right" is west
        assertArrayEquals(new int[]{-1, 0, 0}, PechPart.MOUTH_RIGHT.offset(0, -1));
    }

    @Test
    void theTraceListsTheChimneyCellsTheSmokeWentThroughSidewaysRunIncluded() {
        World w = new World().pipe(0, 2, 0).pipe(0, 3, 0).pipe(1, 3, 0).pipe(1, 4, 0);
        var r = ChimneyTrace.trace(0, 1, 0, w);
        assertEquals(ChimneyTrace.Draught.CHIMNEY, r.draught());
        assertEquals(4, r.cells());
        assertArrayEquals(new int[]{0, 2, 0, 0, 3, 0, 1, 3, 0, 1, 4, 0}, r.path());
        assertEquals(0, ChimneyTrace.trace(5, 1, 5, new World()).cells(), "no chimney, no path");
    }
}

package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RoomScanTest {
    /** A world of solid blocks with some open cells carved out; everything outside {@code loadedRadius} is unloaded. */
    private static final class World implements RoomScan.Cells {
        final Set<Long> open = new HashSet<>();
        int loadedRadius = 1000;

        World carve(int x0, int y0, int z0, int x1, int y1, int z1) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) open.add(RoomScan.pack(x, y, z));
            return this;
        }

        World wall(int x, int y, int z) {
            open.remove(RoomScan.pack(x, y, z));
            return this;
        }

        @Override
        public boolean loaded(int x, int y, int z) {
            return Math.abs(x) <= loadedRadius && Math.abs(z) <= loadedRadius;
        }

        @Override
        public boolean conducts(int x, int y, int z) {
            return open.contains(RoomScan.pack(x, y, z));
        }
    }

    /** A 5x3x5 air room with the stove in a corner at (0,0,0). */
    private static World banya() {
        return new World().carve(0, 0, 0, 4, 2, 4);
    }

    @Test
    void closedRoomIsSealed() {
        RoomScan.Result r = RoomScan.scan(0, 0, 0, banya());
        assertEquals(RoomScan.Seal.SEALED, r.seal);
        assertEquals(75, r.volume());
        assertTrue(r.leaks.isEmpty());
        assertTrue(r.contains(4, 2, 4));
        assertFalse(r.contains(5, 0, 0));
        assertEquals(25, r.ceiling.length);
        assertEquals(2, r.topY);
    }

    @Test
    void openDoorwayLeaksAndShowsWhere() {
        // A doorway (two cells high) in the east wall, opening onto a long corridor that runs out of the box
        World w = banya().carve(5, 0, 2, 5, 1, 2).carve(6, 0, -20, 6, 1, 20);
        RoomScan.Result r = RoomScan.scan(0, 0, 0, w);
        assertEquals(RoomScan.Seal.LEAKING, r.seal);
        assertFalse(r.leaks.isEmpty());
        assertTrue(r.contains(5, 0, 2), "the doorway is part of the room");
    }

    @Test
    void oneMissingRoofBlockLeaks() {
        // Open sky above (2,3,2): a column of air straight up and out of the box
        World w = banya().carve(2, 3, 2, 2, 40, 2);
        RoomScan.Result r = RoomScan.scan(0, 0, 0, w);
        assertEquals(RoomScan.Seal.LEAKING, r.seal);
        RoomScan.Leak leak = r.leaks.get(0);
        assertEquals(2, leak.x());
        assertEquals(1, leak.dy());
    }

    @Test
    void breachIsTheHoleNotTheEdgeOfTheWorld() {
        // A solid roof at y = 3 with open air above it, then one roof block broken
        World w = banya().carve(-12, 4, -12, 16, 40, 16);
        RoomScan.Result sealed = RoomScan.scan(0, 0, 0, w);
        assertEquals(RoomScan.Seal.SEALED, sealed.seal);
        w.carve(2, 3, 2, 2, 3, 2);
        RoomScan.Result open = RoomScan.scan(0, 0, 0, w);
        assertNotEquals(RoomScan.Seal.SEALED, open.seal);
        assertTrue(open.volume() > sealed.volume(), "the fill spills out over the roof");
        RoomScan.Leak b = RoomScan.breach(sealed, open);
        assertNotNull(b);
        assertEquals(java.util.List.of(2, 3, 2, 0, 1, 0), java.util.List.of(b.x(), b.y(), b.z(), b.dx(), b.dy(), b.dz()));
    }

    @Test
    void breachOfAnOpenedDoorwayPointsOut() {
        World w = banya().carve(6, 0, -20, 6, 1, 20);   // a corridor behind the east wall
        RoomScan.Result sealed = RoomScan.scan(0, 0, 0, w);
        assertEquals(RoomScan.Seal.SEALED, sealed.seal);
        w.carve(5, 0, 2, 5, 1, 2);                       // open the door
        RoomScan.Leak b = RoomScan.breach(sealed, RoomScan.scan(0, 0, 0, w));
        assertNotNull(b);
        assertEquals(5, b.x());
        assertEquals(2, b.z());
        assertEquals(1, b.dx());
    }

    @Test
    void closingTheHoleSealsItAgain() {
        World w = banya().carve(2, 3, 2, 2, 40, 2);
        w.wall(2, 3, 2);
        assertEquals(RoomScan.Seal.SEALED, RoomScan.scan(0, 0, 0, w).seal);
    }

    @Test
    void hugeHallIsTooBig() {
        World w = new World().carve(-7, 0, -7, 7, 5, 7);   // 15 x 6 x 15 = 1350 cells, all inside the box
        RoomScan.Result r = RoomScan.scan(0, 0, 0, w);
        assertEquals(RoomScan.Seal.TOO_BIG, r.seal);
        assertTrue(r.volume() > RoomScan.CAP);
    }

    @Test
    void unloadedNeighbourCountsAsAnOpening() {
        World w = banya();
        w.loadedRadius = 3;   // the far wall at x = 5 is in an unloaded chunk
        assertEquals(RoomScan.Seal.LEAKING, RoomScan.scan(0, 0, 0, w).seal);
    }

    @Test
    void packRoundTripsNegativeCoordinates() {
        long p = RoomScan.pack(-30000000, -64, 29999999);
        assertEquals(-30000000, RoomScan.x(p));
        assertEquals(-64, RoomScan.y(p));
        assertEquals(29999999, RoomScan.z(p));
        long q = RoomScan.pack(5, 319, -1);
        assertEquals(5, RoomScan.x(q));
        assertEquals(319, RoomScan.y(q));
        assertEquals(-1, RoomScan.z(q));
    }

    // ---- room air rules ------------------------------------------------------------------------------------

    @Test
    void sealedRoomHeatsUpAndHoldsItsHeat() {
        float target = BanyaRules.roomTargetC(100, RoomScan.Seal.SEALED);
        assertEquals(90f, target, 0.01f);
        float t = BanyaRules.AMBIENT_C;
        for (int i = 0; i < 240; i++) t = BanyaRules.stepRoomC(t, target, RoomScan.Seal.SEALED, 75, 0.5f);
        assertTrue(t > 80f, "two minutes of a hot stove heat a small sealed room: " + t);
        // Fire out, stones cold: a sealed room only cools slowly
        float cool = BanyaRules.stepRoomC(t, BanyaRules.AMBIENT_C, RoomScan.Seal.SEALED, 75, 10f);
        assertTrue(cool > t - 6f);
    }

    @Test
    void openingTheDoorLetsTheHeatOut() {
        float hot = 85f;
        float t = hot;
        float target = BanyaRules.roomTargetC(100, RoomScan.Seal.LEAKING);
        for (int i = 0; i < 20; i++) t = BanyaRules.stepRoomC(t, target, RoomScan.Seal.LEAKING, 75, 0.5f);
        assertTrue(t < BanyaRules.WARM_ROOM_C + 5f, "ten seconds with the door open: " + t);
        assertTrue(BanyaRules.steamDrainPerTick(RoomScan.Seal.LEAKING) > BanyaRules.steamDrainPerTick(RoomScan.Seal.SEALED));
    }

    @Test
    void draughtThinsSteamButNeverRemovesIt() {
        assertEquals(3, BanyaRules.effectiveSteam(3, RoomScan.Seal.SEALED));
        assertEquals(2, BanyaRules.effectiveSteam(3, RoomScan.Seal.LEAKING));
        assertEquals(1, BanyaRules.effectiveSteam(1, RoomScan.Seal.LEAKING));
        assertEquals(0, BanyaRules.effectiveSteam(0, RoomScan.Seal.SEALED));
    }

    @Test
    void hotAirAndSteamBothHeat() {
        assertEquals(0f, BanyaRules.heatGainPerSecond(0, BanyaRules.AMBIENT_C, false, false));
        assertTrue(BanyaRules.heatGainPerSecond(0, 90f, false, false) > 0f, "dry heat");
        assertTrue(BanyaRules.heatGainPerSecond(2, 90f, false, false) > BanyaRules.heatGainPerSecond(2, 30f, false, false),
                "steam takes more in a hot room");
        assertTrue(BanyaRules.heatGainPerSecond(2, 90f, true, false) > BanyaRules.heatGainPerSecond(2, 90f, false, false));
        assertTrue(BanyaRules.heatGainPerSecond(2, 90f, false, true) < BanyaRules.heatGainPerSecond(2, 90f, false, false));
    }
}

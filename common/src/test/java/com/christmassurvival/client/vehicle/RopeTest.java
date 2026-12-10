package com.christmassurvival.client.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The simulated rope drawn for leads and the gangline: a lead, not a stick (sled feel rework 2026-12-04). */
class RopeTest {
    private static final Rope.Floor NO_FLOOR = (x, y, z) -> Double.NEGATIVE_INFINITY;

    private static Rope settle(double gap, double length, Rope.Floor floor) {
        Rope r = new Rope(12);
        r.reset(0, 0, 0, gap, 0, 0);
        for (int i = 0; i < 200; i++) r.step(0, 0, 0, gap, 0, 0, length, floor);
        return r;
    }

    @Test
    void aSlackRopeSagsBetweenItsEnds() {
        Rope r = settle(3, 4, NO_FLOOR);
        assertTrue(r.y(6) < -0.6, "middle at " + r.y(6));
    }

    @Test
    void aPulledRopeRunsStraight() {
        Rope r = settle(4, 3.5, NO_FLOOR);
        assertEquals(0, r.y(6), 0.1);
    }

    @Test
    void theEndsStayOnTheirAnchors() {
        Rope r = settle(3, 4, NO_FLOOR);
        assertEquals(0, r.x(0), 1e-12);
        assertEquals(3, r.x(12), 1e-12);
        assertEquals(0, r.y(12), 1e-12);
    }

    @Test
    void aRopeLiesOnTheGroundInsteadOfFallingThrough() {
        Rope r = settle(3, 6, (x, y, z) -> -0.4);
        for (int i = 0; i <= 12; i++) assertTrue(r.y(i) >= -0.4 - 1e-9, "point " + i + " at " + r.y(i));
    }

    @Test
    void aRopeSwingsWhenAnEndMoves() {
        Rope r = settle(3, 4, NO_FLOOR);
        double before = r.x(6);
        for (int i = 0; i < 3; i++) r.step(0, 0, 1.5 * (i + 1), 3, 0, 1.5 * (i + 1), 4, NO_FLOOR);
        // the middle lags behind its moving anchors instead of jumping with them
        assertTrue(r.z(6) < 4.5 - 0.1, "middle z " + r.z(6));
        assertEquals(before, r.x(6), 0.5);
    }
}

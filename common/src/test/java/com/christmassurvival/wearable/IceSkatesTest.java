package com.christmassurvival.wearable;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IceSkatesTest {
    @Test
    void buildsMomentumGlideOnIceAndBlueIceIsFaster() {
        double vx = 0, vz = 0;
        for (int i = 0; i < 40; i++) {
            IceSkates.Result r = IceSkates.step(vx, 0, vz, 0f, 1f, 0f, true, false, false, true, true, false, false);
            vx = r.vx();
            vz = r.vz();
        }
        assertEquals(IceSkates.SPRINT_MAX_SPEED, Math.hypot(vx, vz), 0.02);

        double bvx = 0, bvz = 0;
        for (int i = 0; i < 40; i++) {
            IceSkates.Result r = IceSkates.step(bvx, 0, bvz, 0f, 1f, 0f, true, false, false, true, true, true, false);
            bvx = r.vx();
            bvz = r.vz();
        }
        assertTrue(Math.hypot(bvx, bvz) > Math.hypot(vx, vz) + 0.05);
    }

    @Test
    void razorSharpCarvingRedirectsVelocityWithoutClumsySlip() {
        // Skating +Z at 0.6, suddenly look +X (yaw -90) and hold W
        double vx = 0, vz = 0.6;
        for (int i = 0; i < 8; i++) {
            IceSkates.Result r = IceSkates.step(vx, 0, vz, -90f, 1f, 0f, true, false, false, true, true, false, false);
            vx = r.vx();
            vz = r.vz();
        }
        assertTrue(vx > 0.55 && Math.abs(vz) < 0.15, "carved sharply onto +X: (" + vx + ", " + vz + ")");
    }

    @Test
    void hockeyStopBrakesCrisplyAndFreeGlideCoastsSmoothly() {
        IceSkates.Result glide = IceSkates.step(0, 0, 0.6, 0f, 0f, 0f, false, false, false, true, true, false, false);
        IceSkates.Result stop = IceSkates.step(0, 0, 0.6, 0f, 0f, 0f, false, true, false, true, true, false, false);
        assertTrue(stop.hockeyStop());
        assertTrue(glide.vz() > 0.58);
        assertTrue(stop.vz() < 0.48);
    }

    @Test
    void skatingLeapLaunchesForwardAndPreservesMidAirCarry() {
        IceSkates.Result leap = IceSkates.step(0, 0, 0.6, 0f, 1f, 0f, true, false, true, true, true, false, false);
        assertTrue(leap.leaped());
        assertTrue(leap.vy() >= IceSkates.LEAP_VY);
        assertTrue(leap.vz() > 0.68);

        IceSkates.Result air = IceSkates.step(leap.vx(), leap.vy(), leap.vz(), 0f, 1f, 0f, true, false, false, false, false, false, true);
        assertTrue(air.vz() > 0.65, "preserved carry in air: " + air.vz());
    }

    @Test
    void snowEdgeCoastingPreservesMomentumOffIce() {
        IceSkates.Result coast = IceSkates.step(0, 0, 0.6, 0f, 1f, 0f, true, false, false, true, false, false, true, false);
        assertTrue(coast.snowCoasting());
        assertTrue(coast.vz() > 0.50, "coasted smoothly onto snow: " + coast.vz());
    }

    @Test
    void sprintRemainsActiveAcrossMinorSnowStepsAndStopsOnRealWalls() {
        // Minor snow-layer step collision: player moved >40% of intended distance -> NOT a wall stop!
        assertFalse(IceSkates.isRealWallCollision(true, 0.65, 0.78));
        // Solid wall block collision: player stopped (<40% movement) -> IS a wall stop!
        assertTrue(IceSkates.isRealWallCollision(true, 0.04, 0.78));

        // Sustained sprinting continues seamlessly across minor vanilla sprint drops as long as W is held
        assertTrue(IceSkates.resolveSprintState(true, false, false, 1.0f, false, false, true));
        // Stops cleanly when sneaking, using item, or releasing W
        assertFalse(IceSkates.resolveSprintState(true, true, true, 0.0f, false, false, true));
        assertFalse(IceSkates.resolveSprintState(true, true, true, 1.0f, true, false, true));
        assertFalse(IceSkates.resolveSprintState(true, true, true, 1.0f, false, true, true));
    }
}

package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A vehicle is on the ground anywhere between the real support under its centre and its runner bridge. */
class GroundedBandTest {
    private static final double GAP = 0.05;

    @Test
    void unbridgedTheBandIsTheOldGapAroundTheSupport() {
        // supportHeight returns the centre when nothing bridges: exactly the old |y - groundCentreY| <= gap rule
        assertTrue(SledPhysics.isGroundedOnSupport(64.0, 64, 64, GAP));
        assertTrue(SledPhysics.isGroundedOnSupport(64.05, 64, 64, GAP));
        assertTrue(SledPhysics.isGroundedOnSupport(63.95, 64, 64, GAP));
        assertFalse(SledPhysics.isGroundedOnSupport(64.06, 64, 64, GAP));
        assertFalse(SledPhysics.isGroundedOnSupport(63.94, 64, 64, GAP));
        assertFalse(SledPhysics.isGroundedOnSupport(65, 64, 64, GAP), "airborne");
    }

    @Test
    void climbingTowardAStepItIsGroundedBetweenTheCentreAndTheBridge() {
        // team front sample on a 1-block step: bridge at +0.5, the slope hug has lifted the sleigh part way
        assertTrue(SledPhysics.isGroundedOnSupport(64.2, 64, 64.5, GAP));
        assertTrue(SledPhysics.isGroundedOnSupport(64.0, 64, 64.5, GAP));
        assertTrue(SledPhysics.isGroundedOnSupport(64.5, 64, 64.5, GAP));
        assertTrue(SledPhysics.isGroundedOnSupport(64.55, 64, 64.5, GAP));
        assertFalse(SledPhysics.isGroundedOnSupport(64.6, 64, 64.5, GAP), "above the bridge is air");
        assertFalse(SledPhysics.isGroundedOnSupport(63.9, 64, 64.5, GAP), "below the real support");
    }

    @Test
    void overADeepHoleTheRunnerEndsStillCarryIt() {
        // no support found under the centre (supportY returns fromY - 5): the ends carry the vehicle, so anywhere
        // down to that low centre counts as grounded (the bridge clamp in simulate() keeps it from sinking anyway)
        assertTrue(SledPhysics.isGroundedOnSupport(64.0, 60.05, 64, GAP));
        assertTrue(SledPhysics.isGroundedOnSupport(63.5, 60.05, 64, GAP));
        assertFalse(SledPhysics.isGroundedOnSupport(64.2, 60.05, 64, GAP));
    }
}

package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SledPhysicsTest {
    private static final SledControls FWD = new SledControls(true, false, false, false);
    private static final SledControls BACK = new SledControls(false, true, false, false);
    private static final SledControls RIGHT = new SledControls(false, false, false, true);

    /** A slope falling {@code degrees} ahead of a sled heading yaw 0 (downhill ahead; negative = uphill). */
    private static Ground slope(double degrees, Surface s) {
        double drop = SledTuning.SLED_LENGTH * Math.tan(Math.toRadians(degrees));
        return new Ground(64 - drop, 64, 64 - drop / 2, 64 - drop / 2, s);
    }

    private static SledState moving(double speed) {
        SledState s = new SledState();
        s.vz = speed; // yaw 0 faces +z
        s.onGround = true;
        return s;
    }

    private static void step(SledState s, Ground g, SledControls c) {
        SledPhysics.step(s, g, c, false, 0, 0, 0);
    }

    @Test
    void icySlopeReachesTerminalSpeedAndNeverSlowsWhileTheSlopeLasts() {
        SledState s = moving(0);
        double last = 0;
        for (int i = 0; i < 600; i++) {
            step(s, slope(25, Surface.ICE), SledControls.NONE);
            assertTrue(s.horizontalSpeed() >= last - 1e-12, "slowed at tick " + i);
            last = s.horizontalSpeed();
        }
        assertTrue(last > 1.3 && last < 1.7, "terminal " + last);
    }

    @Test
    void flatSnowCoastsToExactlyZeroInFiniteTime() {
        SledState s = moving(1.0);
        double last = 1.0;
        int ticks = 0;
        while (s.horizontalSpeed() > 0) {
            step(s, slope(0, Surface.SNOW), SledControls.NONE);
            assertTrue(s.horizontalSpeed() < last, "did not slow at tick " + ticks);
            last = s.horizontalSpeed();
            assertTrue(++ticks <= 1200, "still moving after 1200 ticks");
        }
        for (int i = 0; i < 20; i++) {
            step(s, slope(0, Surface.SNOW), SledControls.NONE);
            assertEquals(0.0, s.horizontalSpeed());
        }
    }

    @Test
    void releasingKeysLosesOnlyFrictionAndDrag() {
        SledState s = moving(0.8);
        step(s, slope(0, Surface.SNOW), SledControls.NONE);
        Surface snow = Surface.SNOW;
        assertEquals(0.8 - (snow.mu() * 0.8 + snow.c() + SledTuning.DRAG * 0.64), s.horizontalSpeed(), 1e-9);
    }

    @Test
    void iceDriftsMoreThanSnowWhenCarving() {
        assertTrue(driftAfterCarve(Surface.ICE) > driftAfterCarve(Surface.SNOW));
    }

    private static double driftAfterCarve(Surface surface) {
        SledState s = moving(0.8);
        for (int i = 0; i < 20; i++) step(s, slope(0, surface), RIGHT);
        double velYaw = Math.toDegrees(Math.atan2(-s.vx, s.vz));
        return Math.abs(((s.yaw - velYaw) % 360 + 540) % 360 - 180);
    }

    @Test
    void brakeAddsFootDrag() {
        SledState s = moving(0.5);
        step(s, slope(0, Surface.SNOW), BACK);
        Surface snow = Surface.SNOW;
        assertEquals(0.5 - ((snow.mu() + SledTuning.BRAKE_MU) * 0.5 + snow.c() + SledTuning.DRAG * 0.25), s.horizontalSpeed(), 1e-9);
    }

    @Test
    void selfPushMovesOnFlatButCannotClimbTwentyDegrees() {
        SledState flat = moving(0);
        for (int i = 0; i < 120; i++) SledPhysics.step(flat, slope(0, Surface.SNOW), FWD, true, 0, 0, 0);
        assertTrue(flat.horizontalSpeed() > 0.05, "flat speed " + flat.horizontalSpeed());

        assertTrue(uphillDisplacement(20) <= 0, "climbed 20 degrees");
        assertTrue(uphillDisplacement(5) > 0, "could not climb 5 degrees");
    }

    private static double uphillDisplacement(double degrees) {
        SledState s = moving(0);
        double z = 0;
        for (int i = 0; i < 200; i++) {
            SledPhysics.step(s, slope(-degrees, Surface.SNOW), FWD, true, 0, 0, 0);
            z += s.vz;
        }
        return z;
    }

    @Test
    void pushingDoesNothingAboveItsSpeed() {
        SledState pushed = moving(0.5);
        SledState coasting = moving(0.5);
        SledPhysics.step(pushed, slope(0, Surface.SNOW), FWD, true, 0, 0, 0);
        SledPhysics.step(coasting, slope(0, Surface.SNOW), SledControls.NONE, true, 0, 0, 0);
        assertEquals(coasting.horizontalSpeed(), pushed.horizontalSpeed(), 1e-12);
    }

    @Test
    void staircaseOfSnowLayersNeverStalls() {
        SledState s = moving(0);
        double drop = SledTuning.SLED_LENGTH * Math.tan(Math.toRadians(15));
        for (int i = 0; i < 400; i++) {
            double rear = 64 - (i % 8) / 8.0;
            double front = Math.floor((rear - drop) * 8) / 8.0;
            Ground g = new Ground(front, rear, (front + rear) / 2, (front + rear) / 2, Surface.SNOW);
            double v0 = s.horizontalSpeed();
            step(s, g, SledControls.NONE);
            double maxLoss = Surface.SNOW.mu() * v0 + Surface.SNOW.c() + SledTuning.DRAG * v0 * v0;
            assertTrue(s.horizontalSpeed() >= v0 - maxLoss - 1e-9, "stalled at tick " + i);
        }
        assertTrue(s.horizontalSpeed() > 0.6, "speed " + s.horizontalSpeed());
    }

    @Test
    void speedIsCappedAtSpeedCap() {
        SledState s = moving(3.0);
        step(s, slope(60, Surface.BLUE_ICE), SledControls.NONE);
        assertTrue(s.horizontalSpeed() <= SledTuning.SPEED_CAP + 1e-12);
    }

    @Test
    void crashThresholdAndDamage() {
        assertFalse(SledPhysics.isCrash(1.15));
        assertTrue(SledPhysics.isCrash(1.16));
        assertEquals(2.25f, SledPhysics.crashDamage(1.60), 1e-4);
        assertEquals(0f, SledPhysics.crashDamage(0.9));
    }

    @Test
    void airborneIgnoresGroundForces() {
        SledState s = moving(0.8);
        s.onGround = false;
        s.vy = 0;
        step(s, new Ground(0, 0, 0, 0, Surface.HARD), SledControls.NONE);
        assertEquals(-0.08, s.vy, 1e-12);
        assertEquals(0.8 - SledTuning.DRAG * 0.64, s.horizontalSpeed(), 1e-9);
    }

    // ---- feel (rework 2026-12-04): friction mostly constant, so a sled glides --------------------------------

    private static double terminal(double degrees, Surface surface) {
        SledState s = moving(0);
        for (int i = 0; i < 2000; i++) step(s, slope(degrees, surface), SledControls.NONE);
        return s.horizontalSpeed();
    }

    @Test
    void snowHillsAreFast() {
        assertTrue(terminal(20, Surface.SNOW) >= 1.0, "20 deg snow " + terminal(20, Surface.SNOW));   // >= 20 b/s
        assertTrue(terminal(30, Surface.SNOW) >= 1.35, "30 deg snow " + terminal(30, Surface.SNOW));
        assertTrue(terminal(30, Surface.ICE) > terminal(30, Surface.SNOW));
    }

    @Test
    void flatSnowGlidesFar() {
        SledState s = moving(1.0);
        double distance = 0;
        int ticks = 0;
        while (s.horizontalSpeed() > 0 && ticks < 2000) {
            step(s, slope(0, Surface.SNOW), SledControls.NONE);
            distance += s.horizontalSpeed();
            ticks++;
        }
        assertTrue(ticks >= 100, "stopped after " + ticks + " ticks");
        assertTrue(distance >= 40, "glided " + distance + " blocks");
    }

    @Test
    void soilAndStoneStillStopTheSledQuickly() {
        for (Surface surface : new Surface[]{Surface.SOIL, Surface.HARD}) {
            SledState s = moving(1.0);
            int ticks = 0;
            while (s.horizontalSpeed() > 0) {
                step(s, slope(0, surface), SledControls.NONE);
                assertTrue(++ticks <= 40, surface + " still moving after 2 s");
            }
        }
    }

    @Test
    void selfPushReachesAJog() {
        SledState flat = moving(0);
        double top = 0;
        for (int i = 0; i < 200; i++) {
            SledPhysics.step(flat, slope(0, Surface.SNOW), FWD, true, 0, 0, 0);
            top = Math.max(top, flat.horizontalSpeed());
        }
        assertTrue(top >= 0.25, "push top speed " + top);
    }

    @Test
    void runnerEndsBridgeAHole() {
        // centre over a 1-block hole, both runner ends on the ground either side: the sled stays up
        assertEquals(64.0, SledPhysics.supportHeight(63.0, 64.0, 64.0), 1e-12);
        // centre and one end over the hole: it drops in
        assertEquals(63.0, SledPhysics.supportHeight(63.0, 63.0, 64.0), 1e-12);
        // a bump under the centre still holds it up
        assertEquals(64.5, SledPhysics.supportHeight(64.5, 64.0, 64.0), 1e-12);
        // ends on either side of a half step: the runner lies on the line between them
        assertEquals(63.75, SledPhysics.supportHeight(63.0, 63.5, 64.0), 1e-12);
        // centre past a cliff edge: the far end has nothing within reach, so it tips off
        assertEquals(59.0, SledPhysics.supportHeight(59.0, 59.0, 64.0), 1e-12);
    }

    // ---- overhaul: drift, hop, reverse, hybrid steering, glancing deflection --------------------------------

    @Test
    void highSpeedCarvingStaysResponsive() {
        assertTrue(SledPhysics.yawRate(VehicleTuning.SLED, 1.5) >= VehicleTuning.SLED.minYawRate() - 1e-6);
        assertTrue(SledPhysics.yawRate(VehicleTuning.SLEIGH, 1.0) >= VehicleTuning.SLEIGH.minYawRate() - 1e-6);
        assertTrue(SledPhysics.yawRate(VehicleTuning.SLED, 1.0) > SledPhysics.yawRate(VehicleTuning.SLEIGH, 1.0));
    }

    @Test
    void snowDriftBuildsChargeWithoutSpinoutAndBoostsOnExit() {
        SledState s = moving(1.0);
        SledControls driftRight = new SledControls(false, false, false, true, false, true, false);
        double maxAbsSlip = 0;
        for (int i = 0; i < 20; i++) {
            SledPhysics.step(VehicleTuning.SLED, s, slope(5, Surface.SNOW), driftRight, 0f, true, false, 0, 0, 0);
            maxAbsSlip = Math.max(maxAbsSlip, Math.abs(s.slipAngle));
        }
        assertTrue(maxAbsSlip >= 12.0 && maxAbsSlip <= 65.0, "controlled slip " + maxAbsSlip);
        assertTrue(s.driftCharge >= SledTuning.DRIFT_BOOST_THRESHOLD, "drift charge " + s.driftCharge);

        double speedBeforeExit = s.horizontalSpeed();
        boolean boosted = false;
        for (int i = 0; i < 10; i++) {
            SledPhysics.step(VehicleTuning.SLED, s, slope(0, Surface.SNOW), SledControls.NONE, 0f, true, false, 0, 0, 0);
            if (s.driftBoostJustFired) {
                boosted = true;
                break;
            }
        }
        assertTrue(boosted, "straightening out after charged drift should fire boost");
        assertTrue(s.horizontalSpeed() > speedBeforeExit + 0.08, "boost increased speed");
        assertEquals(0f, s.driftCharge, 1e-6);
    }

    @Test
    void aeroTuckIncreasesDownhillSpeed() {
        SledState normal = moving(0.6);
        SledState tucked = moving(0.6);
        SledControls boost = new SledControls(false, false, false, false, true, false, false);
        for (int i = 0; i < 200; i++) {
            SledPhysics.step(VehicleTuning.SLED, normal, slope(20, Surface.SNOW), SledControls.NONE, 0f, true, false, 0, 0, 0);
            SledPhysics.step(VehicleTuning.SLED, tucked, slope(20, Surface.SNOW), boost, 0f, true, false, 0, 0, 0);
        }
        assertTrue(tucked.horizontalSpeed() > normal.horizontalSpeed() + 0.15,
                "tucked " + tucked.horizontalSpeed() + " vs normal " + normal.horizontalSpeed());
    }

    @Test
    void handbrakeSlowsSmoothlyWithoutOneSecondBrickWall() {
        SledState gentle = moving(0.8);
        SledState handbrake = moving(0.8);
        SledControls space = new SledControls(false, false, false, false, false, true, false);
        SledPhysics.step(VehicleTuning.SLED, gentle, slope(0, Surface.SNOW), BACK, 0f, true, false, 0, 0, 0);
        SledPhysics.step(VehicleTuning.SLED, handbrake, slope(0, Surface.SNOW), space, 0f, true, false, 0, 0, 0);
        assertTrue(handbrake.horizontalSpeed() < gentle.horizontalSpeed());

        // Straight Space handbrake from 16 b/s should take more than 1.5s (>30 ticks) to stop — never a 1s slam
        SledState straight = moving(0.8);
        int ticks = 0;
        while (straight.horizontalSpeed() > 0 && ticks < 200) {
            double a = DogTeam.pull(straight.vz, 4, Surface.SNOW, 0.0, space, false);
            SledPhysics.step(VehicleTuning.SLED, straight, slope(0, Surface.SNOW), space, 0f, false, true, 0, 0, a);
            ticks++;
        }
        assertTrue(ticks >= 30 && ticks <= 110, "straight handbrake stop took " + ticks + " ticks");

        // Space + A/D drifting with a team should NOT brake from the team and should keep speed nicely
        SledControls drift = new SledControls(false, false, false, true, false, true, false);
        assertEquals(0.0, DogTeam.pull(0.8, 4, Surface.SNOW, 0.0, drift, false), 1e-12);
        assertEquals(0.0, HorseTeam.pull(0.8, 0.8, Surface.SNOW, 0.0, 2, drift, false), 1e-12);
    }

    @Test
    void holdingBackWhenStoppedReversesSmoothlyAndTurnInPlaceWorks() {
        SledState s = moving(0);
        SledControls revTurn = new SledControls(false, true, false, true);
        for (int i = 0; i < 20; i++) {
            SledPhysics.step(VehicleTuning.SLED, s, slope(0, Surface.SNOW), revTurn, 0f, true, false, 0, 0, 0);
        }
        double yawRad = Math.toRadians(s.yaw);
        double fwd = s.vx * (-Math.sin(yawRad)) + s.vz * Math.cos(yawRad);
        assertTrue(fwd < -0.10 && fwd >= -VehicleTuning.SLED.reverseSpeed() - 1e-6, "reverse speed " + fwd);
        assertTrue(s.yaw > 50f, "turned in place/reverse: " + s.yaw);
    }

    @Test
    void hopLaunchesWithCrestBonusAndRespectsCooldown() {
        SledState flat = moving(0.8);
        SledState crest = moving(0.8);
        SledControls jump = new SledControls(false, false, false, false, false, false, true);
        SledPhysics.step(VehicleTuning.SLED, flat, slope(0, Surface.SNOW), jump, 0f, true, false, 0, 0, 0);
        SledPhysics.step(VehicleTuning.SLED, crest, slope(15, Surface.SNOW), jump, 0f, true, false, 0, 0, 0);
        assertTrue(flat.justJumped);
        assertFalse(flat.onGround);
        assertEquals(VehicleTuning.SLED.hopVelocity(), flat.vy, 1e-6);
        assertEquals(VehicleTuning.SLED.hopVelocity() + SledTuning.CREST_HOP_BONUS, crest.vy, 1e-6);

        // Cooldown prevents instant re-hop even if grounded again
        flat.onGround = true;
        SledPhysics.step(VehicleTuning.SLED, flat, slope(0, Surface.SNOW), jump, 0f, true, false, 0, 0, 0);
        assertFalse(flat.justJumped);
    }

    @Test
    void glancingWallHitDeflectsAndSleighNeverCrashes() {
        // Grazing a wall along X while moving mostly +Z: deflects instead of crashing!
        SledPhysics.WallHit glance = SledPhysics.deflect(VehicleTuning.SLED, 0.2, 1.0, 0.0, 1.0, 0.2, 1.0, -10f);
        assertTrue(glance.deflected());
        assertFalse(glance.crashed());
        assertEquals(0.0, glance.vx(), 1e-9);
        assertEquals(0.85, glance.vz(), 1e-9);
        assertTrue(glance.yawDelta() > 0f, "nudged toward slide direction");

        // Extreme head-on wall hit crashes sled, but never ejects/crashes sleigh
        SledPhysics.WallHit sledSmash = SledPhysics.deflect(VehicleTuning.SLED, 0.0, 1.5, 0.0, 0.0, 0.0, 1.5, 0f);
        assertTrue(sledSmash.crashed());
        SledPhysics.WallHit sleighBump = SledPhysics.deflect(VehicleTuning.SLEIGH, 0.0, 1.5, 0.0, 0.0, 0.0, 1.5, 0f);
        assertFalse(sleighBump.crashed());
    }
}

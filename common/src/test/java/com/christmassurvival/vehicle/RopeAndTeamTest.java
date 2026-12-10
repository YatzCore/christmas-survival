package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RopeAndTeamTest {
    private static final SledControls FWD = new SledControls(true, false, false, false);
    private static final SledControls BACK = new SledControls(false, true, false, false);
    private static final SledControls LEFT = new SledControls(false, false, true, false);
    private static final SledControls RIGHT = new SledControls(false, false, false, true);
    private static final Ground FLAT_SNOW = new Ground(64, 64, 64, 64, Surface.SNOW);

    @Test
    void ropeIsSlackInsideFourBlocks() {
        assertArrayEquals(new double[]{0, 0, 0}, RopeForce.pull(0, 64, 0, 3.9, 64, 0, false), 1e-12);
    }

    @Test
    void ropePullsLikeASpringAndCaps() {
        assertArrayEquals(new double[]{0.04, 0, 0}, RopeForce.pull(0, 64, 0, 6, 64, 0, false), 1e-12);
        double[] far = RopeForce.pull(0, 64, 0, 0, 64, -30, false);
        assertEquals(0.12, Math.sqrt(far[0] * far[0] + far[1] * far[1] + far[2] * far[2]), 1e-12);
        assertTrue(far[2] < 0, "pulls toward the holder");
    }

    @Test
    void ropeNeverPushes() {
        // sled closing in on the holder fast: the damping may cut the pull to zero, never below
        assertArrayEquals(new double[]{0, 0, 0}, RopeForce.pull(0, 64, 0, 5, 64, 0, false, -1.0, 0, 0), 1e-12);
    }

    @Test
    void ropeSnapsPastTen() {
        assertFalse(RopeForce.snaps(10.0));
        assertTrue(RopeForce.snaps(10.01));
    }

    @Test
    void ropeToARiderOfTheSameSledIsIgnored() {
        assertArrayEquals(new double[]{0, 0, 0}, RopeForce.pull(0, 64, 0, 8, 64, 0, true), 1e-12);
    }

    @Test
    void teamTopSpeedByDogCount() {
        assertEquals(0, DogTeam.topSpeed(0), 1e-12);
        assertEquals(0.45, DogTeam.topSpeed(1), 1e-12);
        assertEquals(0.60, DogTeam.topSpeed(2), 1e-12);
        assertEquals(0.72, DogTeam.topSpeed(3), 1e-12);
        assertEquals(0.82, DogTeam.topSpeed(4), 1e-12);   // ~16.4 blocks/s cruise
        assertEquals(0.82, DogTeam.topSpeed(6), 1e-12);
    }

    @Test
    void fourDogsPullTheSledToTopSpeedOnFlatSnow() {
        SledState s = new SledState();
        s.onGround = true;
        for (int i = 0; i < 400; i++) {
            double a = DogTeam.pull(s.vz, 4, FWD);
            SledPhysics.step(s, FLAT_SNOW, FWD, false, 0, 0, a);
        }
        assertEquals(0.82, s.horizontalSpeed(), 0.02);
    }

    @Test
    void mushBurstSurgesAndDogsClimbHillsAndGrass() {
        SledControls mush = new SledControls(true, false, false, false, true, false, false);
        SledState s = new SledState();
        s.onGround = true;
        for (int i = 0; i < 200; i++) {
            double a = DogTeam.pull(s.vz, 4, Surface.SNOW, 0.0, mush, true);
            SledPhysics.step(VehicleTuning.SLED, s, FLAT_SNOW, mush, 0f, false, true, 0, 0, a);
        }
        assertTrue(s.horizontalSpeed() > 1.0, "mush burst speed " + s.horizontalSpeed());

        double rise = SledTuning.SLED_LENGTH * Math.tan(Math.toRadians(15));
        Ground uphillDirt = new Ground(64 + rise, 64, 64 + rise / 2, 64 + rise / 2, Surface.SOIL);
        SledState hill = new SledState();
        hill.onGround = true;
        for (int i = 0; i < 200; i++) {
            double a = DogTeam.pull(hill.vz, 4, Surface.SOIL, uphillDirt.pitch(), FWD, false);
            SledPhysics.step(VehicleTuning.SLED, hill, uphillDirt, FWD, 0f, false, true, 0, 0, a);
        }
        assertTrue(hill.vz > 0.45, "dogs stalled on uphill dirt: " + hill.vz);
    }

    @Test
    void slackRopesNeverBrakeTheSled() {
        assertEquals(0, DogTeam.pull(0.9, 4, FWD), 1e-12);
        assertEquals(0, DogTeam.pull(0.9, 4, SledControls.NONE), 1e-12);
    }

    @Test
    void stopIsNotInstant() {
        SledState s = new SledState();
        s.onGround = true;
        s.vz = DogTeam.topSpeed(4);
        SledPhysics.step(s, FLAT_SNOW, BACK, false, 0, 0, DogTeam.pull(s.vz, 4, BACK));
        assertTrue(s.horizontalSpeed() > 0.3, "stopped too fast: " + s.horizontalSpeed());
        int ticks = 1;
        while (s.horizontalSpeed() > 0) {
            SledPhysics.step(s, FLAT_SNOW, BACK, false, 0, 0, DogTeam.pull(s.vz, 4, BACK));
            assertTrue(++ticks <= 200, "still rolling after 200 ticks");
        }
    }

    @Test
    void teamHeadingTurnsAtDogTurnRate() {
        // vanilla boats: right increases yaw (ledger pre-flight ruling)
        assertEquals(DogTeam.TURN_RATE, DogTeam.turn(0f, RIGHT), 1e-6);
        assertEquals(10f - DogTeam.TURN_RATE, DogTeam.turn(10f, LEFT), 1e-6);
        assertEquals(10f, DogTeam.turn(10f, SledControls.NONE), 1e-6);
    }

    @Test
    void dogsTooFarFromTheirSlotAreUnhitched() {
        assertFalse(DogTeam.tooFar(12.0));
        assertTrue(DogTeam.tooFar(12.1));
    }

    @Test
    void bellsJingleWithDistanceOnly() {
        BellRhythm rest = new BellRhythm();
        for (int i = 0; i < 100; i++) assertFalse(rest.advance(0));

        BellRhythm moving = new BellRhythm();
        for (int i = 1; i <= 50; i++) assertEquals(i % 5 == 0, moving.advance(0.3), "tick " + i);

        BellRhythm shaken = new BellRhythm();
        shaken.shake();
        assertTrue(shaken.advance(0));
    }

    @Test
    void leashedSledFollowsAWalkingHolder() {
        SledState s = new SledState();
        s.onGround = true;
        s.yaw = -90; // facing +x
        double sx = 0, hx = 4, gap = 0;
        for (int i = 0; i < 300; i++) {
            hx += 0.1;
            gap = hx - sx; // the rope length the pull sees this tick
            double[] f = RopeForce.pull(sx, 64, 0, hx, 64, 0, false, 0.1 - s.vx, 0, -s.vz);
            SledPhysics.step(s, FLAT_SNOW, SledControls.NONE, false, f[0], 0, f[2]);
            sx += s.vx;
        }
        assertEquals(0.1, s.horizontalSpeed(), 0.01);
        assertTrue(gap >= 4 && gap <= 6, "gap " + gap);
    }

    @Test
    void idleTeamStaysPutButTrotsAlongAMovingSled() {
        // spec: "No key: the dogs trot at a quarter of top speed while the sled moves, and stop when it stops"
        assertEquals(0, DogTeam.pull(0, 4, SledControls.NONE), 1e-12);
        assertTrue(DogTeam.pull(0.05, 4, SledControls.NONE) > 0);
        assertTrue(DogTeam.pull(0, 4, FWD) > 0, "W starts a stopped team");
    }

    @Test
    void theDriversClientAloneMovesItsDogs() {
        // the driver's client places its hitched dogs itself; the server's (older) positions would fight it
        assertTrue(SledHitch.ignoresServerMove(true, true, false));
        // its own placement goes through
        assertFalse(SledHitch.ignoresServerMove(true, true, true));
        // everyone else (and a sled nobody here drives) follows the server as usual
        assertFalse(SledHitch.ignoresServerMove(true, false, false));
        assertFalse(SledHitch.ignoresServerMove(false, true, false));
    }
}

package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HorseTeamTest {
    private static final SledControls FWD = new SledControls(true, false, false, false);
    private static final SledControls BOOST = new SledControls(true, false, false, false, true, false, false);

    @Test
    void oneHorsePullsFasterThanBarebackOnSnow() {
        assertEquals(0.225 * HorseTeam.SPEED_PER_ATTRIBUTE, HorseTeam.topSpeed(new double[]{0.225}), 1e-9);
        assertEquals(0.3375 * HorseTeam.SPEED_PER_ATTRIBUTE, HorseTeam.topSpeed(new double[]{0.3375}), 1e-9);
        assertEquals(0.175 * HorseTeam.SPEED_PER_ATTRIBUTE, HorseTeam.topSpeed(new double[]{0.175}), 1e-9);
        assertEquals(0, HorseTeam.topSpeed(new double[0]), 1e-12);
    }

    @Test
    void pairRewardsFastHorsesWithPairBonus() {
        double expected = (0.35 * 0.175 + 0.65 * 0.3375) * HorseTeam.SPEED_PER_ATTRIBUTE * HorseTeam.PAIR_BONUS;
        assertEquals(expected, HorseTeam.topSpeed(new double[]{0.175, 0.3375}), 1e-9);
        assertEquals(expected, HorseTeam.topSpeed(new double[]{0.3375, 0.175}), 1e-9);
        assertTrue(HorseTeam.topSpeed(new double[]{0.225, 0.225}) > HorseTeam.topSpeed(new double[]{0.225}));
    }

    private static double settle(Surface surface, SledControls controls, boolean boosting) {
        Ground g = new Ground(64, 64, 64, 64, surface);
        SledState s = new SledState();
        s.onGround = true;
        for (int i = 0; i < 600; i++) {
            double a = HorseTeam.pull(s.vz, 0.7, surface, 0.0, 1, controls, boosting);
            SledPhysics.step(VehicleTuning.SLEIGH, s, g, controls, 0f, false, true, 0, 0, a);
        }
        return s.horizontalSpeed();
    }

    @Test
    void sleighSettlesAtTheSurfaceSpeedAndWadesShallowWater() {
        assertEquals(0.7, settle(Surface.SNOW, FWD, false), 0.02);
        assertEquals(0.7 * 0.80, settle(Surface.SOIL, FWD, false), 0.02);
        assertEquals(0.7 * 0.35, settle(Surface.WATER, FWD, false), 0.03);
    }

    @Test
    void gallopSpurSurgesFasterThanCruise() {
        double cruise = settle(Surface.SNOW, FWD, false);
        double spur = settle(Surface.SNOW, BOOST, true);
        assertTrue(spur > cruise * 1.2, "spur " + spur + " vs cruise " + cruise);
    }

    @Test
    void horsesClimbSnowyHillsWithoutStalling() {
        double rise = VehicleTuning.SLEIGH.length() * Math.tan(Math.toRadians(15));
        Ground uphill = new Ground(64 + rise, 64, 64 + rise / 2, 64 + rise / 2, Surface.SNOW,
                VehicleTuning.SLEIGH.length(), VehicleTuning.SLEIGH.width());
        SledState s = new SledState();
        s.onGround = true;
        for (int i = 0; i < 200; i++) {
            double a = HorseTeam.pull(s.vz, 0.7, Surface.SNOW, uphill.pitch(), 2, FWD, false);
            SledPhysics.step(VehicleTuning.SLEIGH, s, uphill, FWD, 0f, false, true, 0, 0, a);
        }
        assertTrue(s.vz > 0.55, "horses stalled uphill: " + s.vz);
    }

    @Test
    void surfaceFactors() {
        assertEquals(1.05, HorseTeam.surfaceFactor(Surface.BLUE_ICE), 1e-12);
        assertEquals(1.05, HorseTeam.surfaceFactor(Surface.ICE), 1e-12);
        assertEquals(0.85, HorseTeam.surfaceFactor(Surface.POWDER), 1e-12);
        assertEquals(0.80, HorseTeam.surfaceFactor(Surface.SOIL), 1e-12);
        assertEquals(0.65, HorseTeam.surfaceFactor(Surface.HARD), 1e-12);
        assertEquals(0.35, HorseTeam.surfaceFactor(Surface.WATER), 1e-12);
    }

    @Test
    void idleTeamStopsAStoppedSleigh() {
        assertEquals(0, HorseTeam.pull(0, 0.5, Surface.SNOW, SledControls.NONE), 1e-12);
    }

    @Test
    void fasterThanTheTeamGetsNoPull() {
        assertEquals(0, HorseTeam.pull(0.8, 0.5, Surface.SNOW, FWD), 1e-12);
    }

    @Test
    void threeHorseTroikaOutrunsPair() {
        double pair = HorseTeam.topSpeed(new double[]{0.25, 0.25});
        double troika = HorseTeam.topSpeed(new double[]{0.25, 0.25, 0.25});
        double expected = 0.25 * HorseTeam.SPEED_PER_ATTRIBUTE * HorseTeam.TROIKA_BONUS;
        assertEquals(expected, troika, 1e-9);
        assertTrue(troika > pair);
        double pull2 = HorseTeam.pull(0.2, 0.8, Surface.SNOW, 0.0, 2, FWD, false);
        double pull3 = HorseTeam.pull(0.2, 0.8, Surface.SNOW, 0.0, 3, FWD, false);
        assertTrue(pull3 > pull2);
    }
}

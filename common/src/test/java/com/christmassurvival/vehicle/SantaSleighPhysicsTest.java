package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SantaSleighPhysicsTest {
    private static final Ground FLAT_SNOW = new Ground(64, 64, 64, 64, Surface.SNOW,
            VehicleTuning.SANTA_SLEIGH.length(), VehicleTuning.SANTA_SLEIGH.width());
    private static final SledControls CLIMB = new SledControls(false, false, false, false, false, true, false);
    private static final SledControls DESCEND = new SledControls(false, false, false, false, false, false, true);
    private static final SledControls CRUISE = new SledControls(true, false, false, false, false, false, false);
    private static final SledControls TURBO = new SledControls(true, false, false, false, true, false, false);

    @Test
    void verticalRooftopTakeoffAndSmoothMidAirHover() {
        SledState s = new SledState();
        s.onGround = true;
        for (int i = 0; i < 15; i++) {
            SantaSleighPhysics.step(s, FLAT_SNOW, CLIMB, 0f, true);
        }
        assertFalse(s.onGround, "lifted off cleanly from standstill");
        assertEquals(SantaSleighPhysics.CLIMB_SPEED, s.vy, 0.02);

        // Releasing all keys damps smoothly into a steady mid-air hover
        for (int i = 0; i < 40; i++) {
            SantaSleighPhysics.step(s, FLAT_SNOW, SledControls.NONE, 0f, true);
        }
        assertEquals(0.0, s.vy, 0.01);
        assertEquals(0.0, s.horizontalSpeed(), 0.01);
    }

    @Test
    void cruiseAndStarlightTurboHitTargetSpeeds() {
        SledState s = new SledState();
        s.onGround = false;
        for (int i = 0; i < 60; i++) {
            SantaSleighPhysics.step(s, FLAT_SNOW, CRUISE, 0f, true);
        }
        assertEquals(SantaSleighPhysics.CRUISE_SPEED, s.horizontalSpeed(), 0.03);

        for (int i = 0; i < 60; i++) {
            SantaSleighPhysics.step(s, FLAT_SNOW, TURBO, 0f, true);
        }
        assertEquals(SantaSleighPhysics.TURBO_SPEED, s.horizontalSpeed(), 0.03);
    }

    @Test
    void descendAndDriverlessGentleFloatDown() {
        SledState s = new SledState();
        s.onGround = false;
        for (int i = 0; i < 20; i++) {
            SantaSleighPhysics.step(s, FLAT_SNOW, DESCEND, 0f, true);
        }
        assertEquals(-SantaSleighPhysics.DESCEND_SPEED, s.vy, 0.02);

        SledState empty = new SledState();
        empty.onGround = false;
        empty.vz = 1.0;
        for (int i = 0; i < 40; i++) {
            SantaSleighPhysics.step(empty, FLAT_SNOW, SledControls.NONE, 0f, false);
        }
        assertTrue(empty.vy < 0 && empty.vy >= -0.15, "driverless floats gently down: " + empty.vy);
        assertTrue(empty.horizontalSpeed() < 0.05, "driverless coasts to rest");
    }

    @Test
    void fiveReindeerVFormationCurvesAndStaggersSummon() {
        // At summon = 0.5, rear pair is well materialized, Rudolph (index 4) is still rising in
        float[] rearHalf = SantaSleighPhysics.reindeerTransform(0, 0f, 0f, 0.5f);
        float[] rudolphHalf = SantaSleighPhysics.reindeerTransform(4, 0f, 0f, 0.5f);
        assertTrue(rearHalf[5] > rudolphHalf[5], "staggered summon from rear to Rudolph");

        // At full summon with a right turn arc, Rudolph is centred ahead and bends furthest into the turn
        float[] rearFull = SantaSleighPhysics.reindeerTransform(0, 15f, -0.2f, 1.0f);
        float[] rudolphFull = SantaSleighPhysics.reindeerTransform(4, 15f, -0.2f, 1.0f);
        assertEquals(1.0f, rudolphFull[5], 1e-6f);
        assertTrue(rudolphFull[2] > rearFull[2], "Rudolph leads at the front point");
        assertTrue(rudolphFull[3] > rearFull[3], "Rudolph curves furthest into the turn");
        assertTrue(rudolphFull[1] > rearFull[1], "climbing lifts front reindeer gracefully");
    }

    @Test
    void santaSleighTuningHasFourSeatsBigChestAndNoCrashEject() {
        assertEquals(4, SantaSleighEntity.SEAT_COUNT);
        assertEquals(54, SantaSleighEntity.CONTAINER_SIZE);
        assertFalse(VehicleTuning.SANTA_SLEIGH.canCrashEject());
    }

    @Test
    void skyFlyoverOccursStrictlyOnceAtNightAndNeverDuringDay() {
        // Daytime (noon, morning, afternoon, dusk) and late pre-dawn must never trigger
        for (long tod : new long[]{0, 3_000, 6_000, 12_000, 15_000, 16_799, 18_400, 22_000, 23_999}) {
            assertFalse(com.christmassurvival.client.SleighGeometry.isWithinNightPass(tod), "should not appear at " + tod);
            assertTrue(com.christmassurvival.client.SleighGeometry.nightPassProgress(tod, 0f) < 0f);
        }
        // Single pass around midnight [16800..18400)
        assertTrue(com.christmassurvival.client.SleighGeometry.isWithinNightPass(16_800));
        assertTrue(com.christmassurvival.client.SleighGeometry.isWithinNightPass(17_600));
        assertTrue(com.christmassurvival.client.SleighGeometry.isWithinNightPass(18_399));
        assertEquals(0.0f, com.christmassurvival.client.SleighGeometry.nightPassProgress(16_800, 0f), 1e-4f);
        assertEquals(0.5f, com.christmassurvival.client.SleighGeometry.nightPassProgress(17_600, 0f), 1e-4f);

        // Rare Easter egg cadence: ~1 in 6 nights, never every night, never back-to-back
        java.time.LocalDate normalWinterDay = java.time.LocalDate.of(2026, 12, 5);
        int hits = 0;
        boolean prev = false;
        for (long d = 1; d <= 60; d++) {
            boolean today = com.christmassurvival.season.ChristmasSeason.isScheduledSleighDay(d, 3, normalWinterDay);
            assertFalse(today && prev, "should never occur on consecutive nights at day " + d);
            if (today) hits++;
            prev = today;
        }
        assertTrue(hits >= 8 && hits <= 12, "expected ~10 rare flyovers in 60 days, got " + hits);
    }
}

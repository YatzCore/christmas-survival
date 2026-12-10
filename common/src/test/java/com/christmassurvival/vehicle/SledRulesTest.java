package com.christmassurvival.vehicle;

import com.christmassurvival.client.vehicle.SledEffects;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SledRulesTest {
    private static final Ground FLAT_SNOW = new Ground(64, 64, 64, 64, Surface.SNOW);

    @Test
    void handoverKeepsVelocity() {
        SledState original = new SledState();
        original.vx = 0.7;
        original.vz = -0.3;
        original.yaw = 40;
        original.onGround = true;
        SledState copy = new SledState();
        copy.copyFrom(original);
        SledPhysics.step(original, FLAT_SNOW, SledControls.NONE, false, 0, 0, 0);
        SledPhysics.step(copy, FLAT_SNOW, SledControls.NONE, false, 0, 0, 0);
        assertEquals(original.vx, copy.vx, 1e-12);
        assertEquals(original.vy, copy.vy, 1e-12);
        assertEquals(original.vz, copy.vz, 1e-12);
        assertEquals(original.yaw, copy.yaw, 1e-6);
        assertTrue(copy.horizontalSpeed() > 0.5, "handover lost the speed: " + copy.horizontalSpeed());
    }

    @Test
    void inputPacksRoundTrip() {
        for (int bits = 0; bits < 128; bits++) {
            SledControls c = new SledControls(
                    (bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0,
                    (bits & 16) != 0, (bits & 32) != 0, (bits & 64) != 0);
            assertEquals(c, SledControls.unpack(c.pack()), "bits " + bits);
        }
    }

    @Test
    void bumpLossIsGentle() {
        assertEquals(1.0, SledPhysics.bumpLoss(0), 1e-6);
        assertTrue(SledPhysics.bumpLoss(0.125) > 0.98);
        assertEquals(1.0 - SledTuning.BUMP_LOSS_AT_MAX_STEP, SledPhysics.bumpLoss(SledTuning.STEP_UP), 1e-6);
    }

    @Test
    void crashLossIsClampedToObservedSpeed() {
        assertEquals(0.8, SledPhysics.clampReportedLoss(5.0, 0.7), 1e-9);
        assertEquals(0.5, SledPhysics.clampReportedLoss(0.5, 0.7), 1e-9);
        assertEquals(0.0, SledPhysics.clampReportedLoss(-1, 0.7), 1e-9);
    }

    @Test
    void snowCushionsLandings() {
        assertEquals(0.25f, SledPhysics.landingDamageScale(Surface.SNOW));
        assertEquals(0.25f, SledPhysics.landingDamageScale(Surface.POWDER));
        assertEquals(0.5f, SledPhysics.landingDamageScale(Surface.HARD));
    }

    @Test
    void hissIsSilentAtRestAndInTheAir() {
        assertEquals(0f, SledEffects.hissVolume(0.0, Surface.SNOW));
        assertEquals(0f, SledEffects.hissVolume(0.01, Surface.ICE));
        assertEquals(0f, SledEffects.hissVolume(0.5, Surface.HARD));
        assertEquals(0f, SledEffects.hissVolume(0.5, Surface.SOIL));
    }

    @Test
    void hissGrowsWithSpeed() {
        assertEquals(0.8f, SledEffects.hissVolume(1.2, Surface.SNOW));
        assertEquals(0.8f, SledEffects.hissVolume(2.0, Surface.SNOW));
        assertTrue(SledEffects.hissVolume(1.2, Surface.SNOW) > SledEffects.hissVolume(0.4, Surface.SNOW));
        assertEquals(0.7f, SledEffects.hissPitch(Surface.SNOW, 0), 1e-6);
        assertEquals(1.0f, SledEffects.hissPitch(Surface.SNOW, 1.5), 1e-6);
        assertEquals(1.3f, SledEffects.hissPitch(Surface.ICE, 1.0), 1e-6);
    }

    @Test
    void fovBoostCapsAtTenPercent() {
        assertEquals(1f, SledEffects.fovBoost(0));
        assertEquals(1.1f, SledEffects.fovBoost(1.6));
        assertEquals(1.1f, SledEffects.fovBoost(3));
    }

    @Test
    void onlyComingDownFromTheAirIsALanding() {
        // previous tick airborne and falling fast, now on the ground: a landing
        assertTrue(SledPhysics.isLanding(false, true, -0.6));
        // bottom of a steep run: fast downward movement, but the runners never left the snow
        assertFalse(SledPhysics.isLanding(true, true, -0.6));
        // a hop too small to thump
        assertFalse(SledPhysics.isLanding(false, true, -0.1));
    }
}

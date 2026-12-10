package com.christmassurvival.vehicle;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VehicleTuningTest {
    private static final Ground FLAT_SNOW = new Ground(64, 64, 64, 64, Surface.SNOW);

    private static SledState slipping() {
        SledState s = new SledState();
        s.onGround = true;
        double velYaw = Math.toRadians(20);
        s.vx = -Math.sin(velYaw) * 0.5;
        s.vz = Math.cos(velYaw) * 0.5;
        s.yaw = 0;
        return s;
    }

    private static double remainingSlip(SledState s) {
        double velYaw = Math.toDegrees(Math.atan2(-s.vx, s.vz));
        return Math.abs(SledPhysics.wrapDegrees(s.yaw - velYaw));
    }

    @Test
    void sledTuningMatchesConstantsAndBridgesSnowStepsWithTeam() {
        assertEquals(1.6, VehicleTuning.SLED.length());
        assertEquals(0.75, VehicleTuning.SLED.width());
        assertEquals(1.0, VehicleTuning.SLED.gripScale());
        assertEquals(SledTuning.STEP_UP, VehicleTuning.SLED.stepUp());
        assertEquals(1.25f, VehicleTuning.SLED.stepUpWithTeam());
        assertEquals(1.375f, VehicleTuning.SLEIGH.stepUpWithTeam());

        SledControls turn = new SledControls(false, false, false, true);
        Ground g = new Ground(63.8, 64, 63.9, 63.9, Surface.SNOW);
        SledState a = slipping();
        SledState b = new SledState();
        b.copyFrom(a);
        for (int i = 0; i < 20; i++) {
            SledPhysics.step(a, g, turn, true, 0.01, 0, 0.02);
            SledPhysics.step(VehicleTuning.SLED, b, g, turn, true, 0.01, 0, 0.02);
        }
        assertEquals(a.vx, b.vx, 0);
        assertEquals(a.vy, b.vy, 0);
        assertEquals(a.vz, b.vz, 0);
        assertEquals(a.yaw, b.yaw, 0);
    }

    @Test
    void sleighDriftsLessOnSnow() {
        SledState sled = slipping();
        SledState sleigh = slipping();
        SledPhysics.step(VehicleTuning.SLED, sled, FLAT_SNOW, SledControls.NONE, false, 0, 0, 0);
        SledPhysics.step(VehicleTuning.SLEIGH, sleigh, FLAT_SNOW, SledControls.NONE, false, 0, 0, 0);
        assertTrue(remainingSlip(sleigh) < remainingSlip(sled));
    }

    @Test
    void sleighBridgesAOneBlockStepWithATeam() {
        assertEquals(64.5, SledPhysics.supportHeight(64, 65, 64, 1.0));
        assertEquals(64, SledPhysics.supportHeight(64, 65, 64, 0.55));
    }

    @Test
    void bumpLossScalesToTheVehiclesMaxStep() {
        assertEquals(1 - SledTuning.BUMP_LOSS_AT_MAX_STEP, SledPhysics.bumpLoss(1.0, 1.0), 1e-12);
        assertTrue(SledPhysics.bumpLoss(0.5, 1.0) > SledPhysics.bumpLoss(0.5, 0.55));
    }

    @Test
    void ledyankaSpinsFasterWithLowerGripThanSled() {
        assertTrue(VehicleTuning.LEDYANKA.gripScale() < VehicleTuning.SLED.gripScale());
        assertTrue(VehicleTuning.LEDYANKA.maxYawRate() > VehicleTuning.SLED.maxYawRate());
        assertTrue(VehicleTuning.LEDYANKA.driftCapable());
    }
}

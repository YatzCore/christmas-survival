package com.christmassurvival.wearable;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WoodenSkisTest {
    @Test
    void crossCountryGlideAndPolePushOutpaceStandingAndBrakeCleanly() {
        double vx = 0, vz = 0;
        for (int i = 0; i < 40; i++) {
            WoodenSkis.Result r = WoodenSkis.step(vx, 0, vz, 0f, 1f, 0f, false, false, true, true, 0.0, i < 10 ? 8 : 0);
            vx = r.vx();
            vz = r.vz();
        }
        double flatSpeed = Math.hypot(vx, vz);
        assertTrue(flatSpeed >= WoodenSkis.NORMAL_MAX_SPEED * 0.9, "expected steady snow glide, got " + flatSpeed);
        assertTrue(flatSpeed < 0.34, "flat un-poled glide should stay gentle, got " + flatSpeed);

        WoodenSkis.Result brake = WoodenSkis.step(vx, 0, vz, 0f, 0f, 0f, false, true, true, true, 0.0, 0);
        assertTrue(brake.snowplow());
        assertTrue(Math.hypot(brake.vx(), brake.vz()) < flatSpeed * 0.85);
    }

    @Test
    void downhillCarvingAcceleratesFasterThanFlatAndSlowsOffSnow() {
        double vx = 0, vz = 0;
        for (int i = 0; i < 60; i++) {
            WoodenSkis.Result r = WoodenSkis.step(vx, 0, vz, 0f, 1f, 0f, true, false, true, true, 0.65, 0);
            vx = r.vx();
            vz = r.vz();
        }
        double downhill = Math.hypot(vx, vz);
        assertTrue(downhill > WoodenSkis.SPRINT_MAX_SPEED + 0.20, "expected thrilling downhill surge, got " + downhill);

        WoodenSkis.Result offSnow = WoodenSkis.step(vx, 0, vz, 0f, 1f, 0f, false, false, true, false, 0.0, 0);
        assertTrue(Math.hypot(offSnow.vx(), offSnow.vz()) < downhill * 0.85);
    }
}

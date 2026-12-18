package com.christmassurvival.wearable;

import com.christmassurvival.client.wearable.SkiAnimation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkiAnimationMathTest {
    @Test
    void fistCenterCancelOffsetsExactlyCancelVanillaPlayerModelArmPivots() {
        // Wide Steve right arm: pivot -5/16, box -3..+1 (center -1/16) -> total -6/16 = -0.375
        assertEquals(0.0f, (-6.0f / 16.0f) + SkiAnimation.fistCenterCancelX(true, false), 1e-5f);
        // Wide Steve left arm: pivot +5/16, box -1..+3 (center +1/16) -> total +6/16 = +0.375
        assertEquals(0.0f, (6.0f / 16.0f) + SkiAnimation.fistCenterCancelX(false, false), 1e-5f);
        // Slim Alex right arm: pivot -5/16, box -2..+1 (center -0.5/16) -> total -5.5/16
        assertEquals(0.0f, (-5.5f / 16.0f) + SkiAnimation.fistCenterCancelX(true, true), 1e-5f);
        // Slim Alex left arm: pivot +5/16, box -1..+2 (center +0.5/16) -> total +5.5/16
        assertEquals(0.0f, (5.5f / 16.0f) + SkiAnimation.fistCenterCancelX(false, true), 1e-5f);
        // Y fist center: wide (2.0 + 8.0)/16 = 10.0/16; slim (2.5 + 8.0)/16 = 10.5/16
        assertEquals(0.0f, (10.0f / 16.0f) + SkiAnimation.fistCenterCancelY(false), 1e-5f);
        assertEquals(0.0f, (10.5f / 16.0f) + SkiAnimation.fistCenterCancelY(true), 1e-5f);
    }

    @Test
    void waistAnchorLocksBottomOfTorsoToHipsAtEveryLeanAngle() {
        for (float lean : new float[]{0.0f, 0.08f, 0.16f, 0.28f, 0.34f}) {
            float[] bodyOffset = SkiAnimation.waistAnchoredBodyOffset(lean);
            float bottomY = bodyOffset[0] + 12.0f * (float) Math.cos(lean);
            float bottomZ = bodyOffset[1] + 12.0f * (float) Math.sin(lean);
            assertEquals(12.2f, bottomY, 0.01f, "Torso bottom Y must lock at waist for lean=" + lean);
            assertEquals(0.0f, bottomZ, 0.01f, "Torso bottom Z must lock at hips for lean=" + lean);
        }
    }

    @Test
    void doublePoleStrokeSweepFollowsPlantPushRecoveryCurve() {
        assertEquals(0.0f, SkiAnimation.strokeSweep(0.0f), 1e-5f);
        assertTrue(SkiAnimation.strokeSweep(0.18f) < -0.45f, "Plant phase must reach forward (negative)");
        assertEquals(1.0f, SkiAnimation.strokeSweep(0.66f), 1e-4f, "Power push must peak at +1.0");
        assertEquals(0.0f, SkiAnimation.strokeSweep(1.0f), 1e-5f);
    }
}

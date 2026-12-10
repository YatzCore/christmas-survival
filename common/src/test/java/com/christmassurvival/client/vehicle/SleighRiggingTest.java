package com.christmassurvival.client.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The sleigh's shafts and pole aim at the hitched animal(s): yaw relative to the sleigh's nose, and pitch. */
class SleighRiggingTest {
    private static final double EPS = 1e-3;

    @Test
    void anAnimalStraightAheadGivesZeroYaw() {
        // sleigh facing +z (yaw 0): the animal 1.7 ahead of the nose
        float[] a = SleighRenderer.riggingAngles(0, 64, 1.3, 0, 64, 3.0, 0f);
        assertEquals(0f, a[0], EPS);
        assertEquals(0f, a[1], EPS);
    }

    @Test
    void anAnimalStraightAheadOfATurnedSleighGivesZeroYaw() {
        // yaw 90: vanilla forward is -x
        float[] a = SleighRenderer.riggingAngles(10, 64, 5, 10 - 1.7, 64, 5, 90f);
        assertEquals(0f, a[0], EPS);
    }

    @Test
    void anAnimalToTheRightGivesPositiveYawLikeVanilla() {
        // yaw 0 faces +z, so the right is -x; a right turn increases vanilla yaw
        float[] a = SleighRenderer.riggingAngles(0, 64, 0, -0.5, 64, 1.7, 0f);
        assertTrue(a[0] > 0, "right of the nose should be +yaw, was " + a[0]);
        assertEquals(Math.toDegrees(Math.atan2(0.5, 1.7)), a[0], 0.01);
    }

    @Test
    void theYawIsRelativeToTheSleighAndWrapped() {
        // sleigh at yaw 170 (forward is (-sin170, cos170) ~ (-0.17, -0.98)); animal 20 degrees to its right
        double r = Math.toRadians(190);
        float[] a = SleighRenderer.riggingAngles(0, 64, 0, -Math.sin(r) * 1.7, 64, Math.cos(r) * 1.7, 170f);
        assertEquals(20f, a[0], 0.01);
        float[] left = SleighRenderer.riggingAngles(0, 64, 0, -Math.sin(Math.toRadians(-170)) * 1.7, 64,
                Math.cos(Math.toRadians(-170)) * 1.7, 170f);
        assertEquals(20f, left[0], 0.01);
    }

    @Test
    void aHigherAnimalGivesNegativePitchNoseUp() {
        float[] a = SleighRenderer.riggingAngles(0, 64, 0, 0, 64.5, 1.7, 0f);
        assertTrue(a[1] < 0, "a higher animal should pitch the rigging up (negative), was " + a[1]);
        assertEquals(-Math.toDegrees(Math.atan2(0.5, 1.7)), a[1], 0.01);
    }

    @Test
    void aLowerAnimalGivesPositivePitch() {
        float[] a = SleighRenderer.riggingAngles(0, 64, 0, 0, 63.5, 1.7, 0f);
        assertTrue(a[1] > 0);
    }
}

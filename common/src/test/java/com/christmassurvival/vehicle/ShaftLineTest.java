package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The horse sleigh reuses the Gangline as rigid shafts: a one-pair line whose gap is the shaft length. */
class ShaftLineTest {
    private static final SledControls RIGHT = new SledControls(false, false, false, true);

    private static double dist(Gangline g, int a, int b) {
        return Math.hypot(g.nodeX(a) - g.nodeX(b), g.nodeZ(a) - g.nodeZ(b));
    }

    @Test
    void shaftsHoldTheAnimalAtShaftLength() {
        Gangline g = Gangline.shafts();
        g.reset(0, 0, 0f, 1, null);
        double x = 0, z = 0;
        float yaw = 0;
        for (int i = 0; i < 200; i++) {
            g.steer(RIGHT, 2f);
            yaw += 0.7f;
            x -= Math.sin(Math.toRadians(yaw)) * 0.4;
            z += Math.cos(Math.toRadians(yaw)) * 0.4;
            g.step(x, z, 0.4, yaw);
            assertEquals(1.7, dist(g, 0, 1), 1e-9);
            double[] p = g.dogPos(0);
            assertEquals(g.nodeX(1), p[0], 1e-9);
            assertEquals(g.nodeZ(1), p[1], 1e-9);
        }
    }

    @Test
    void aPairRunsEitherSideOfThePole() {
        Gangline g = Gangline.shafts();
        g.reset(0, 0, 0f, 2, null);
        assertArrayEquals(new double[]{0.75, 1.7}, g.dogPos(0), 1e-9);
        assertArrayEquals(new double[]{-0.75, 1.7}, g.dogPos(1), 1e-9);
    }

    @Test
    void shaftsFoldLessThanAGangline() {
        Gangline g = Gangline.shafts();
        g.reset(0, 0, 0f, 2, null);
        for (int i = 0; i < 300; i++) {
            g.steer(RIGHT, 3f);
            g.step(0, 0, 0.3, 0f);
            assertTrue(Math.abs(SledPhysics.wrapDegrees(g.lineYaw())) <= 50 + 1e-3, "line " + g.lineYaw());
        }
    }

    @Test
    void sleighTeamTurnsAt2Degrees() {
        Gangline g = Gangline.shafts();
        g.reset(0, 0, 0f, 2, null);
        g.steer(RIGHT, 2f);
        assertEquals(2f, g.headYaw(), 1e-6);
    }

    @Test
    void pairLosingOneAnimalRunsAloneOnTheLine() {
        Gangline g = Gangline.shafts();
        g.reset(0, 0, 0f, 2, null);
        for (int i = 0; i < 10; i++) {
            g.steer(RIGHT, 2f);
            g.step(0, 0.1 * (i + 1), 0.1, 0f);
        }
        assertFalse(g.isReady(1));
        double cx = g.nodeX(1), cz = g.nodeZ(1);
        double noseX = 0, noseZ = 1.0;
        // put the nose exactly the shaft length back from the old pair centre
        double d = Math.hypot(cx - noseX, cz - noseZ);
        noseX = cx - (cx - noseX) / d * 1.7;
        noseZ = cz - (cz - noseZ) / d * 1.7;
        g.reset(noseX, noseZ, 0f, 1, new double[][]{{cx, cz}});
        assertTrue(g.isReady(1));
        assertEquals(cx, g.nodeX(1), 0.01);
        assertEquals(cz, g.nodeZ(1), 0.01);
        assertEquals(g.nodeX(1), g.dogPos(0)[0], 1e-9);
        assertEquals(g.nodeZ(1), g.dogPos(0)[1], 1e-9);
    }
}

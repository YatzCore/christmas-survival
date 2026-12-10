package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The dog team as a flexible line: sled nose -> wheel pair -> lead pair (sled feel rework 2026-12-04). */
class GanglineTest {
    private static final SledControls RIGHT = new SledControls(false, false, false, true);

    private static double dist(Gangline g, int a, int b) {
        return Math.hypot(g.nodeX(a) - g.nodeX(b), g.nodeZ(a) - g.nodeZ(b));
    }

    @Test
    void oneOrTwoDogsMakeOnePair() {
        assertEquals(0, Gangline.pairs(0));
        assertEquals(1, Gangline.pairs(1));
        assertEquals(1, Gangline.pairs(2));
        assertEquals(2, Gangline.pairs(3));
        assertEquals(2, Gangline.pairs(4));
    }

    @Test
    void straightRunKeepsTheLineStraightAheadOfTheNose() {
        Gangline g = new Gangline();
        g.reset(0, 0, 0f, 4, null);
        double noseZ = 0;
        for (int i = 0; i < 20; i++) {
            noseZ += 0.5;
            g.step(0, noseZ, 0.5, 0f);
        }
        assertEquals(0, g.nodeX(1), 1e-9);
        assertEquals(noseZ + Gangline.WHEEL_GAP, g.nodeZ(1), 1e-9);
        assertEquals(noseZ + Gangline.WHEEL_GAP + Gangline.PAIR_GAP, g.nodeZ(2), 1e-9);
        // yaw 0 faces +z, its left is +x: even dogs run on the left
        assertArrayEquals(new double[]{Gangline.DOG_SIDE, noseZ + Gangline.WHEEL_GAP}, g.dogPos(0), 1e-9);
        assertArrayEquals(new double[]{-Gangline.DOG_SIDE, noseZ + Gangline.WHEEL_GAP + Gangline.PAIR_GAP}, g.dogPos(3), 1e-9);
        assertEquals(0f, g.dogYaw(0), 1e-6);
    }

    @Test
    void aTurnTravelsDownTheLineInsteadOfSwingingItWhole() {
        Gangline g = new Gangline();
        g.reset(0, 0, 0f, 4, null);
        double noseZ = 0;
        for (int i = 0; i < 10; i++) {
            g.steer(RIGHT);
            noseZ += 0.5;
            g.step(0, noseZ, 0.5, 0f);
        }
        float head = g.headYaw(), lead = g.segmentYaw(2), wheel = g.segmentYaw(1);
        // the lead dogs turn first, the wheel dogs follow later, the sled (yaw 0) last
        assertTrue(head > lead && lead > wheel && wheel > 0, "head " + head + " lead " + lead + " wheel " + wheel);
    }

    @Test
    void segmentsKeepTheirLength() {
        Gangline g = new Gangline();
        g.reset(0, 0, 0f, 4, null);
        double x = 0, z = 0;
        float yaw = 0;
        for (int i = 0; i < 300; i++) {
            if (i % 50 < 25) g.steer(RIGHT);
            yaw += 0.7f;
            x -= Math.sin(Math.toRadians(yaw)) * 0.4;
            z += Math.cos(Math.toRadians(yaw)) * 0.4;
            g.step(x, z, 0.4, yaw);
            assertEquals(Gangline.WHEEL_GAP, dist(g, 0, 1), 1e-9);
            assertEquals(Gangline.PAIR_GAP, dist(g, 1, 2), 1e-9);
        }
    }

    @Test
    void theLineNeverFoldsBackOverTheSled() {
        Gangline g = new Gangline();
        g.reset(0, 0, 0f, 4, null);
        for (int i = 0; i < 300; i++) {
            g.steer(RIGHT);
            g.step(0, 0, 0.3, 0f);
            assertTrue(Math.abs(SledPhysics.wrapDegrees(g.lineYaw())) <= Gangline.MAX_LINE_ANGLE + 1e-3, "line " + g.lineYaw());
            assertTrue(Math.abs(SledPhysics.wrapDegrees(g.headYaw() - g.segmentYaw(2))) <= Gangline.MAX_HEAD_TURN + 1e-3);
        }
    }

    @Test
    void resettingFromTheDogsKeepsTheirShape() {
        Gangline g = new Gangline();
        // the wheel pair already off to the right (-x at yaw 0), the lead pair further round
        g.reset(0, 0, 0f, 4, new double[][]{{-1.0, 2.0}, {-2.6, 3.3}});
        assertTrue(g.nodeX(1) < -0.5 && g.nodeX(2) < g.nodeX(1), "nodes " + g.nodeX(1) + ", " + g.nodeX(2));
        assertEquals(Gangline.WHEEL_GAP, dist(g, 0, 1), 1e-9);
        assertEquals(Gangline.PAIR_GAP, dist(g, 1, 2), 1e-9);
    }

    @Test
    void pivotTurnsTeamInPlaceWithoutFolding() {
        Gangline g = new Gangline();
        g.reset(0, 0, 0f, 4, null);
        float yaw = 0f;
        for (int i = 0; i < 30; i++) {
            yaw += 3f;
            g.pivot(0, 0, 3f, yaw);
            assertEquals(Gangline.WHEEL_GAP, dist(g, 0, 1), 1e-9);
            assertEquals(Gangline.PAIR_GAP, dist(g, 1, 2), 1e-9);
        }
        assertEquals(90f, g.lineYaw(), 1e-3);
        assertEquals(90f, g.headYaw(), 1e-3);
    }

    @Test
    void stepReverseStraightensLineCleanly() {
        Gangline g = Gangline.shafts();
        g.reset(0, 0, 0f, 2, null);
        g.pivot(0, 0, 30f, 0f); // start angled off-axis
        double z = 0;
        for (int i = 0; i < 30; i++) {
            z -= 0.15;
            g.stepReverse(0, z, 0f);
            assertEquals(1.7, dist(g, 0, 1), 1e-9);
        }
        assertTrue(Math.abs(SledPhysics.wrapDegrees(g.lineYaw())) < 2.0, "aligned on reverse: " + g.lineYaw());
    }

    @Test
    void alignAheadKeepsAnimalsInFrontWithNaturalCurve() {
        Gangline dogs = new Gangline();
        dogs.reset(0, 0, 0f, 4, null);
        for (int i = 0; i < 25; i++) {
            dogs.alignAhead(0, i * 0.4, 30f, 22f);
            assertEquals(Gangline.WHEEL_GAP, dist(dogs, 0, 1), 1e-9);
            assertEquals(Gangline.PAIR_GAP, dist(dogs, 1, 2), 1e-9);
            double relLine = Math.abs(SledPhysics.wrapDegrees(dogs.lineYaw() - 30f));
            assertTrue(relLine <= Gangline.MAX_LINE_ANGLE + 1e-3, "dogs swung too wide: " + relLine);
        }
        assertTrue(SledPhysics.wrapDegrees(dogs.segmentYaw(2) - 30f) > SledPhysics.wrapDegrees(dogs.segmentYaw(1) - 30f),
                "lead pair curves further into turn than wheel pair");

        Gangline shafts = Gangline.shafts();
        shafts.reset(0, 0, 0f, 2, null);
        for (int i = 0; i < 20; i++) {
            shafts.alignAhead(0, i * 0.4, -45f, -50f);
            assertEquals(1.7, dist(shafts, 0, 1), 1e-9);
            double relShaft = Math.abs(SledPhysics.wrapDegrees(shafts.lineYaw() - (-45f)));
            assertTrue(relShaft <= shafts.maxLineAngle() + 1e-3, "shafts swung too wide: " + relShaft);
        }
    }

    @Test
    void troikaArrangesThreeHorsesAbreastWithCenterLead() {
        Gangline troika = Gangline.troika();
        troika.reset(0, 0, 0f, 3, null);
        assertEquals(1, troika.pairs());
        double[] center = troika.dogPos(0);
        double[] left = troika.dogPos(1);
        double[] right = troika.dogPos(2);
        assertEquals(0.0, center[0], 1e-9);
        assertTrue(center[1] > left[1]);
        assertTrue(left[0] > 1.0 && right[0] < -1.0);
        assertEquals(0f, troika.dogYaw(0), 1e-6);
        assertEquals(-10f, troika.dogYaw(1), 1e-6);
        assertEquals(10f, troika.dogYaw(2), 1e-6);
    }
}

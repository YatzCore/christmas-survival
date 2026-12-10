package com.christmassurvival.garland;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GarlandPhysicsTest {
    @Test
    void ropePinsEndpointsAndSwaysInWind() {
        Vec3 a = new Vec3(0, 10, 0);
        Vec3 b = new Vec3(8, 10, 0);
        float sag = GarlandRules.autoSagFor(a, b);
        GarlandRopeSim calm = new GarlandRopeSim(a, b, sag, 0.0);
        GarlandRopeSim windy = new GarlandRopeSim(a, b, sag, 0.0);

        for (int t = 0; t < 30; t++) {
            calm.step(a, b, 0f, 0f, 0f, 0f, (x, y, z) -> Double.NEGATIVE_INFINITY);
            windy.step(a, b, 0f, 1.5f, 0.8f, 1.0f, (x, y, z) -> Double.NEGATIVE_INFINITY);
        }

        // Endpoints stay pinned even under strong wind
        int last = windy.segments();
        assertEquals(a.x, windy.x(0, 1f), 1e-6);
        assertEquals(a.y, windy.y(0, 1f), 1e-6);
        assertEquals(b.x, windy.x(last, 1f), 1e-6);
        assertEquals(b.y, windy.y(last, 1f), 1e-6);

        // Midpoint deflects along +Z wind when exposed, while indoor rope stays steady
        Vec3 calmMid = calm.sample(0.5f, 1f);
        Vec3 windMid = windy.sample(0.5f, 1f);
        assertTrue(Math.abs(calmMid.z) < 0.01);
        assertTrue(windMid.z > 0.05);
    }

    @Test
    void ropeBrushImpulseDeflectsAndDamps() {
        Vec3 a = new Vec3(0, 10, 0);
        Vec3 b = new Vec3(6, 10, 0);
        GarlandRopeSim sim = new GarlandRopeSim(a, b, GarlandRules.autoSagFor(a, b), 0.0);
        int midIdx = sim.segments() / 2;
        sim.injectImpulse(midIdx, 0.0, 0.0, 0.35);
        sim.step(a, b, 0f, 0f, 0f, 0f, (x, y, z) -> Double.NEGATIVE_INFINITY);
        double peakZ = Math.abs(sim.z(midIdx, 1f));
        assertTrue(peakZ > 0.1);

        for (int t = 0; t < 120; t++) {
            sim.step(a, b, 0f, 0f, 0f, 0f, (x, y, z) -> Double.NEGATIVE_INFINITY);
        }
        assertTrue(Math.abs(sim.z(midIdx, 1f)) < peakZ * 0.25);
    }

    @Test
    void pendulumClampsAnglesAndReturnsToRest() {
        HangingPendulum pend = new HangingPendulum(0.0f);
        pend.kick(2.5f, -2.5f);
        float maxAngle = 0.85f;
        for (int t = 0; t < 20; t++) {
            pend.step(2.0f, 2.0f, 1.0f, 0f, 0f, 1.3f, maxAngle);
            assertTrue(Math.abs(pend.angleX(1f)) <= maxAngle + 1e-5f);
            assertTrue(Math.abs(pend.angleZ(1f)) <= maxAngle + 1e-5f);
        }

        for (int t = 0; t < 160; t++) {
            pend.step(0f, 0f, 0f, 0f, 0f, 1.0f, maxAngle);
        }
        assertTrue(Math.abs(pend.angleX(1f)) < 0.02f);
        assertTrue(Math.abs(pend.angleZ(1f)) < 0.02f);
    }
}

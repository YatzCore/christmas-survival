package com.christmassurvival.wearable;

import com.christmassurvival.client.wearable.WearableSpring;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WearablePhysicsTest {

    @Test
    void springSettlesOnTarget() {
        WearableSpring s = new WearableSpring(1.2f);
        for (int i = 0; i < 400; i++) s.step(0.5f, 0f, 1f);
        assertEquals(0.5f, s.angle(), 1e-3);
        assertEquals(0f, s.velocity(), 1e-3);
    }

    @Test
    void largeImpulsesStayBounded() {
        WearableSpring s = new WearableSpring(1.0f);
        for (int i = 0; i < 200; i++) {
            s.step(0f, (i % 2 == 0 ? 1 : -1) * 1000f, 1f);
            assertTrue(Math.abs(s.angle()) <= 1.0f + 1e-6, "angle out of bounds: " + s.angle());
            assertTrue(Float.isFinite(s.velocity()));
        }
    }

    @Test
    void steadyWindHoldsAnOffset() {
        WearableSpring s = new WearableSpring(1.5f);
        for (int i = 0; i < 400; i++) s.step(0f, 0.08f, 1f);
        assertTrue(s.angle() > 0.05f, "wind should push the spring off rest: " + s.angle());
        assertTrue(s.angle() < 1.5f);
    }

    @Test
    void stableWhenTheTickRateChanges() {
        // A huge frame step (lag spike) must not explode: it is split into small sub-steps.
        WearableSpring a = new WearableSpring(1.2f);
        WearableSpring b = new WearableSpring(1.2f);
        a.step(0.8f, 0f, 20f);
        for (int i = 0; i < 20; i++) b.step(0.8f, 0f, 1f);
        assertTrue(Float.isFinite(a.angle()));
        assertEquals(b.angle(), a.angle(), 0.05f);
    }

    @Test
    void chainSegmentsFollowTheirParent() {
        WearableSpring.Chain chain = new WearableSpring.Chain(3, 1.2f);
        for (int i = 0; i < 400; i++) chain.step(0.6f, 0f, 1f);
        // each segment's absolute angle hangs close to the target
        assertEquals(0.6f, chain.segment(0).angle(), 1e-2);
        assertEquals(0f, chain.segment(1).angle(), 5e-2);
    }
}

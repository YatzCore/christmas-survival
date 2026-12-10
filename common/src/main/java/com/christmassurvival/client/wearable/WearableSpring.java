package com.christmassurvival.client.wearable;

import net.minecraft.util.Mth;

/**
 * A damped angular spring for swinging wearable parts (pom-pom, scarf tail, cape, sack). Pure maths:
 * {@link #step} advances by {@code ticks} game ticks, split into small sub-steps so a lag spike
 * cannot make it explode, and the angle is clamped to +/- {@code maxAngle} radians.
 */
public final class WearableSpring {
    private static final float STIFFNESS = 0.18f;
    private static final float DAMPING = 0.28f;
    private static final float MAX_SUBSTEP = 0.5f;

    private final float maxAngle;
    private float angle;
    private float velocity;
    private float prevAngle;

    public WearableSpring(float maxAngle) {
        this.maxAngle = maxAngle;
    }

    /**
     * @param target  rest angle the spring pulls toward (radians)
     * @param force   constant push per tick (wind, movement)
     * @param ticks   elapsed game ticks
     */
    public void step(float target, float force, float ticks) {
        prevAngle = angle;
        if (!(ticks > 0f) || !Float.isFinite(ticks)) return;
        if (!Float.isFinite(force)) force = 0f;
        float maxVel = maxAngle * 2f;
        force = Mth.clamp(force, -maxVel, maxVel);
        float remaining = Math.min(ticks, 200f);
        while (remaining > 1e-6f) {
            float dt = Math.min(MAX_SUBSTEP, remaining);
            float accel = (target - angle) * STIFFNESS - velocity * DAMPING + force;
            velocity = Mth.clamp(velocity + accel * dt, -maxVel, maxVel);
            angle += velocity * dt;
            if (angle > maxAngle) { angle = maxAngle; velocity = Math.min(velocity, 0f); }
            if (angle < -maxAngle) { angle = -maxAngle; velocity = Math.max(velocity, 0f); }
            remaining -= dt;
        }
    }

    /** Adds an instantaneous velocity kick (e.g. a jump or a sharp turn). */
    public void kick(float deltaVelocity) {
        if (Float.isFinite(deltaVelocity)) velocity += Mth.clamp(deltaVelocity, -maxAngle, maxAngle);
    }

    public float angle() {
        return angle;
    }

    public float velocity() {
        return velocity;
    }

    /** Angle interpolated between the previous and current tick. */
    public float angle(float partialTick) {
        return Mth.lerp(partialTick, prevAngle, angle);
    }

    /**
     * Segments hanging one under another (scarf tail, cape). Segment 0 is pulled to the target; each
     * following segment hangs straight relative to its parent and receives a lagging share of the force.
     */
    public static final class Chain {
        private final WearableSpring[] segments;

        public Chain(int count, float maxAngle) {
            segments = new WearableSpring[count];
            for (int i = 0; i < count; i++) segments[i] = new WearableSpring(maxAngle);
        }

        public void step(float target, float force, float ticks) {
            for (int i = 0; i < segments.length; i++) {
                float share = i == 0 ? 1f : 0.6f / i;
                // a following segment counter-swings against its parent's velocity
                float lag = i == 0 ? 0f : -segments[i - 1].velocity() * 0.35f;
                segments[i].step(i == 0 ? target : 0f, force * share + lag, ticks);
            }
        }

        public WearableSpring segment(int i) {
            return segments[i];
        }

        public int size() {
            return segments.length;
        }
    }
}

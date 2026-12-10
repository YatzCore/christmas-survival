package com.christmassurvival.vehicle;

/** Steering and pulling force of up to four hitched dogs (their formation is the {@link Gangline}). Pure maths. */
public final class DogTeam {
    public static final int MAX_DOGS = 4;
    public static final float TURN_RATE = 4.5f;
    public static final double GAIN = 0.085;
    public static final double STOP_MAX = 0.018;
    public static final double STOP_GAIN = 0.05;
    public static final double HANDBRAKE_MAX = 0.015;
    public static final double HANDBRAKE_GAIN = 0.04;
    public static final double BOOST_SPEED_MULT = 1.28;
    public static final double BOOST_GAIN_MULT = 1.8;
    public static final double MAX_SLOT_DISTANCE = 12.0;
    /** Below this speed an idle team counts the sled as stopped. */
    public static final double STOPPED = 0.01;
    /** Top speed by dog count (blocks/tick): four dogs ~16.4 b/s cruise, ~21 b/s Mush burst. */
    private static final double[] TOP = {0, 0.45, 0.60, 0.72, 0.82};

    private DogTeam() {}

    public static double topSpeed(int dogs) {
        return TOP[Math.max(0, Math.min(MAX_DOGS, dogs))];
    }

    /** Share of top speed the dog team maintains on a given surface (still able to wade shallow streams). */
    public static double surfaceFactor(Surface s) {
        return switch (s) {
            case BLUE_ICE, ICE, SNOW -> 1.0;
            case POWDER -> 0.90;
            case SOIL -> 0.75;
            case HARD -> 0.60;
            case WATER -> 0.35;
        };
    }

    /** The team turns {@link #TURN_RATE} degrees per tick; right increases yaw, as for vanilla boats. */
    public static float turn(float teamYaw, SledControls c) {
        return teamYaw + c.steer() * TURN_RATE;
    }

    /** Compatibility overload assuming flat snow. */
    public static double pull(double v, int dogs, SledControls c) {
        return pull(v, dogs, Surface.SNOW, 0.0, c, c.boost());
    }

    /**
     * Signed acceleration along the team heading for a sled moving at {@code v} along it. Covers the actual
     * surface's friction plus uphill gravity so dogs climb hills energetically instead of stalling.
     * Ropes only pull: a sled faster than the dogs' target gets nothing (slack), never a brake, except on S/Ctrl.
     */
    public static double pull(double v, int dogs, Surface surface, double pitch, SledControls c, boolean boosting) {
        if (dogs <= 0) return 0;
        // Space handbrake while steering initiates a drift: ropes go slack instead of slamming the brakes!
        if (c.brake()) {
            if (c.steer() != 0) return 0;
            return v > 0 ? -Math.min(HANDBRAKE_MAX, HANDBRAKE_GAIN * v) : 0;
        }
        if (c.back()) return v > 0 ? -Math.min(STOP_MAX, STOP_GAIN * v) : 0;
        if (!c.forward() && v < STOPPED) return 0; // idle dogs stop when the sled stops
        double baseTarget = topSpeed(dogs) * surfaceFactor(surface);
        if (boosting && c.forward()) baseTarget *= BOOST_SPEED_MULT;
        double target = c.forward() ? baseTarget : baseTarget / 4.0;
        if (v >= target) return 0;
        double speed = Math.max(0, v);
        double surfaceLoss = surface.mu() * speed + surface.c() + SledTuning.DRAG * speed * speed;
        double uphillAssist = pitch < 0 ? -SledTuning.SLOPE_GRAVITY * Math.sin(pitch) * 0.90 : 0.0;
        double gain = (boosting && c.forward()) ? GAIN * BOOST_GAIN_MULT : GAIN;
        return gain * (target - v) + surfaceLoss + uphillAssist;
    }

    public static boolean tooFar(double distanceFromSlot) {
        return distanceFromSlot > MAX_SLOT_DISTANCE;
    }
}

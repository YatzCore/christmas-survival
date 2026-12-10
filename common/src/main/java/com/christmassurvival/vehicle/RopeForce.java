package com.christmassurvival.vehicle;

/** A lead between the sled and whoever holds it: slack up to 4 blocks, then a capped spring; snaps past 10. */
public final class RopeForce {
    public static final double SLACK = 4.0;
    public static final double STIFFNESS = 0.02;
    public static final double MAX_PULL = 0.12;
    public static final double SNAP = 10.0;
    /** Damping on the speed at which the rope is stretching, so a towed sled follows instead of yo-yoing. */
    public static final double DAMPING = 0.2;

    private RopeForce() {}

    /**
     * Acceleration on the sled at (sx, sy, sz) toward the holder at (hx, hy, hz). Zero when the rope is slack or
     * the holder rides this same sled (pulling yourself along does nothing).
     */
    public static double[] pull(double sx, double sy, double sz, double hx, double hy, double hz, boolean sameVehicle) {
        return pull(sx, sy, sz, hx, hy, hz, sameVehicle, 0, 0, 0);
    }

    /**
     * As above, with the holder's velocity minus the sled's ({@code rvx, rvy, rvz}): a taut rope pulls harder while
     * it is stretching and less while it is shortening. It never pushes, and never pulls more than 0.12.
     */
    public static double[] pull(double sx, double sy, double sz, double hx, double hy, double hz, boolean sameVehicle,
                                double rvx, double rvy, double rvz) {
        double dx = hx - sx, dy = hy - sy, dz = hz - sz;
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (sameVehicle || d <= SLACK) return new double[]{0, 0, 0};
        double stretching = (rvx * dx + rvy * dy + rvz * dz) / d;
        double a = Math.max(0, Math.min(STIFFNESS * (d - SLACK) + DAMPING * stretching, MAX_PULL));
        return new double[]{dx / d * a, dy / d * a, dz / d * a};
    }

    public static boolean snaps(double distance) {
        return distance > SNAP;
    }
}

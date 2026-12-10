package com.christmassurvival.client.vehicle;

/**
 * A rope for drawing leads and the dog gangline: verlet points with gravity and damping, both ends pinned to
 * their anchors, segments that resist stretching but not bunching up. A slack rope sags and swings and lies on
 * the ground; a pulled one runs straight. Stepped once per client tick; drawn interpolated. Pure maths.
 */
public final class Rope {
    /** Lowest a rope point may sit at (x, y, z): the ground under it, or -infinity. */
    @FunctionalInterface
    public interface Floor {
        double minY(double x, double y, double z);
    }

    private static final double GRAVITY = 0.035;
    private static final double DAMPING = 0.88;
    private static final int ITERATIONS = 12;

    private final int segments;
    private final double[] x, y, z, px, py, pz, ox, oy, oz;

    public Rope(int segments) {
        this.segments = segments;
        int n = segments + 1;
        x = new double[n]; y = new double[n]; z = new double[n];
        px = new double[n]; py = new double[n]; pz = new double[n];
        ox = new double[n]; oy = new double[n]; oz = new double[n];
    }

    public int segments() {
        return segments;
    }

    /** Lays the rope out straight between the anchors, at rest. */
    public void reset(double ax, double ay, double az, double bx, double by, double bz) {
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            x[i] = px[i] = ox[i] = ax + (bx - ax) * t;
            y[i] = py[i] = oy[i] = ay + (by - ay) * t;
            z[i] = pz[i] = oz[i] = az + (bz - az) * t;
        }
    }

    /** One tick with the ends at A and B and the rope {@code length} blocks long. */
    public void step(double ax, double ay, double az, double bx, double by, double bz, double length, Floor floor) {
        System.arraycopy(x, 0, ox, 0, x.length);
        System.arraycopy(y, 0, oy, 0, y.length);
        System.arraycopy(z, 0, oz, 0, z.length);
        for (int i = 1; i < segments; i++) {
            double vx = (x[i] - px[i]) * DAMPING, vy = (y[i] - py[i]) * DAMPING, vz = (z[i] - pz[i]) * DAMPING;
            px[i] = x[i]; py[i] = y[i]; pz[i] = z[i];
            x[i] += vx;
            y[i] += vy - GRAVITY;
            z[i] += vz;
        }
        double rest = length / segments;
        for (int it = 0; it < ITERATIONS; it++) {
            pin(0, ax, ay, az);
            pin(segments, bx, by, bz);
            for (int i = 0; i < segments; i++) {
                int j = i + 1;
                double dx = x[j] - x[i], dy = y[j] - y[i], dz = z[j] - z[i];
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d <= rest || d < 1e-9) continue; // a rope only resists stretching
                double k = (d - rest) / d;
                boolean fi = i == 0, fj = j == segments;
                double wi = fi ? 0 : fj ? 1 : 0.5, wj = fj ? 0 : fi ? 1 : 0.5;
                x[i] += dx * k * wi; y[i] += dy * k * wi; z[i] += dz * k * wi;
                x[j] -= dx * k * wj; y[j] -= dy * k * wj; z[j] -= dz * k * wj;
            }
            for (int i = 1; i < segments; i++) {
                double min = floor.minY(x[i], y[i], z[i]);
                if (y[i] < min) {
                    y[i] = min;
                    px[i] = x[i] + (px[i] - x[i]) * 0.5; // the ground drags at it
                    pz[i] = z[i] + (pz[i] - z[i]) * 0.5;
                }
            }
        }
        pin(0, ax, ay, az);
        pin(segments, bx, by, bz);
        // Nearly at full length the rope is pulled taut: ease it onto the straight line between its anchors
        // (an iterative solver alone leaves a stretched chain sagging).
        double gap = Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az));
        double taut = Math.max(0, Math.min(1, (gap / length - 0.96) / 0.04));
        if (taut > 0) {
            for (int i = 1; i < segments; i++) {
                double t = (double) i / segments;
                x[i] += (ax + (bx - ax) * t - x[i]) * taut;
                y[i] += (ay + (by - ay) * t - y[i]) * taut;
                z[i] += (az + (bz - az) * t - z[i]) * taut;
            }
        }
    }

    private void pin(int i, double ax, double ay, double az) {
        x[i] = px[i] = ax;
        y[i] = py[i] = ay;
        z[i] = pz[i] = az;
    }

    public double x(int i) { return x[i]; }

    public double y(int i) { return y[i]; }

    public double z(int i) { return z[i]; }

    /** Point {@code i} between the last tick and this one. */
    public double x(int i, float pt) { return ox[i] + (x[i] - ox[i]) * pt; }

    public double y(int i, float pt) { return oy[i] + (y[i] - oy[i]) * pt; }

    public double z(int i, float pt) { return oz[i] + (z[i] - oz[i]) * pt; }
}

package com.christmassurvival.garland;

import net.minecraft.world.phys.Vec3;

/**
 * Pure-math Verlet rope simulation for draped holiday strands: gravity, pinned anchors, constraint relaxation,
 * wind gusts scaled by outdoor exposure, and brush impulses from players/mobs/snowballs.
 */
public final class GarlandRopeSim {
    @FunctionalInterface
    public interface Floor {
        double minY(double x, double y, double z);
    }

    private static final double GRAVITY = 0.032;
    private static final double DAMPING = 0.90;
    private static final int ITERATIONS = 10;

    private final int segments;
    private final double restSegLen;
    private final double seed;
    private final double[] x, y, z, px, py, pz, ox, oy, oz;
    private int tickCount;

    public GarlandRopeSim(Vec3 anchorA, Vec3 anchorB, float sag, double seed) {
        double dist = anchorA.distanceTo(anchorB);
        this.segments = Math.max(8, Math.min(28, (int) Math.round(dist * 2.5)));
        this.seed = seed;
        int n = segments + 1;
        x = new double[n]; y = new double[n]; z = new double[n];
        px = new double[n]; py = new double[n]; pz = new double[n];
        ox = new double[n]; oy = new double[n]; oz = new double[n];

        // Measure catenary arc length so the resting Verlet shape matches GarlandRules.sampleCatenary
        double arcLen = 0.0;
        Vec3 prev = GarlandRules.sampleCatenary(anchorA, anchorB, sag, 0.0f);
        x[0] = px[0] = ox[0] = prev.x;
        y[0] = py[0] = oy[0] = prev.y;
        z[0] = pz[0] = oz[0] = prev.z;
        for (int i = 1; i <= segments; i++) {
            Vec3 cur = GarlandRules.sampleCatenary(anchorA, anchorB, sag, i / (float) segments);
            arcLen += cur.distanceTo(prev);
            x[i] = px[i] = ox[i] = cur.x;
            y[i] = py[i] = oy[i] = cur.y;
            z[i] = pz[i] = oz[i] = cur.z;
            prev = cur;
        }
        this.restSegLen = Math.max(0.02, arcLen / segments);
    }

    public int segments() {
        return segments;
    }

    public void injectImpulse(int vertex, double vx, double vy, double vz) {
        if (vertex <= 0 || vertex >= segments) return;
        px[vertex] -= vx;
        py[vertex] -= vy;
        pz[vertex] -= vz;
    }

    public void step(Vec3 anchorA, Vec3 anchorB, float windX, float windZ, float gustWave, float exposure, Floor floor) {
        tickCount++;
        System.arraycopy(x, 0, ox, 0, x.length);
        System.arraycopy(y, 0, oy, 0, y.length);
        System.arraycopy(z, 0, oz, 0, z.length);

        double baseWind = 0.011 * exposure;
        double perpX = -windZ;
        double perpZ = windX;

        for (int i = 1; i < segments; i++) {
            double vx = (x[i] - px[i]) * DAMPING;
            double vy = (y[i] - py[i]) * DAMPING;
            double vz = (z[i] - pz[i]) * DAMPING;
            px[i] = x[i];
            py[i] = y[i];
            pz[i] = z[i];

            double frac = i / (double) segments;
            double envelope = Math.sin(frac * Math.PI);
            double wave = 0.55 + 0.45 * Math.sin(tickCount * 0.14 + i * 0.65 + seed) + 0.28 * gustWave;
            double flutter = Math.sin(tickCount * 0.23 + i * 1.1 + seed * 1.7) * 0.22 * exposure;

            double fx = (windX * wave + perpX * flutter) * baseWind * envelope;
            double fz = (windZ * wave + perpZ * flutter) * baseWind * envelope;
            double fy = -GRAVITY + Math.abs(wave) * baseWind * 0.16 * envelope;

            x[i] += vx + fx;
            y[i] += vy + fy;
            z[i] += vz + fz;
        }

        for (int it = 0; it < ITERATIONS; it++) {
            pin(0, anchorA);
            pin(segments, anchorB);
            for (int i = 0; i < segments; i++) {
                int j = i + 1;
                double dx = x[j] - x[i];
                double dy = y[j] - y[i];
                double dz = z[j] - z[i];
                double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d <= restSegLen || d < 1e-9) continue;
                double k = (d - restSegLen) / d;
                double wi = (i == 0) ? 0.0 : (j == segments ? 1.0 : 0.5);
                double wj = (j == segments) ? 0.0 : (i == 0 ? 1.0 : 0.5);
                x[i] += dx * k * wi;
                y[i] += dy * k * wi;
                z[i] += dz * k * wi;
                x[j] -= dx * k * wj;
                y[j] -= dy * k * wj;
                z[j] -= dz * k * wj;
            }
            for (int i = 1; i < segments; i++) {
                double min = floor.minY(x[i], y[i], z[i]);
                if (y[i] < min) {
                    y[i] = min;
                    px[i] = x[i] + (px[i] - x[i]) * 0.55;
                    pz[i] = z[i] + (pz[i] - z[i]) * 0.55;
                }
            }
        }
        pin(0, anchorA);
        pin(segments, anchorB);
    }

    private void pin(int i, Vec3 p) {
        x[i] = px[i] = p.x;
        y[i] = py[i] = p.y;
        z[i] = pz[i] = p.z;
    }

    public double x(int i, float pt) { return ox[i] + (x[i] - ox[i]) * pt; }
    public double y(int i, float pt) { return oy[i] + (y[i] - oy[i]) * pt; }
    public double z(int i, float pt) { return oz[i] + (z[i] - oz[i]) * pt; }

    public Vec3 sample(float t, float pt) {
        double scaled = Math.max(0.0, Math.min(1.0, t)) * segments;
        int i0 = Math.min(segments - 1, (int) Math.floor(scaled));
        double f = scaled - i0;
        double sx = x(i0, pt) + (x(i0 + 1, pt) - x(i0, pt)) * f;
        double sy = y(i0, pt) + (y(i0 + 1, pt) - y(i0, pt)) * f;
        double sz = z(i0, pt) + (z(i0 + 1, pt) - z(i0, pt)) * f;
        return new Vec3(sx, sy, sz);
    }
}

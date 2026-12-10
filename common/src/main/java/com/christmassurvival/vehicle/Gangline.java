package com.christmassurvival.vehicle;

/**
 * The team as a flexible line (dogs) or rigid shafts (horses): node 0 is the vehicle's nose, node 1 the wheel pair,
 * node 2 the lead pair. Supports classic follow-the-leader stepping, tight ahead-of-nose arc alignment
 * ({@link #alignAhead}) so animals never strand sideways beside a turning or drifting vehicle, clean pivot-in-place,
 * and straight reversing. Pure maths.
 */
public final class Gangline {
    /** Sled nose to the wheel pair, and pair to pair (blocks). */
    public static final double WHEEL_GAP = 2.2, PAIR_GAP = 2.0;
    /** A dog runs this far left/right of the line. */
    public static final double DOG_SIDE = 0.55;
    /** The lead pair looks at most this far (degrees) off its own segment. */
    public static final float MAX_HEAD_TURN = 28f;
    /** Tight natural fold limit so the line stays ahead of the sled instead of stranding sideways. */
    public static final float MAX_LINE_ANGLE = 26f;

    private final double[] x = new double[3], z = new double[3];
    /** The lead pair's recent path, oldest first: the wheel pair runs along it. */
    private final java.util.ArrayDeque<double[]> trail = new java.util.ArrayDeque<>();
    private static final int TRAIL_MAX = 64;
    private static final double TRAIL_SPACING = 0.05;
    private final double firstGap, pairGap, side;
    private final float maxLineAngle;
    private final boolean abreast;
    private int pairs, dogs;
    private float headYaw;
    private float bendDeg;
    private boolean ready;

    public Gangline() {
        this(WHEEL_GAP, PAIR_GAP, DOG_SIDE, MAX_LINE_ANGLE, false);
    }

    public Gangline(double firstGap, double pairGap, double side, float maxLineAngle) {
        this(firstGap, pairGap, side, maxLineAngle, false);
    }

    public Gangline(double firstGap, double pairGap, double side, float maxLineAngle, boolean abreast) {
        this.firstGap = firstGap;
        this.pairGap = pairGap;
        this.side = side;
        this.maxLineAngle = maxLineAngle;
        this.abreast = abreast;
    }

    /** The horse sleigh's rigid shafts: one pair, tight natural angle ahead of the dash. */
    public static Gangline shafts() {
        return new Gangline(1.7, 2.0, 0.75, 18f, false);
    }

    /** Three-abreast Russian troika shafts: single row ahead of the sleigh with korennik center + outer gallopers. */
    public static Gangline troika() {
        return new Gangline(2.1, 2.0, 1.18, 18f, true);
    }

    public static int pairs(int dogs) {
        return (Math.max(0, Math.min(DogTeam.MAX_DOGS, dogs)) + 1) / 2;
    }

    public boolean isReady(int dogs) {
        return ready && this.dogs == dogs;
    }

    public void invalidate() {
        ready = false;
    }

    /**
     * Lays the line out from the nose: through the given pair centres when known (so a re-taken team keeps its
     * shape), otherwise straight ahead along {@code yaw}.
     */
    public void reset(double noseX, double noseZ, float yaw, int dogs, double[][] pairCentres) {
        this.dogs = Math.max(0, Math.min(DogTeam.MAX_DOGS, dogs));
        this.pairs = abreast ? (this.dogs > 0 ? 1 : 0) : pairs(this.dogs);
        this.headYaw = yaw;
        this.bendDeg = 0f;
        x[0] = noseX;
        z[0] = noseZ;
        if (pairCentres != null && pairCentres.length >= pairs) {
            for (int i = 1; i <= pairs; i++) {
                x[i] = pairCentres[i - 1][0];
                z[i] = pairCentres[i - 1][1];
                place(i, i - 1, gap(i));
            }
            if (pairs > 0) headYaw = segmentYaw(pairs);
            resetTrail();
            ready = true;
            return;
        } else {
            double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
            double along = 0;
            for (int i = 1; i <= pairs; i++) {
                along += gap(i);
                x[i] = noseX + fx * along;
                z[i] = noseZ + fz * along;
            }
        }
        resetTrail();
        ready = true;
    }

    /** A/D turn the lead pair {@link DogTeam#TURN_RATE} degrees a tick. */
    public void steer(SledControls controls) {
        steer(controls, DogTeam.TURN_RATE);
    }

    public void steer(SledControls controls, float turnRate) {
        headYaw += controls.steer() * turnRate;
        clampHead();
    }

    /** Smoothly steers {@code headYaw} toward {@code targetYaw} by at most {@code maxDelta} degrees this tick. */
    public void steerToward(float targetYaw, float maxDelta) {
        if (pairs == 0) return;
        double diff = SledPhysics.wrapDegrees(targetYaw - headYaw);
        double step = Math.max(-maxDelta, Math.min(maxDelta, diff));
        headYaw += (float) step;
        clampHead();
    }

    /**
     * Tight, natural ahead-of-nose alignment used while driving/drifting: anchors segment 1 and segment 2 ahead of
     * {@code noseX, noseZ} along {@code baseYaw}, smoothly curving into turns by {@code targetBendDeg} (clamped
     * within {@link #maxLineAngle}) so animals lead curves gracefully without ever stranding sideways.
     */
    public void alignAhead(double noseX, double noseZ, float baseYaw, float targetBendDeg) {
        if (pairs == 0) return;
        float clampedTarget = Math.max(-maxLineAngle, Math.min(maxLineAngle, targetBendDeg));
        // Ease bend smoothly (~25% per tick) for organic, fluid curving without snapping
        bendDeg += (clampedTarget - bendDeg) * 0.25f;

        x[0] = noseX;
        z[0] = noseZ;

        // First segment bends gently (45% of total bend for 2 pairs, 75% for 1 pair/shafts)
        float seg1Offset = pairs == 1 ? bendDeg * 0.75f : bendDeg * 0.45f;
        float seg1Yaw = baseYaw + seg1Offset;
        double r1 = Math.toRadians(seg1Yaw);
        x[1] = x[0] - Math.sin(r1) * firstGap;
        z[1] = z[0] + Math.cos(r1) * firstGap;

        if (pairs == 2) {
            float seg2Yaw = baseYaw + bendDeg;
            double r2 = Math.toRadians(seg2Yaw);
            x[2] = x[1] - Math.sin(r2) * pairGap;
            z[2] = z[1] + Math.cos(r2) * pairGap;
            headYaw = seg2Yaw + bendDeg * 0.35f;
        } else {
            headYaw = seg1Yaw + bendDeg * 0.30f;
        }
        clampHead();
        resetTrail();
    }

    /**
     * Rotates the team smoothly around the nose when turning in place or at very low speed, so dogs/horses
     * sidestep naturally instead of locking up.
     */
    public void pivot(double noseX, double noseZ, float deltaYaw, float sledYaw) {
        if (pairs == 0) return;
        double shiftX = noseX - x[0], shiftZ = noseZ - z[0];
        x[0] = noseX;
        z[0] = noseZ;
        double rad = Math.toRadians(deltaYaw);
        double c = Math.cos(rad), s = Math.sin(rad);
        for (int i = 1; i <= pairs; i++) {
            double dx = (x[i] + shiftX) - noseX;
            double dz = (z[i] + shiftZ) - noseZ;
            x[i] = noseX + dx * c - dz * s;
            z[i] = noseZ + dx * s + dz * c;
            place(i, i - 1, gap(i));
        }
        headYaw += deltaYaw;
        limitFold(sledYaw);
        resetTrail();
        clampHead();
    }

    /**
     * Reversing step: moves the nose back and smoothly eases the animals to stay lined up ahead of the nose
     * without folding or kinking the gangline/shafts.
     */
    public void stepReverse(double noseX, double noseZ, float sledYaw) {
        if (pairs == 0) return;
        bendDeg *= 0.75f;
        x[0] = noseX;
        z[0] = noseZ;
        double fx = -Math.sin(Math.toRadians(sledYaw)), fz = Math.cos(Math.toRadians(sledYaw));
        double along = 0;
        for (int i = 1; i <= pairs; i++) {
            along += gap(i);
            double tx = noseX + fx * along;
            double tz = noseZ + fz * along;
            x[i] += (tx - x[i]) * 0.30;
            z[i] += (tz - z[i]) * 0.30;
            place(i, i - 1, gap(i));
        }
        headYaw += (float) (SledPhysics.wrapDegrees(sledYaw - headYaw) * 0.30);
        limitFold(sledYaw);
        resetTrail();
        clampHead();
    }

    /**
     * One forward tick: the lead pair runs {@code advance} blocks along its heading, the wheel pair runs where
     * the lead pair ran {@link #PAIR_GAP} blocks ago, and the line is re-pinned to the nose at fixed segment lengths.
     */
    public void step(double noseX, double noseZ, double advance, float sledYaw) {
        if (pairs == 0) return;
        double hy = Math.toRadians(headYaw), a = Math.max(0, advance);
        x[pairs] += -Math.sin(hy) * a;
        z[pairs] += Math.cos(hy) * a;
        if (pairs == 2) {
            double[] p = alongTrail(pairGap);
            x[1] = p[0];
            z[1] = p[1];
        }
        x[0] = noseX;
        z[0] = noseZ;
        for (int i = 1; i <= pairs; i++) place(i, i - 1, gap(i));
        if (limitFold(sledYaw)) resetTrail();
        double[] last = trail.peekLast();
        if (last == null || Math.hypot(x[pairs] - last[0], z[pairs] - last[1]) >= TRAIL_SPACING) {
            trail.addLast(new double[]{x[pairs], z[pairs]});
            if (trail.size() > TRAIL_MAX) trail.removeFirst();
        }
        clampHead();
    }

    private double[] alongTrail(double distance) {
        double px = x[pairs], pz = z[pairs], left = distance;
        java.util.Iterator<double[]> it = trail.descendingIterator();
        double dirX = 0, dirZ = -1;
        while (it.hasNext()) {
            double[] q = it.next();
            double d = Math.hypot(q[0] - px, q[1] - pz);
            if (d < 1e-9) continue;
            dirX = (q[0] - px) / d;
            dirZ = (q[1] - pz) / d;
            if (d >= left) return new double[]{px + dirX * left, pz + dirZ * left};
            left -= d;
            px = q[0];
            pz = q[1];
        }
        return new double[]{px + dirX * left, pz + dirZ * left};
    }

    private void resetTrail() {
        trail.clear();
        if (pairs == 2) trail.addLast(new double[]{x[1], z[1]});
        trail.addLast(new double[]{x[pairs], z[pairs]});
    }

    public double nodeX(int i) {
        return x[i];
    }

    public double nodeZ(int i) {
        return z[i];
    }

    public int pairs() {
        return pairs;
    }

    public float headYaw() {
        return headYaw;
    }

    public float maxLineAngle() {
        return maxLineAngle;
    }

    /** Yaw of segment {@code k}, from node k-1 to node k. */
    public float segmentYaw(int k) {
        return yawOf(x[k] - x[k - 1], z[k] - z[k - 1]);
    }

    /** The direction the team pulls the sled: along the first segment. */
    public float lineYaw() {
        return pairs == 0 ? headYaw : segmentYaw(1);
    }

    /** Where dog {@code index} runs: its pair's node, even indices on the left; a lone dog on the line itself. */
    public double[] dogPos(int index) {
        if (abreast) {
            double yaw = Math.toRadians(segmentYaw(1));
            double lx = Math.cos(yaw), lz = Math.sin(yaw);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);
            if (dogs <= 1) {
                return new double[]{x[1], z[1]};
            }
            if (dogs == 2) {
                double s = index == 0 ? 0.85 : -0.85;
                return new double[]{x[1] + lx * s, z[1] + lz * s};
            }
            double s = index == 1 ? this.side : (index == 2 ? -this.side : 0.0);
            double ahead = index == 0 ? 0.30 : 0.0;
            return new double[]{x[1] + lx * s + fx * ahead, z[1] + lz * s + fz * ahead};
        }
        int node = index / 2 + 1;
        boolean alone = index % 2 == 0 && index == dogs - 1;
        double side = alone ? 0 : index % 2 == 0 ? this.side : -this.side;
        double yaw = Math.toRadians(segmentYaw(node));
        return new double[]{x[node] + Math.cos(yaw) * side, z[node] + Math.sin(yaw) * side};
    }

    /** Which way dog {@code index} faces: between its own segment and the one ahead (the lead: its heading). */
    public float dogYaw(int index) {
        if (abreast) {
            float own = segmentYaw(1);
            float base = own + (float) SledPhysics.wrapDegrees(headYaw - own) / 2f;
            if (dogs >= 3) {
                if (index == 1) return base - 10f;
                if (index == 2) return base + 10f;
            }
            return base;
        }
        int node = index / 2 + 1;
        float own = segmentYaw(node);
        float ahead = node < pairs ? segmentYaw(node + 1) : headYaw;
        return own + (float) SledPhysics.wrapDegrees(ahead - own) / 2f;
    }

    private double gap(int k) {
        return k == 1 ? firstGap : pairGap;
    }

    private void place(int i, int from, double len) {
        double dx = x[i] - x[from], dz = z[i] - z[from];
        double d = Math.hypot(dx, dz);
        if (d < 1e-9) {
            double hy = Math.toRadians(headYaw), sign = i > from ? 1 : -1;
            dx = -Math.sin(hy) * sign;
            dz = Math.cos(hy) * sign;
            d = 1;
        }
        x[i] = x[from] + dx / d * len;
        z[i] = z[from] + dz / d * len;
    }

    private boolean limitFold(float sledYaw) {
        double rel = SledPhysics.wrapDegrees(segmentYaw(1) - sledYaw);
        if (Math.abs(rel) <= maxLineAngle) return false;
        double delta = Math.signum(rel) * maxLineAngle - rel;
        double c = Math.cos(Math.toRadians(delta)), s = Math.sin(Math.toRadians(delta));
        for (int i = 1; i <= pairs; i++) {
            double dx = x[i] - x[0], dz = z[i] - z[0];
            x[i] = x[0] + dx * c - dz * s;
            z[i] = z[0] + dx * s + dz * c;
        }
        headYaw += (float) delta;
        return true;
    }

    private void clampHead() {
        if (pairs == 0) return;
        float seg = segmentYaw(pairs);
        double rel = SledPhysics.wrapDegrees(headYaw - seg);
        if (Math.abs(rel) > MAX_HEAD_TURN) headYaw = seg + (float) (Math.signum(rel) * MAX_HEAD_TURN);
    }

    static float yawOf(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}

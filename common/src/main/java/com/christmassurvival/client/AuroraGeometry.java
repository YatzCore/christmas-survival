package com.christmassurvival.client;

/**
 * Builds the Northern Lights mesh as plain triangles. Uses no Minecraft classes, so the look can be
 * previewed outside the game.
 *
 * <p>Space is the camera-centred sky dome: -Z is north, +Y is up. Every vertex is pulled in to
 * {@link #MAX_DIST} along its own direction, which keeps the sky inside the far plane even at
 * 2-chunk render distance without changing where anything appears on screen.
 *
 * <p>Each night (world day) gets one of several displays, so the sky differs night to night, and
 * within a night slow "substorm" surges brighten the curtains, speed them up and light a pink lower
 * fringe.
 */
public final class AuroraGeometry {
    private AuroraGeometry() {}

    @FunctionalInterface
    public interface Sink {
        void vertex(float x, float y, float z, float r, float g, float b, float a);
    }

    public enum Style {
        /** Gentle, low green arcs with soft rays. */
        QUIET_ARC,
        /** Classic folded curtains with bright rays, violet tops and pink fringes during surges. */
        CURTAINS,
        /** Rare: many fast curtains, one passing overhead, red tops. */
        STORM,
        /** Rare: a deep red glow high in the sky above green arcs. */
        CRIMSON
    }

    private static final float MAX_DIST = 96.0f;

    // Palette (kept a little saturated for a Minecraft feel rather than photo realism)
    private static final float[] GREEN = {0.28f, 1.00f, 0.50f};
    private static final float[] TEAL = {0.12f, 0.86f, 0.66f};
    private static final float[] VIOLET = {0.52f, 0.24f, 0.98f};
    private static final float[] CRIMSON_RED = {0.98f, 0.14f, 0.30f};
    private static final float[] PINK = {1.00f, 0.30f, 0.66f};
    private static final float[] WHITE = {0.85f, 1.00f, 0.90f};

    // Vertical profile of a curtain: fraction of height -> relative brightness.
    // A sharp, bright lower edge and a long fade upward, as in real aurora.
    private static final float[] CURTAIN_V = {0.00f, 0.07f, 0.22f, 0.45f, 0.72f, 1.00f};
    private static final float[] CURTAIN_A = {0.55f, 1.00f, 0.75f, 0.42f, 0.17f, 0.00f};
    private static final float FRINGE_DEPTH = 2.6f;

    // Diffuse glow: soft both ways.
    private static final float[] GLOW_V = {0.00f, 0.30f, 1.00f};
    private static final float[] GLOW_A = {0.00f, 1.00f, 0.00f};

    /** One curtain (or diffuse glow) in the sky. */
    private record Band(
            float azCenter, float azSpan,   // radians; 0 = north
            float radius, float baseY, float height,
            float foldAmp, float foldFreq,
            float rayFreq, float rayStrength,
            float speed, float alpha, float fringe,
            float[] top, boolean diffuse, int seed) {}

    public static Style styleForDay(long day) {
        float h = hash(mixDay(day), 0x5EED);
        if (h < 0.30f) return Style.QUIET_ARC;
        if (h < 0.74f) return Style.CURTAINS;
        if (h < 0.89f) return Style.STORM;
        return Style.CRIMSON;
    }

    /**
     * @param day     world day index (dayTime / 24000), picks tonight's display
     * @param t       time in seconds, drives all motion
     * @param vis     overall visibility 0..~1.3 (night, weather)
     * @param calm    0..1 after-blizzard calm; clear cold air makes the display stronger
     */
    public static void build(Sink sink, long day, float t, float vis, float calm) {
        build(sink, styleForDay(day), day, t, vis, calm);
    }

    public static void build(Sink sink, Style style, long day, float t, float vis, float calm) {
        int night = mixDay(day);
        float power = 0.82f + 0.30f * hash(night, 11);
        // Where along the northern sky tonight's display sits
        float heading = (hash(night, 12) - 0.5f) * 0.9f;
        // Substorm surges: slow swells over a minute or two
        float surge = smooth(noise(t * 0.011f, night + 3));
        float activity = clamp01(0.30f + 0.80f * surge + 0.35f * calm);
        float v = vis * power;

        switch (style) {
            case QUIET_ARC -> {
                band(sink, t, v, activity, new Band(heading, 2.9f, 82, 11, 30, 0, 0, 0, 0, 0.5f, 0.07f, 0, TEAL, true, night + 100));
                band(sink, t, v, activity * 0.6f, new Band(heading, 2.5f, 74, 15, 20, 3, 1.2f, 16, 0.35f, 0.55f, 0.50f, 0.25f, TEAL, false, night + 101));
                band(sink, t, v, activity * 0.6f, new Band(heading + 0.25f, 1.9f, 80, 25, 14, 2.5f, 1.6f, 14, 0.30f, 0.45f, 0.28f, 0.0f, VIOLET, false, night + 102));
            }
            case CURTAINS -> {
                band(sink, t, v, activity, new Band(heading, 3.0f, 84, 13, 38, 0, 0, 0, 0, 0.6f, 0.07f, 0, TEAL, true, night + 200));
                band(sink, t, v, activity, new Band(heading - 0.15f, 2.7f, 70, 17, 40, 7, 2.2f, 30, 0.80f, 1.0f, 0.52f, 1.0f, VIOLET, false, night + 201));
                band(sink, t, v, activity, new Band(heading + 0.30f, 2.0f, 78, 25, 36, 6, 2.8f, 34, 0.75f, 1.15f, 0.40f, 0.85f, VIOLET, false, night + 202));
                band(sink, t, v, activity, new Band(heading - 0.55f, 1.5f, 60, 31, 28, 5, 3.1f, 26, 0.70f, 0.9f, 0.30f, 0.75f, CRIMSON_RED, false, night + 203));
            }
            case STORM -> {
                float a = Math.max(activity, 0.55f);
                band(sink, t, v, a, new Band(heading, 3.4f, 84, 12, 44, 0, 0, 0, 0, 0.9f, 0.08f, 0, TEAL, true, night + 300));
                band(sink, t, v, a, new Band(heading, 3.0f, 78, 34, 44, 0, 0, 0, 0, 0.7f, 0.09f, 0, CRIMSON_RED, true, night + 305));
                band(sink, t, v, a, new Band(heading - 0.20f, 2.9f, 70, 15, 38, 9, 2.6f, 36, 0.90f, 1.7f, 0.55f, 1.0f, CRIMSON_RED, false, night + 301));
                band(sink, t, v, a, new Band(heading + 0.45f, 2.3f, 76, 22, 34, 8, 3.2f, 40, 0.85f, 1.9f, 0.42f, 1.0f, VIOLET, false, night + 302));
                band(sink, t, v, a, new Band(heading - 0.70f, 1.8f, 58, 30, 28, 6, 3.6f, 32, 0.80f, 1.5f, 0.34f, 0.9f, CRIMSON_RED, false, night + 303));
                // A curtain right overhead: its rays seem to converge toward the zenith
                band(sink, t, v, a, new Band(heading + 0.10f, 2.4f, 34, 54, 30, 6, 2.4f, 30, 0.85f, 1.4f, 0.36f, 1.0f, VIOLET, false, night + 304));
            }
            case CRIMSON -> {
                band(sink, t, v, activity, new Band(heading, 3.2f, 80, 22, 50, 0, 0, 0, 0, 0.5f, 0.17f, 0, CRIMSON_RED, true, night + 400));
                band(sink, t, v, activity, new Band(heading + 0.40f, 2.6f, 74, 30, 40, 0, 0, 0, 0, 0.4f, 0.10f, 0, VIOLET, true, night + 401));
                band(sink, t, v, activity, new Band(heading - 0.10f, 2.6f, 72, 13, 24, 5, 2.0f, 26, 0.65f, 0.8f, 0.46f, 0.6f, CRIMSON_RED, false, night + 402));
                band(sink, t, v, activity, new Band(heading + 0.35f, 1.9f, 78, 20, 20, 4, 2.4f, 28, 0.60f, 0.9f, 0.30f, 0.5f, CRIMSON_RED, false, night + 403));
            }
        }
    }

    private static void band(Sink sink, float t, float vis, float activity, Band b) {
        float[] profV = b.diffuse ? GLOW_V : CURTAIN_V;
        float[] profA = b.diffuse ? GLOW_A : CURTAIN_A;
        int rows = profV.length;
        int segs = Math.max(24, (int) (b.azSpan * 64));
        float speed = b.speed * (0.7f + 0.6f * activity);
        float drift = 0.12f * (float) Math.sin(t * 0.008f + b.seed);

        int cols = segs + 1;
        float[] cx = new float[cols], cz = new float[cols], base = new float[cols];
        float[] height = new float[cols], alpha = new float[cols], ray = new float[cols];

        for (int i = 0; i < cols; i++) {
            float f = i / (float) segs;
            float az = b.azCenter + drift + (f - 0.5f) * b.azSpan;

            // Folds: the curtain bends toward and away from the viewer and slowly writhes
            float fold = (noise(f * b.foldFreq + t * 0.035f * speed, b.seed) * 2 - 1) * b.foldAmp
                    + (float) Math.sin(f * b.foldFreq * 2.3f + t * 0.11f * speed + b.seed) * b.foldAmp * 0.35f;
            float r = b.radius + fold;
            cx[i] = (float) Math.sin(az) * r;
            cz[i] = (float) -Math.cos(az) * r;
            base[i] = b.baseY + (noise(f * 2.1f + t * 0.02f * speed, b.seed + 1) * 2 - 1) * 3.0f;

            // Rays: banded noise sliding along the curtain, two octaves
            float rr = 0.65f * bandNoise(f * b.rayFreq + t * 0.16f * speed, b.seed + 2)
                    + 0.35f * bandNoise(f * b.rayFreq * 2.3f - t * 0.25f * speed, b.seed + 3);
            rr = lerp(b.rayStrength, 1.0f, rr);
            ray[i] = rr;

            float env = smoothstep(0.0f, 0.22f, f) * smoothstep(0.0f, 0.22f, 1.0f - f);
            // Bright patches wander along the curtain; a surge races along it as a travelling wave
            float patch = b.diffuse ? 1.0f : 0.3f + 0.7f * smooth(noise(f * 3.2f + t * 0.025f * speed, b.seed + 4));
            float wave = 1.0f + 0.22f * activity * (float) Math.sin(f * 16.0f - t * 0.9f * speed + b.seed);

            alpha[i] = b.alpha * vis * env * patch * (0.45f + 0.55f * rr) * wave * (0.6f + 0.4f * activity);
            height[i] = b.height * (b.diffuse ? 1.0f : (0.55f + 0.6f * rr) * (0.85f + 0.3f * activity));
        }

        float fringe = b.fringe * activity;
        float[] lowEdge = mix(GREEN, PINK, fringe);
        float[] core = b.diffuse ? GREEN : mix(GREEN, WHITE, 0.3f * activity);

        for (int i = 0; i < segs; i++) {
            int j = i + 1;
            if (alpha[i] < 0.002f && alpha[j] < 0.002f) continue;

            if (!b.diffuse) {
                // Soft pink/green fringe hanging below the sharp lower edge
                quad(sink,
                        cx[i], base[i] - FRINGE_DEPTH, cz[i], lowEdge, 0,
                        cx[j], base[j] - FRINGE_DEPTH, cz[j], lowEdge, 0,
                        cx[j], base[j], cz[j], lowEdge, alpha[j] * profA[0],
                        cx[i], base[i], cz[i], lowEdge, alpha[i] * profA[0]);
            }

            for (int k = 0; k + 1 < rows; k++) {
                float[] c0 = rowColor(b, k, lowEdge, core);
                float[] c1 = rowColor(b, k + 1, lowEdge, core);
                float y0i = base[i] + profV[k] * height[i], y1i = base[i] + profV[k + 1] * height[i];
                float y0j = base[j] + profV[k] * height[j], y1j = base[j] + profV[k + 1] * height[j];
                float a0i = alpha[i] * rowAlpha(b, profV[k], profA[k], ray[i]);
                float a1i = alpha[i] * rowAlpha(b, profV[k + 1], profA[k + 1], ray[i]);
                float a0j = alpha[j] * rowAlpha(b, profV[k], profA[k], ray[j]);
                float a1j = alpha[j] * rowAlpha(b, profV[k + 1], profA[k + 1], ray[j]);
                quad(sink,
                        cx[i], y0i, cz[i], c0, a0i,
                        cx[j], y0j, cz[j], c0, a0j,
                        cx[j], y1j, cz[j], c1, a1j,
                        cx[i], y1i, cz[i], c1, a1i);
            }
        }
    }

    /** Rays stand out more toward the top, where the curtain breaks up into streaks. */
    private static float rowAlpha(Band b, float v, float a, float ray) {
        if (b.diffuse) return a;
        return a * (1.0f - 0.7f * b.rayStrength * v * (1.0f - ray));
    }

    private static float[] rowColor(Band b, int k, float[] lowEdge, float[] core) {
        if (b.diffuse) return b.top;
        return switch (k) {
            case 0 -> lowEdge;
            case 1 -> core;
            case 2 -> GREEN;
            case 3 -> mix(GREEN, TEAL, 0.6f);
            default -> b.top;
        };
    }

    private static void quad(Sink s,
                             float x0, float y0, float z0, float[] c0, float a0,
                             float x1, float y1, float z1, float[] c1, float a1,
                             float x2, float y2, float z2, float[] c2, float a2,
                             float x3, float y3, float z3, float[] c3, float a3) {
        vertex(s, x0, y0, z0, c0, a0);
        vertex(s, x1, y1, z1, c1, a1);
        vertex(s, x2, y2, z2, c2, a2);
        vertex(s, x0, y0, z0, c0, a0);
        vertex(s, x2, y2, z2, c2, a2);
        vertex(s, x3, y3, z3, c3, a3);
    }

    private static void vertex(Sink s, float x, float y, float z, float[] c, float a) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len > MAX_DIST) {
            float k = MAX_DIST / len;
            x *= k;
            y *= k;
            z *= k;
        }
        s.vertex(x, y, z, c[0], c[1], c[2], Math.min(a, 0.8f));
    }

    // ---- small math helpers ----

    private static int mixDay(long day) {
        return (int) (day ^ (day >>> 32)) * 0x9E3779B1;
    }

    private static float hash(int i, int seed) {
        int h = i * 0x27D4EB2D ^ seed * 0x165667B1;
        h = (h ^ (h >>> 15)) * 0x85EBCA6B;
        h = (h ^ (h >>> 13)) * 0xC2B2AE35;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / 16777215.0f;
    }

    /** Smooth 1D value noise, 0..1. */
    private static float noise(float x, int seed) {
        int i = (int) Math.floor(x);
        float f = x - i;
        return lerp(f * f * (3 - 2 * f), hash(i, seed), hash(i + 1, seed));
    }

    /** Value noise with flat steps between cells: crisp, slightly blocky rays. */
    private static float bandNoise(float x, int seed) {
        int i = (int) Math.floor(x);
        float f = clamp01((x - i - 0.5f) * 2.2f + 0.5f);
        return lerp(f * f * (3 - 2 * f), hash(i, seed), hash(i + 1, seed));
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[] {lerp(t, a[0], b[0]), lerp(t, a[1], b[1]), lerp(t, a[2], b[2])};
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    private static float clamp01(float x) {
        return x < 0 ? 0 : (x > 1 ? 1 : x);
    }

    private static float smooth(float x) {
        x = clamp01(x);
        return x * x * (3 - 2 * x);
    }

    private static float smoothstep(float e0, float e1, float x) {
        return smooth((x - e0) / (e1 - e0));
    }
}

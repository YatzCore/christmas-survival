package com.christmassurvival.client;

/**
 * Santa's sleigh and four reindeer as small pixel-art sprites flying across the sky dome.
 * Uses no Minecraft classes, so it can be previewed outside the game.
 *
 * <p>At night the sprites are lit like everything else under the moon (dark, slightly blue), so they
 * read as a silhouette against the sky instead of glowing. Only Rudolph's nose and the stardust trail
 * give off their own light.
 */
public final class SleighGeometry {
    private SleighGeometry() {}

    /** Time-of-day tick when Santa's single nightly flyover begins (deep starry night just before midnight). */
    public static final int PASS_START_TICK = 16_800;
    /** Ticks for one pass across the sky (80 seconds -> ends at 18,400, strictly once per night). */
    public static final int PASS_TICKS = 1_600;
    private static final float DIST = 78.0f;
    private static final float PX = 0.24f;

    // Facing right (+forward). Row 0 is the top.
    private static final String[] SLEIGH = {
            "......WRR.......",
            "......RRRR......",
            "......WWWW......",
            ".SS...FFFF......",
            "SSSS..WWWW......",
            "SSSS.RRRRRR...GG",
            "CCCCCCCCCCCCCCG.",
            "CGGGGGGGGGGGGCG.",
            ".CCCCCCCCCCCCC..",
            "..K.........K..G",
            "GGGGGGGGGGGGGGG.",
    };
    private static final String[] DEER_STRETCH = {
            "........A.A.",
            "........AAA.",
            ".........BBN",
            "........BBB.",
            ".W.....BB...",
            "..BBBBBBB...",
            "..BBBHHBB...",
            ".DD.....DD..",
            "D.........D.",
    };
    private static final String[] DEER_TUCK = {
            "........A.A.",
            "........AAA.",
            ".........BBN",
            "........BBB.",
            ".W.....BB...",
            "..BBBBBBB...",
            "..BBBHHBB...",
            "...DD..DD...",
            "....D..D....",
    };

    public static boolean isWithinNightPass(long dayTime) {
        long tod = Math.floorMod(dayTime, 24_000L);
        return tod >= PASS_START_TICK && tod < PASS_START_TICK + PASS_TICKS;
    }

    /** Progress [0..1] during the single nightly flyover window, or -1 outside the window. */
    public static float nightPassProgress(long dayTime, float partialTick) {
        long tod = Math.floorMod(dayTime, 24_000L);
        if (tod < PASS_START_TICK || tod >= PASS_START_TICK + PASS_TICKS) return -1f;
        return Math.max(0f, Math.min(1f, (tod - PASS_START_TICK + partialTick) / (float) PASS_TICKS));
    }

    public static float passProgress(float ticks) {
        return (ticks % PASS_TICKS) / PASS_TICKS;
    }

    /** 0 at the ends of a pass, 1 in the middle part: the sleigh fades in and out instead of popping. */
    public static float passFade(float ticks) {
        return passFadeAtProgress(passProgress(ticks));
    }

    public static float passFadeAtProgress(float c) {
        if (c < 0f || c > 1f) return 0f;
        return smoothstep(0.0f, 0.08f, c) * smoothstep(0.0f, 0.08f, 1.0f - c);
    }

    /** Unit direction from the camera to the sleigh. -Z is north, +Y is up. */
    public static float[] direction(float ticks) {
        return directionAtProgress(passProgress(ticks));
    }

    public static float[] directionAtProgress(float c) {
        float az = lerp(c, -1.15f, 1.15f);
        float elev = 0.48f + 0.10f * (float) Math.sin(c * Math.PI);
        return new float[] {
                (float) (Math.sin(az) * Math.cos(elev)),
                (float) Math.sin(elev),
                (float) (-Math.cos(az) * Math.cos(elev))
        };
    }

    /** Unit tangent flight direction along the sky arc at progress {@code c} in [0..1]. */
    public static float[] forwardAtProgress(float c) {
        float c0 = Math.max(0f, c - 0.005f);
        float c1 = Math.min(1f, c + 0.005f);
        float[] p0 = directionAtProgress(c0);
        float[] p1 = directionAtProgress(c1);
        return normalize(p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]);
    }

    /**
     * @param ticks    game time in ticks (with partial tick)
     * @param vis      overall visibility 0..1 (weather)
     * @param daylight 0 at full night, 1 in daylight
     */
    public static void build(AuroraGeometry.Sink sink, float ticks, float vis, float daylight) {
        float alpha = vis * passFade(ticks);
        if (alpha < 0.01f) return;

        float c = passProgress(ticks);
        float az = lerp(c, -1.15f, 1.15f);
        float[] dir = direction(ticks);
        float cx = dir[0] * DIST, cy = dir[1] * DIST, cz = dir[2] * DIST;

        // Local basis on the sky: fwd = flight direction, up = sky-up as seen from below
        float[] fwd = normalize((float) Math.cos(az), 0.04f * (float) Math.cos(c * Math.PI), (float) Math.sin(az));
        float[] up = normalize(
                fwd[1] * -dir[2] - fwd[2] * -dir[1],
                fwd[2] * -dir[0] - fwd[0] * -dir[2],
                fwd[0] * -dir[1] - fwd[1] * -dir[0]);
        if (up[1] < 0) {
            up[0] = -up[0];
            up[1] = -up[1];
            up[2] = -up[2];
        }
        Frame f = new Frame(sink, cx, cy, cz, fwd, up);

        // Moonlight: dark and slightly blue at night, true colours by day
        float light = 0.42f + 0.58f * daylight;
        float night = 1.0f - daylight;
        float[] tint = {light * (1.0f - 0.15f * night), light * (1.0f - 0.08f * night), light * (1.0f + 0.10f * night)};

        // 1. Faint stardust trail (gives off its own light, so it isn't darkened)
        for (int s = 0; s < 16; s++) {
            float tx = -2.3f - s * 0.55f;
            float ty = -0.9f + (float) Math.sin(ticks * 0.18f + s * 0.9f) * 0.35f - s * 0.03f;
            float twinkle = 0.5f + 0.5f * (float) Math.sin(ticks * 0.45f + s * 2.3f);
            float fade = 1.0f - s / 16.0f;
            float size = 0.09f + 0.11f * twinkle * fade;
            f.rect(tx, ty, size, size, 1.0f, 0.90f, 0.60f, alpha * 0.55f * fade * twinkle);
        }

        // 2. Reins from the sleigh to the lead reindeer
        float sleighBottom = -1.32f;
        float deerBottom = -0.50f;
        float deerStart = 2.90f, deerStep = 3.35f;
        float reinEnd = deerStart + 3 * deerStep + 6 * PX;
        f.rect((1.7f + reinEnd) * 0.5f, 0.05f, reinEnd - 1.7f, 0.07f, 0.55f * tint[0], 0.42f * tint[1], 0.20f * tint[2], alpha);

        // 3. Four galloping reindeer, Rudolph in front
        for (int r = 0; r < 4; r++) {
            float phase = ticks * 0.32f + r * 1.15f;
            float bob = (float) Math.sin(phase) * 0.14f;
            String[] sprite = Math.sin(phase) > 0 ? DEER_STRETCH : DEER_TUCK;
            float left = deerStart + r * deerStep;
            boolean rudolph = r == 3;
            sprite(f, sprite, left, deerBottom + bob, tint, alpha, rudolph);

            if (rudolph) {
                float pulse = (0.75f + 0.25f * (float) Math.sin(ticks * 0.4f)) * (0.3f + 0.7f * night);
                float nx = left + 11.5f * PX;
                float ny = deerBottom + bob + (9 - 1 - 2 + 0.5f) * PX;
                f.rect(nx, ny, 1.1f, 1.1f, 1.0f, 0.15f, 0.12f, alpha * 0.16f * pulse);
                f.rect(nx, ny, 0.55f, 0.55f, 1.0f, 0.22f, 0.18f, alpha * 0.35f * pulse);
            }
        }

        // 4. The sleigh with Santa and his sack
        sprite(f, SLEIGH, -SLEIGH[0].length() * PX * 0.5f, sleighBottom, tint, alpha, false);
    }

    private static void sprite(Frame f, String[] rows, float left, float bottom, float[] tint, float alpha, boolean rudolph) {
        int h = rows.length;
        for (int row = 0; row < h; row++) {
            String line = rows[row];
            float y = bottom + (h - 1 - row + 0.5f) * PX;
            int col = 0;
            while (col < line.length()) {
                char ch = line.charAt(col);
                if (ch == '.') {
                    col++;
                    continue;
                }
                int end = col;
                while (end < line.length() && line.charAt(end) == ch) end++;
                float x0 = left + col * PX, x1 = left + end * PX;
                if (ch == 'N' && rudolph) {
                    f.rect((x0 + x1) * 0.5f, y, x1 - x0, PX, 1.0f, 0.20f, 0.16f, alpha);
                } else {
                    float[] c = color(ch);
                    f.rect((x0 + x1) * 0.5f, y, x1 - x0, PX, c[0] * tint[0], c[1] * tint[1], c[2] * tint[2], alpha);
                }
                col = end;
            }
        }
    }

    private static float[] color(char ch) {
        return switch (ch) {
            case 'A' -> new float[] {0.66f, 0.54f, 0.38f}; // antlers
            case 'B' -> new float[] {0.46f, 0.29f, 0.17f}; // reindeer body
            case 'D' -> new float[] {0.30f, 0.19f, 0.11f}; // legs
            case 'W' -> new float[] {0.93f, 0.93f, 0.92f}; // fur trim, beard, tails
            case 'N' -> new float[] {0.10f, 0.07f, 0.07f}; // nose
            case 'H' -> new float[] {0.75f, 0.16f, 0.14f}; // harness
            case 'R' -> new float[] {0.78f, 0.11f, 0.13f}; // Santa's coat and hat
            case 'F' -> new float[] {0.96f, 0.78f, 0.64f}; // face
            case 'S' -> new float[] {0.52f, 0.36f, 0.20f}; // gift sack
            case 'C' -> new float[] {0.58f, 0.08f, 0.11f}; // sleigh body
            case 'G' -> new float[] {0.88f, 0.68f, 0.24f}; // gold trim and runners
            case 'K' -> new float[] {0.18f, 0.12f, 0.09f}; // struts
            default -> new float[] {1.0f, 0.0f, 1.0f};
        };
    }

    /** A flat patch of sky centred on the sleigh, with local x along the flight and y up. */
    private record Frame(AuroraGeometry.Sink sink, float cx, float cy, float cz, float[] fwd, float[] up) {
        void rect(float lx, float ly, float w, float h, float r, float g, float b, float a) {
            float hw = w * 0.5f, hh = h * 0.5f;
            float[] p0 = point(lx - hw, ly - hh), p1 = point(lx + hw, ly - hh);
            float[] p2 = point(lx + hw, ly + hh), p3 = point(lx - hw, ly + hh);
            r = Math.min(r, 1.0f);
            g = Math.min(g, 1.0f);
            b = Math.min(b, 1.0f);
            sink.vertex(p0[0], p0[1], p0[2], r, g, b, a);
            sink.vertex(p1[0], p1[1], p1[2], r, g, b, a);
            sink.vertex(p2[0], p2[1], p2[2], r, g, b, a);
            sink.vertex(p0[0], p0[1], p0[2], r, g, b, a);
            sink.vertex(p2[0], p2[1], p2[2], r, g, b, a);
            sink.vertex(p3[0], p3[1], p3[2], r, g, b, a);
        }

        private float[] point(float lx, float ly) {
            return new float[] {
                    cx + fwd[0] * lx + up[0] * ly,
                    cy + fwd[1] * lx + up[1] * ly,
                    cz + fwd[2] * lx + up[2] * ly
            };
        }
    }

    private static float[] normalize(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        return new float[] {x / len, y / len, z / len};
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    private static float smoothstep(float e0, float e1, float x) {
        float t = Math.max(0.0f, Math.min(1.0f, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }
}

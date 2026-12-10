package com.christmassurvival.thermal;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * Frost ferns grown over a whole window at once, so connected glass freezes as one pane. Each pixel gets the "time"
 * (frost amount 0..1) at which the frost reaches it: big fronds from the window's bottom corners first, then fronds
 * along its bottom edge and up its sides, a few hanging from the top, and a haze that thickens from the edges inward.
 * {@link #argb} turns that into the picture for any frost amount, so the ferns visibly grow as it gets colder.
 * Pure (no game classes), so it is unit-tested and previewed offline.
 */
public final class FrostPattern {
    /** Pixels per block. */
    public static final int PX = 32;
    private static final float NONE = 9f;

    public final int width, height;
    private final boolean[] inside;
    private final float[] fern;
    private final float[] haze;

    private FrostPattern(int width, int height) {
        this.width = width;
        this.height = height;
        this.inside = new boolean[width * height];
        this.fern = new float[width * height];
        this.haze = new float[width * height];
        java.util.Arrays.fill(fern, NONE);
        java.util.Arrays.fill(haze, NONE);
    }

    /**
     * Grows the pattern for a window made of {@code cells[col][row]} (row 0 at the bottom, col 0 on the left as seen
     * from the frosty side).
     */
    public static FrostPattern grow(boolean[][] cells, long seed) {
        int cols = cells.length, rows = cells[0].length;
        FrostPattern p = new FrostPattern(cols * PX, rows * PX);
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (!cells[c][r]) continue;
                int x0 = c * PX, y0 = (rows - 1 - r) * PX;
                for (int y = 0; y < PX; y++) for (int x = 0; x < PX; x++) p.inside[(y0 + y) * p.width + x0 + x] = true;
            }
        }
        Random rng = new Random(seed);
        // Scale: a fern reaching the middle of the window's narrow side arrives at about full frost
        int minSide = Math.min(minRun(cells, true), minRun(cells, false)) * PX;
        float reach = 16f + 0.5f * minSide;
        float dt = 0.9f / reach;
        float up = (float) (-Math.PI / 2);
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (!cells[c][r]) continue;
                boolean below = r > 0 && cells[c][r - 1], above = r + 1 < rows && cells[c][r + 1];
                boolean left = c > 0 && cells[c - 1][r], right = c + 1 < cols && cells[c + 1][r];
                float x0 = c * PX, yBottom = (rows - r) * PX - 0.5f, yTop = (rows - 1 - r) * PX + 0.5f;
                int heightAbove = heightAboveBottom(cells, c, r) * PX;
                if (!below) {
                    // Bottom edge: the window's corners get the biggest fronds, the rest of the sill a few smaller ones
                    if (!left) p.fern(rng, x0 + 0.5f, yBottom, up + 0.7f, reach * 0.95f, 0f, 3, dt, true);
                    if (!right) p.fern(rng, x0 + PX - 0.5f, yBottom, up - 0.7f, reach * 0.95f, 0f, 3, dt, true);
                    for (int k = 0; k < 2; k++) {
                        float x = x0 + PX * (k == 0 ? 0.33f : 0.68f) + rng.nextFloat() * 3f - 1.5f;
                        p.fern(rng, x, yBottom, up + (rng.nextFloat() - 0.5f) * 0.6f, reach * (0.5f + rng.nextFloat() * 0.15f),
                                0.2f, 2, dt, false);
                    }
                }
                for (int k = 0; k < 2; k++) {
                    float y = yBottom - PX * (k == 0 ? 0.25f : 0.72f) + rng.nextFloat() * 4f - 2f;
                    float late = 0.12f + (heightAbove + (yBottom - y)) * dt * 0.35f;
                    if (!left) p.fern(rng, x0 + 0.5f, y, -0.1f - rng.nextFloat() * 0.45f, reach * (0.45f + rng.nextFloat() * 0.15f), late, 2, dt, false);
                    if (!right) p.fern(rng, x0 + PX - 0.5f, y, (float) Math.PI + 0.1f + rng.nextFloat() * 0.45f, reach * (0.45f + rng.nextFloat() * 0.15f), late, 2, dt, false);
                }
                if (!above) {
                    float x = x0 + PX * 0.5f + rng.nextFloat() * 8f - 4f;
                    p.fern(rng, x, yTop, (float) (Math.PI / 2) + (rng.nextFloat() - 0.5f) * 0.8f, reach * 0.3f, 0.55f, 1, dt, false);
                }
            }
        }
        p.growHaze(minSide);
        return p;
    }

    /** The shortest run of window cells across ({@code horizontal}) or up, so ferns scale with the narrow side. */
    private static int minRun(boolean[][] cells, boolean horizontal) {
        int cols = cells.length, rows = cells[0].length, best = Integer.MAX_VALUE;
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (!cells[c][r]) continue;
                boolean start = horizontal ? (c == 0 || !cells[c - 1][r]) : (r == 0 || !cells[c][r - 1]);
                if (!start) continue;
                int n = 0;
                while (horizontal ? (c + n < cols && cells[c + n][r]) : (r + n < rows && cells[c][r + n])) n++;
                best = Math.min(best, n);
            }
        }
        return best == Integer.MAX_VALUE ? 1 : best;
    }

    private static int heightAboveBottom(boolean[][] cells, int c, int r) {
        int n = 0;
        while (r - n - 1 >= 0 && cells[c][r - n - 1]) n++;
        return n;
    }

    private void plot(float x, float y, float t) {
        int xi = Math.round(x), yi = Math.round(y);
        if (xi < 0 || yi < 0 || xi >= width || yi >= height) return;
        int i = yi * width + xi;
        if (inside[i] && t < fern[i]) fern[i] = t;
    }

    /** A frond: a gently curving stem with alternating side branches that carry their own twigs. */
    private void fern(Random rng, float x, float y, float angle, float length, float t0, int depth, float dt, boolean thick) {
        float bend = (rng.nextFloat() - 0.5f) * 0.07f;
        int gap = depth >= 2 ? 3 : 2;
        for (int i = 0; i < (int) length; i++) {
            plot(x, y, t0);
            if (thick && i < length * 0.35f) plot(x + (float) Math.sin(angle), y - (float) Math.cos(angle), t0 + 0.01f);
            if (depth > 0 && i >= 2 && i % gap == 0 && i < length - 2) {
                int side = (i / gap) % 2 == 0 ? 1 : -1;
                fern(rng, x, y, angle + side * (0.7f + rng.nextFloat() * 0.3f), (length - i) * (0.45f + rng.nextFloat() * 0.2f),
                        t0 + 0.03f, depth - 1, dt, false);
            }
            x += (float) Math.cos(angle);
            y += (float) Math.sin(angle);
            angle += bend;
            t0 += dt;
        }
    }

    /** Haze time: grows with the distance from the window's edge (a breadth-first distance over the window's pixels). */
    private void growHaze(int minSide) {
        int[] dist = new int[width * height];
        java.util.Arrays.fill(dist, Integer.MAX_VALUE);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                if (!inside[i]) continue;
                boolean edge = x == 0 || y == 0 || x == width - 1 || y == height - 1
                        || !inside[i - 1] || !inside[i + 1] || !inside[i - width] || !inside[i + width];
                if (edge) {
                    dist[i] = 0;
                    queue.add(i);
                }
            }
        }
        while (!queue.isEmpty()) {
            int i = queue.poll();
            int x = i % width, y = i / width;
            int[] next = {x > 0 ? i - 1 : -1, x < width - 1 ? i + 1 : -1, y > 0 ? i - width : -1, y < height - 1 ? i + width : -1};
            for (int n : next) {
                if (n < 0 || !inside[n] || dist[n] <= dist[i] + 1) continue;
                dist[n] = dist[i] + 1;
                queue.add(n);
            }
        }
        float half = Math.max(8f, minSide * 0.5f);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                if (!inside[i]) continue;
                float wobble = (float) (Math.sin(x * 0.21 + y * 0.13) * 0.06 + Math.sin(x * 0.08 - y * 0.19) * 0.05);
                // A little later toward the top: frost gathers low on a window
                float low = 0.12f * (1f - (float) y / Math.max(1, height - 1));
                haze[i] = 0.3f + 0.72f * Math.min(1f, dist[i] / half) + wobble + low * 0.5f;
            }
        }
    }

    /**
     * The pixel at {@code amount} of frost, as ARGB (0 where it is still clear). {@code holeMask} 0..1 fades it for a
     * breathed peephole.
     */
    public int argb(int x, int y, float amount, float holeMask) {
        int i = y * width + x;
        if (!inside[i] || amount <= 0f) return 0;
        int a = 0, rgb = 0xFFFFFF;
        float h = haze[i];
        if (h <= amount) {
            a = (int) (45 + 65 * Math.min(1f, (amount - h) / 0.4f));
            rgb = 0xD6E8F6;
        }
        float t = fern[i];
        if (t <= amount) {
            a = 235;
            rgb = 0xF2FAFF;
        } else if (t <= amount + 0.05f) {
            a = Math.max(a, 140);
            rgb = 0xE2F0FC;
        }
        a = Math.round(a * Math.max(0f, Math.min(1f, holeMask)));
        return a == 0 ? 0 : (a << 24) | rgb;
    }

    public boolean inside(int x, int y) {
        return inside[y * width + x];
    }
}

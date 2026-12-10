package com.christmassurvival.season;

/** Pure freeze / thicken / retreat rules for lake ice. No Minecraft world types. */
public final class IceField {
    public static final float T_FREEZE_BASE = 12f;
    public static final float T_DEPTH = 14f;
    public static final float T_FLOW = 120f;
    public static final float T_THICK = 7f;
    public static final float RETREAT_HYST = 0.8f;
    public static final int MAX_DEPTH_SCAN = 8;
    public static final int MAX_PASSES = 16;

    public enum Stage { WATER, THIN, LAKE }

    private IceField() {}

    public static float freezeThreshold(int waterDepth, boolean flowing) {
        int d = Math.max(0, Math.min(waterDepth, MAX_DEPTH_SCAN) - 1);
        return T_FREEZE_BASE + d * T_DEPTH + (flowing ? T_FLOW : 0f);
    }

    public static float insulation(int snowLayersOnTop) {
        return 1f / (1f + 0.12f * snowLayersOnTop);
    }

    public static Stage targetStage(float localCold, int waterDepth, boolean flowing, int snowLayersOnTop) {
        float thr = freezeThreshold(waterDepth, flowing);
        if (localCold < thr) {
            return Stage.WATER;
        }
        if (Math.sqrt((localCold - thr) * insulation(snowLayersOnTop)) >= T_THICK) {
            return Stage.LAKE;
        }
        return Stage.THIN;
    }

    public static Stage nextStage(Stage current, Stage target, boolean touchesShoreOrIce,
                                  boolean seasonOn, boolean warmBiome) {
        int c = current.ordinal();
        int t = target.ordinal();
        if (t > c) {
            if (current == Stage.WATER && !touchesShoreOrIce) {
                return current;
            }
            return Stage.values()[c + 1];
        }
        if (t < c && !seasonOn && warmBiome && touchesShoreOrIce) {
            return Stage.values()[c - 1];
        }
        return current;
    }

    /** True if a cell can grow now: its target is a higher stage and, for open water, it touches shore or ice. */
    public static boolean canAdvance(Stage current, Stage target, boolean touchesShoreOrIce) {
        return nextStage(current, target, touchesShoreOrIce, true, false) != current;
    }

    /**
     * Field stage of a Thin Ice block with {@code cracks}: intact Thin Ice is THIN; cracked Thin Ice is left
     * alone by growth (null) but retreats like THIN after the season ({@code retreat}), so it never lingers.
     */
    public static Stage thinIceStage(int cracks, boolean retreat) {
        return (cracks == 0 || retreat) ? Stage.THIN : null;
    }

    /** Vanilla IceBlock melts when block light exceeds this minus the ice's own light block. */
    public static final int VANILLA_ICE_MELT_LIGHT = 11;

    /**
     * Highest stage lit water may reach: Lake Ice (a vanilla IceBlock) melts by vanilla random ticks when
     * {@code blockLight > 11 - iceLightBlock}, so such water stops at Thin Ice, which never melts in season.
     */
    public static Stage maxStageForLight(int blockLight, int iceLightBlock) {
        return blockLight > VANILLA_ICE_MELT_LIGHT - iceLightBlock ? Stage.THIN : Stage.LAKE;
    }

    /** {@code target} lowered to at most {@code max}. */
    public static Stage cap(Stage target, Stage max) {
        return target.ordinal() > max.ordinal() ? max : target;
    }

    public static boolean retreatTarget(float localCold, int waterDepth, boolean flowing) {
        return localCold < freezeThreshold(waterDepth, flowing) * RETREAT_HYST;
    }

    public static int settleGrid(Stage[] grid, float[] localCold, int[] depth, boolean[] flowing,
                                 boolean[] shoreSource, int w, int h) {
        return settleGrid(grid, localCold, depth, flowing, shoreSource, new int[w * h], w, h);
    }

    /** As above, with per-cell snow layers lying on top (insulation), so catch-up uses the live inputs. */
    public static int settleGrid(Stage[] grid, float[] localCold, int[] depth, boolean[] flowing,
                                 boolean[] shoreSource, int[] snowOnTop, int w, int h) {
        return settleGrid(grid, localCold, depth, flowing, shoreSource, snowOnTop, Stage.LAKE, w, h);
    }

    /** As above, with every cell's target capped at {@code maxStage} (e.g. THIN for a freeze-only pass). */
    public static int settleGrid(Stage[] grid, float[] localCold, int[] depth, boolean[] flowing,
                                 boolean[] shoreSource, int[] snowOnTop, Stage maxStage, int w, int h) {
        Stage[] caps = new Stage[w * h];
        java.util.Arrays.fill(caps, maxStage);
        return settleGrid(grid, localCold, depth, flowing, shoreSource, snowOnTop, caps, w, h);
    }

    /** As above, with each cell's target capped at its own {@code cellMax} (e.g. THIN for lit water). */
    public static int settleGrid(Stage[] grid, float[] localCold, int[] depth, boolean[] flowing,
                                 boolean[] shoreSource, int[] snowOnTop, Stage[] cellMax, int w, int h) {
        int passes = 0;
        while (passes < MAX_PASSES) {
            passes++;
            boolean changed = false;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    Stage t = cap(targetStage(localCold[i], depth[i], flowing[i], snowOnTop[i]), cellMax[i]);
                    Stage n = nextStage(grid[i], t, gridTouches(grid, shoreSource, x, y, w, h), true, false);
                    if (n != grid[i]) {
                        grid[i] = n;
                        changed = true;
                    }
                }
            }
            if (!changed) {
                break;
            }
        }
        return passes;
    }

    /** True if any cell of the grid could still grow now (same inputs as {@link #settleGrid}). */
    public static boolean anyCanAdvance(Stage[] grid, float[] localCold, int[] depth, boolean[] flowing,
                                        boolean[] shoreSource, int[] snowOnTop, int w, int h) {
        Stage[] caps = new Stage[w * h];
        java.util.Arrays.fill(caps, Stage.LAKE);
        return anyCanAdvance(grid, localCold, depth, flowing, shoreSource, snowOnTop, caps, w, h);
    }

    /** As above, judged against each cell's capped target, so a capped cell at its cap is not pending. */
    public static boolean anyCanAdvance(Stage[] grid, float[] localCold, int[] depth, boolean[] flowing,
                                        boolean[] shoreSource, int[] snowOnTop, Stage[] cellMax, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                Stage t = cap(targetStage(localCold[i], depth[i], flowing[i], snowOnTop[i]), cellMax[i]);
                if (canAdvance(grid[i], t,
                        gridTouches(grid, shoreSource, x, y, w, h))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean gridTouches(Stage[] grid, boolean[] shoreSource, int x, int y, int w, int h) {
        int i = y * w + x;
        return shoreSource[i]
                || (x > 0 && grid[i - 1] != Stage.WATER)
                || (x < w - 1 && grid[i + 1] != Stage.WATER)
                || (y > 0 && grid[i - w] != Stage.WATER)
                || (y < h - 1 && grid[i + w] != Stage.WATER);
    }
}

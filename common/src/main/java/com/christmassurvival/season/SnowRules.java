package com.christmassurvival.season;

/** Pure tuning rules for the world-wide snow scheduler. */
public final class SnowRules {
    /** Every in-view column is visited about once per this many ticks (~27 s). */
    public static final int CYCLE_TICKS = 550;
    /** Columns processed per chunk visit (batches writes into few chunk sections per tick). */
    public static final int COLUMNS_PER_VISIT = 16;
    public static final int MAX_COLUMNS_PER_TICK = 250;
    /** Time budget per tick for bringing freshly sent chunks up to date. */
    public static final long PRESEND_BUDGET_NANOS = 3_000_000L;

    private SnowRules() {}

    /** One layer toward the target per visit, or straight there when the column is 3+ layers behind. Never removes. */
    public static int nextLayersToward(int current, int target) {
        if (current >= target) return current;
        if (target - current >= 3) return target;
        return current + 1;
    }

    /** Mirror of {@link #nextLayersToward} for settling: one layer down per visit, or straight down when 3+ above. Never adds. */
    public static int nextLayersDown(int current, int desired) {
        if (current <= desired) return current;
        if (current - desired >= 3) return desired;
        return current - 1;
    }

    /** Natural (sunny-day) settling wears snow down one layer per visit; a depth-command settle jumps when 3+ too deep. */
    public static int settleStep(int current, int desired, boolean fast) {
        if (fast) return nextLayersDown(current, desired);
        return current > desired ? current - 1 : current;
    }

    /**
     * Layers a snow block should settle to, given the (banking-aware) target height for its column.
     * An upper drift block on an 8-layer base keeps {@code target - 8}; a base block keeps 1..8.
     */
    public static int settleDesired(int target, boolean stackedOnSnow) {
        if (stackedOnSnow) return Math.max(0, Math.min(7, target - 8));
        return Math.max(1, Math.min(8, target));
    }

    /** Epoch to stamp when a chunk finishes a full 256-column cycle. */
    public static int epochAfterCycle(SnowMode mode, boolean latch, int chunkEpoch, int startEpoch, int targetEpoch) {
        return switch (mode) {
            case GROW -> startEpoch;
            case THAW -> Math.max(0, chunkEpoch - 6);
            case SETTLE -> {
                if (chunkEpoch <= targetEpoch) yield chunkEpoch;
                yield latch ? targetEpoch : Math.max(targetEpoch, chunkEpoch - 4);
            }
            case IDLE -> chunkEpoch;
        };
    }

    /** Block-light level at or above which snow isn't placed and water doesn't freeze; one rule for live visits and catch-up. */
    public static int lightCutoff(WinterWeatherPhase phase, float worldDepth) {
        return (phase == WinterWeatherPhase.BLIZZARD || worldDepth >= 2.35f) ? 14 : 10;
    }

    /**
     * Snow-epoch revision offset. Bumped from 100 (noise blanket) to 150 (wind-shaped snow field) so every
     * chunk re-evaluates once toward the field; 150 + 45 fits an unsigned byte and stays below the ice wake.
     */
    public static final int SNOW_EPOCH_BASE = 150;
    /** Highest depth step of a snow epoch (depth 4.5 and up). */
    public static final int MAX_DEPTH_EPOCH = 45;

    /** Target snow epoch for a world snow depth: 0 for no snow, else the revision base plus the depth in tenths. */
    public static int targetSnowEpoch(float worldSnowDepth) {
        int depthEpoch = Math.max(0, Math.min(MAX_DEPTH_EPOCH, Math.round(worldSnowDepth * 10.0f)));
        return depthEpoch == 0 ? 0 : SNOW_EPOCH_BASE + depthEpoch;
    }

    /**
     * True for a chunk snow epoch stamped by an older revision (legacy 1..45 or the noise blanket's 101..145):
     * its snow follows the old blanket, so catch-up first settles it down to the field, then grows.
     */
    public static boolean isOldSnowRevision(int chunkEpoch) {
        return chunkEpoch != 0 && chunkEpoch < SNOW_EPOCH_BASE;
    }

    /**
     * Speckle fallback on a GROW visit: a column at least one layer below its target is raised (by the usual
     * +1 rule) when a 4-neighbour already lies at or above this column's target.
     */
    public static boolean raiseTowardNeighbour(int currentLayers, int targetLayers, int maxNeighbourLayers) {
        return currentLayers < targetLayers && maxNeighbourLayers >= targetLayers;
    }

    /**
     * A chunk with no precipitation anywhere is skipped by a visit: in season nothing there snows or freezes;
     * after it, there is nothing to thaw unless engine ice may still retreat ({@code iceWork}).
     */
    public static boolean skipDryChunk(boolean allDry, boolean seasonOn, boolean iceWork) {
        return allDry && (seasonOn || !iceWork);
    }

    /** Smallest ice-epoch gap that triggers an ice catch-up on chunk send; live visits close smaller gaps. */
    public static final int ICE_CATCH_UP_GAP = 4;

    /**
     * Whether a chunk being sent needs an ice catch-up: it was never settled (0), was woken by a
     * neighbour's front, or lags the climate by a real step. Small drift is left to live visits.
     */
    public static boolean iceCatchUpOnSend(int chunkIceEpoch, int targetIceEpoch) {
        if (chunkIceEpoch == targetIceEpoch) return false;
        return chunkIceEpoch == 0 || chunkIceEpoch == ICE_EPOCH_WAKE
                || Math.abs(chunkIceEpoch - targetIceEpoch) >= ICE_CATCH_UP_GAP;
    }

    /**
     * Season off: whether engine ice at this climate offset is still due to retreat, i.e. it can now,
     * or the bands it reads (the band at or below its offset) average above 0 C with the season off and
     * so lose their cold over time. Ice that never can (e.g. high up) must not keep its chunk visited.
     */
    public static boolean canEventuallyRetreat(boolean retreatNow, float offsetC) {
        if (retreatNow) return true;
        float lower = ColdClimate.BAND_OFFSETS[0];
        if (offsetC < lower) return false;
        for (float o : ColdClimate.BAND_OFFSETS) {
            if (o <= offsetC) lower = o;
        }
        return ColdClimate.phaseBaseC(WinterWeatherPhase.CLEAR, false) + lower > 0f;
    }

    /** Ice epoch meaning "ice work pending": above every real target (at most 201), so the chunk is always behind. */
    public static final int ICE_EPOCH_WAKE = 255;

    /**
     * Chunk offsets {dx, dz} to wake when an ice cell at local (lx, lz) changes on the chunk's edge,
     * so a front reaching a sleeping neighbour keeps creeping. Empty for interior cells.
     */
    public static int[][] edgeWakeOffsets(int lx, int lz) {
        int[][] out = new int[2][];
        int n = 0;
        if (lx == 0) out[n++] = new int[]{-1, 0};
        else if (lx == 15) out[n++] = new int[]{1, 0};
        if (lz == 0) out[n++] = new int[]{0, -1};
        else if (lz == 15) out[n++] = new int[]{0, 1};
        return java.util.Arrays.copyOf(out, n);
    }

    /**
     * Ice epoch to stamp when a chunk finishes a full 256-column cycle (or an ice catch-up).
     * Season on: if any surface-water cell could still advance during the cycle, the chunk is left
     * behind ({@link #ICE_EPOCH_WAKE}) so visits continue; otherwise it stamps the target the cycle started at.
     * Season off: band cold may never decay to zero, so the chunk is cleared once a full cycle saw no
     * engine ice that could still retreat; otherwise it stays marked (at least 1) for more visits.
     */
    public static int iceEpochAfterCycle(boolean seasonOn, int chunkIceEpoch, int startIceEpoch,
                                         boolean cellCouldAdvance, boolean retreatableIceSeen) {
        if (seasonOn) {
            return cellCouldAdvance ? ICE_EPOCH_WAKE : startIceEpoch;
        }
        return retreatableIceSeen ? Math.max(1, chunkIceEpoch) : 0;
    }

    public static int columnsPerTick(int inViewChunks) {
        if (inViewChunks <= 0) return 0;
        int raw = (int) Math.ceil(inViewChunks * 256 / (double) CYCLE_TICKS);
        return Math.max(COLUMNS_PER_VISIT, Math.min(MAX_COLUMNS_PER_TICK, raw));
    }

    /**
     * Thaw/settle skip chunks already at (or below) the target so the scheduler goes quiet when nothing is left.
     * A depth-command latch visits everything: epochs lag while snow is still growing, so they can't be trusted there.
     */
    public static boolean skipVisit(SnowMode mode, int chunkEpoch, int targetEpoch, boolean latch) {
        if (latch) return false;
        return (mode == SnowMode.THAW || mode == SnowMode.SETTLE) && chunkEpoch <= targetEpoch;
    }
}

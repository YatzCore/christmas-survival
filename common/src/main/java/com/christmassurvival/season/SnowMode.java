package com.christmassurvival.season;

/**
 * What the world-wide snow scheduler is allowed to do this tick. One global mode at a time, so
 * snow is never added and removed in the same tick (no endless shave-and-regrow of drifts).
 */
public enum SnowMode {
    /** Snowing: visits only add snow / freeze water toward the target. */
    GROW,
    /** Sunny-day settling (or a depth command lowered the target): visits only remove snow. */
    SETTLE,
    /** Season off: naturally warm biomes melt. */
    THAW,
    /** Clear or calm skies with steady depth: the scheduler does nothing. */
    IDLE;

    /**
     * @param settleLatch a depth command lowered the target: settle every in-view chunk for one cycle
     * @param growLatch   a depth command raised the target: grow every in-view chunk for one cycle, even under clear skies
     */
    public static SnowMode resolve(boolean snowAndIceActive, WinterWeatherPhase phase,
                                   float prevDepth, float depth, boolean settleLatch, boolean growLatch) {
        if (!snowAndIceActive) return THAW;
        if (settleLatch) return SETTLE;
        if (growLatch) return GROW;
        switch (phase) {
            case LIGHT_SNOW, HEAVY_SNOW, BLIZZARD, BLIZZARD_EASING -> {
                return GROW;
            }
            case CLEAR -> {
                if (depth < prevDepth) return SETTLE;
            }
            default -> { }
        }
        return IDLE;
    }
}

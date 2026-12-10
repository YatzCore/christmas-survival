package com.christmassurvival.thermal;

/**
 * Pure rules for frost patterns on windows: how far the ferns reach at a given outdoor temperature, how a nearby
 * stove melts them, how fast they grow and thaw, and how quickly a breathed peephole freezes over again.
 */
public final class FrostRules {
    /** Ferns start creeping in just below this outdoor temperature (°C)... */
    public static final float FROST_START_C = -1f;
    /** ...and cover the whole pane at this one. */
    public static final float FROST_FULL_C = -13f;
    /** Within this many blocks of a lit stove, fire or furnace the glass stays clear... */
    public static final float HEAT_CLEAR = 3f;
    /** ...and beyond this one the heat no longer reaches. */
    public static final float HEAT_REACH = 9f;
    /** Ticks for frost to grow from clear to full, and to thaw from full to clear. */
    public static final float GROW_TICKS = 600f, THAW_TICKS = 300f;
    /** Ticks a peephole stays open at the mildest frost, and at the hardest. */
    public static final float HOLE_TICKS_MILD = 2400f, HOLE_TICKS_HARD = 1200f;

    private FrostRules() {}

    /** 0 (no frost) .. 1 (fully frosted) for an outdoor air temperature. */
    public static float coldness(float airC) {
        return clamp01((FROST_START_C - airC) / (FROST_START_C - FROST_FULL_C));
    }

    /** 1 far from any heat, 0 right next to it. */
    public static float heatFactor(float distanceToHeat) {
        return clamp01((distanceToHeat - HEAT_CLEAR) / (HEAT_REACH - HEAT_CLEAR));
    }

    /** One tick of frost growing toward (or thawing back to) {@code target}. */
    public static float approach(float current, float target) {
        if (current < target) return Math.min(target, current + 1f / GROW_TICKS);
        return Math.max(target, current - 1f / THAW_TICKS);
    }

    /** A peephole's radius after {@code ageTicks}: it closes up faster the harder the frost. */
    public static float holeRadius(float startRadius, float ageTicks, float coldness) {
        float life = HOLE_TICKS_MILD + (HOLE_TICKS_HARD - HOLE_TICKS_MILD) * clamp01(coldness);
        return startRadius * Math.max(0f, 1f - ageTicks / life);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}

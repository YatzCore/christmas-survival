package com.christmassurvival.thermal;

/**
 * How a Russian stove warms its house (pure, unit-tested). The stove's masonry soaks up heat while the fire burns and
 * gives it back for a long time after it goes out; a closed room around it warms toward a comfortable temperature
 * (smaller rooms warm more), an open door or a hole lets the warmth drift away, and a room too big to heat stays cool.
 */
public final class PechRules {
    private PechRules() {}

    /** Stove warmth 0..100: +1 every HEAT_UP_TICKS while burning, -1 every COOL_TICKS after (about 15 minutes). */
    public static final int HEAT_UP_TICKS = 12, COOL_TICKS = 180;
    /** A room at least this warm is a warm zone: you dry off, thaw and gather Hearth Glow there. */
    public static final float WARM_C = 15f;
    /** The house scan: bigger than a banya. */
    public static final int RADIUS = 12, DOWN = 4, UP = 8, CAP = 1600;
    public static final float MAX_C = 28f;

    /** The temperature the room tends toward. */
    public static float targetC(float outsideC, int stoveHeat, RoomScan.Seal seal, int volume) {
        float h = Math.max(0, Math.min(100, stoveHeat)) / 100f;
        float size = Math.max(0.75f, Math.min(1.2f, 400f / Math.max(1, volume)));
        float lift = switch (seal) {
            case SEALED -> 50f * h * size;
            case TOO_BIG -> 14f * h;
            case LEAKING -> 8f * h;
        };
        return Math.min(Math.max(outsideC, MAX_C), outsideC + lift);
    }

    /** One step of the room temperature toward {@code targetC}: slow to warm, slower to cool when closed, quick through an open door. */
    public static float stepC(float tempC, float targetC, RoomScan.Seal seal, float dtSeconds) {
        float rate;
        if (seal == RoomScan.Seal.LEAKING) rate = 0.03f;
        else if (targetC > tempC) rate = 0.02f;
        else rate = 0.004f;
        float k = 1f - (float) Math.exp(-rate * dtSeconds);
        return tempC + (targetC - tempC) * k;
    }

    public static boolean warm(float roomC) {
        return roomC >= WARM_C;
    }
}

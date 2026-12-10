package com.christmassurvival.vehicle;

/** Pure rules for the hoof beats of the animals pulling a sleigh; the sounds themselves are played by the entity. */
public final class Hooves {
    public enum Gait { WALK, GALLOP }

    public static final double STRIDE_WALK = 0.9;
    public static final double STRIDE_GALLOP = 2.4;
    public static final double MIN_SPEED = 0.02;
    public static final double GALLOP_SPEED = 0.25;

    private Hooves() {
    }

    /** The gait to sound at this speed (blocks/tick), or null when standing still. */
    public static Gait sound(double speed) {
        if (speed < MIN_SPEED) return null;
        return speed < GALLOP_SPEED ? Gait.WALK : Gait.GALLOP;
    }

    /** Blocks of travel per hoof beat at this speed. */
    public static double stride(double speed) {
        return speed < GALLOP_SPEED ? STRIDE_WALK : STRIDE_GALLOP;
    }

    /** Distance to feed a {@link BellRhythm} (which beats once per its own stride) so it beats once per hoof stride. */
    public static double rhythmStep(double distance) {
        return distance * BellRhythm.STRIDE / stride(distance);
    }
}

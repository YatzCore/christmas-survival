package com.christmassurvival.vehicle;

/** Rings once per 1.5 blocks travelled, so a resting sled is silent and a fast one jingles quickly. */
public final class BellRhythm {
    public static final double STRIDE = 1.5;
    private double travelled;
    private boolean shaken;

    public boolean advance(double distanceMoved) {
        if (shaken) {
            shaken = false;
            return true;
        }
        travelled += Math.max(0, distanceMoved);
        if (travelled >= STRIDE - 1e-9) {
            travelled -= STRIDE;
            return true;
        }
        return false;
    }

    /** Makes the next {@link #advance} ring (a bump, a hitch, a crash). */
    public void shake() {
        shaken = true;
    }
}

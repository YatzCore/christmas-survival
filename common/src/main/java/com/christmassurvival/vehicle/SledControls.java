package com.christmassurvival.vehicle;

/**
 * The driver's keys: W forward (push / mush), S back (slow / reverse), A left, D right,
 * Left Shift boost (tuck / mush sprint / gallop spur), Left Ctrl brake (handbrake / drift-kick),
 * Space jump (hop / crest launch / team hurdle). All 7 bits fit in one byte.
 */
public record SledControls(
        boolean forward,
        boolean back,
        boolean left,
        boolean right,
        boolean boost,
        boolean brake,
        boolean jump
) {
    public static final SledControls NONE = new SledControls(false, false, false, false, false, false, false);

    /** Convenience constructor for the original four movement keys (boost/brake/jump off). */
    public SledControls(boolean forward, boolean back, boolean left, boolean right) {
        this(forward, back, left, right, false, false, false);
    }

    public byte pack() {
        return (byte) ((forward ? 1 : 0)
                | (back ? 2 : 0)
                | (left ? 4 : 0)
                | (right ? 8 : 0)
                | (boost ? 16 : 0)
                | (brake ? 32 : 0)
                | (jump ? 64 : 0));
    }

    public static SledControls unpack(byte b) {
        return new SledControls(
                (b & 1) != 0,
                (b & 2) != 0,
                (b & 4) != 0,
                (b & 8) != 0,
                (b & 16) != 0,
                (b & 32) != 0,
                (b & 64) != 0
        );
    }

    /** +1 right, -1 left, 0 straight. */
    public int steer() {
        return (right ? 1 : 0) - (left ? 1 : 0);
    }
}

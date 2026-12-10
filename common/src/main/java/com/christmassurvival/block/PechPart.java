package com.christmassurvival.block;

import net.minecraft.util.StringRepresentable;

/**
 * The eight blocks of the Russian stove (2 wide, 2 deep, 2 tall). Seen from the front, {@code side} 0 is the left
 * column and 1 the right, {@code back} 0 the front row, {@code up} 0 the bottom layer.
 *
 * <ul>
 *   <li>The two front-bottom blocks hold the mouth (the arched oven opening, fuel and food go in there). The left one
 *   is the controller: it keeps the fire, the food and the drop.</li>
 *   <li>The front-right top block is the flue: build a chimney on it.</li>
 *   <li>The left top blocks are the warm ledge you sleep on (head at the front).</li>
 * </ul>
 */
public enum PechPart implements StringRepresentable {
    MOUTH_LEFT("mouth_left", 0, 0, 0),
    MOUTH_RIGHT("mouth_right", 1, 0, 0),
    BASE_LEFT("base_left", 0, 1, 0),
    BASE_RIGHT("base_right", 1, 1, 0),
    LEDGE_FRONT("ledge_front", 0, 0, 1),
    FLUE("flue", 1, 0, 1),
    LEDGE_BACK("ledge_back", 0, 1, 1),
    TOP_BACK("top_back", 1, 1, 1);

    public static final PechPart CONTROLLER = MOUTH_LEFT;
    /** Where a sleeper's head goes. */
    public static final PechPart BED = LEDGE_FRONT;

    private final String name;
    public final int side, back, up;

    PechPart(String name, int side, int back, int up) {
        this.name = name;
        this.side = side;
        this.back = back;
        this.up = up;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public boolean isMouth() {
        return back == 0 && up == 0;
    }

    /** The part at these local coordinates, or null outside the stove. */
    public static PechPart at(int side, int back, int up) {
        for (PechPart p : values()) if (p.side == side && p.back == back && p.up == up) return p;
        return null;
    }

    /** The neighbouring part one step away in local coordinates (null if that step leaves the stove). */
    public PechPart neighbour(int dSide, int dBack, int dUp) {
        return at(side + dSide, back + dBack, up + dUp);
    }

    // ---- world <-> local (pure: facing given as its x/z step) ------------------------------------------------

    /** The "side" axis (to the viewer's right when facing the mouth) for a stove whose mouth faces (fx, fz). */
    public static int[] sideStep(int fx, int fz) {
        return new int[]{fz, -fx};
    }

    /** World offset (dx, dy, dz) of this part from the controller, for a mouth facing (fx, fz). */
    public int[] offset(int fx, int fz) {
        int[] s = sideStep(fx, fz);
        return new int[]{s[0] * side - fx * back, up, s[1] * side - fz * back};
    }

    /** Local step (dSide, dBack, dUp) for a world step (dx, dy, dz), for a mouth facing (fx, fz). */
    public static int[] localStep(int fx, int fz, int dx, int dy, int dz) {
        int[] s = sideStep(fx, fz);
        return new int[]{s[0] * dx + s[1] * dz, -(fx * dx + fz * dz), dy};
    }
}

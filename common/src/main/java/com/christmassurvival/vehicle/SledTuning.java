package com.christmassurvival.vehicle;

/** Shared sled & sleigh physics constants, per tick in blocks. */
public final class SledTuning {
    private SledTuning() {}

    public static final double SLED_LENGTH = 1.6;
    public static final double SLED_WIDTH = 0.75;
    /** Free-fall gravity (vanilla entity gravity). */
    public static final double AIR_GRAVITY = 0.08;
    /** Gravity along the slope: a 20 deg snow hill runs ~23 b/s, 30 deg ~29 b/s, ice reaches the cap. */
    public static final double SLOPE_GRAVITY = 0.06;
    /** Air drag per speed squared: what limits a long run, on any surface. */
    public static final double DRAG = 0.01;
    /** Aero-tuck / carve-boost drag multiplier (35% less drag). */
    public static final double TUCK_DRAG_MULT = 0.65;
    public static final double SPEED_CAP = 2.2;
    public static final float STEP_UP = 0.65f;
    /** Gentle slowdown on S. */
    public static final double BRAKE_MU = 0.018;
    /** Smooth snow-plow handbrake on Space when going straight (~2.5-3s stop, never instant). */
    public static final double HANDBRAKE_MU = 0.022;
    /** Tiny speed shave while using Space to kick/hold a snow drift (preserves speed through long arcs). */
    public static final double DRIFT_KICK_MU = 0.002;
    public static final double PUSH_IMPULSE = 0.14;
    public static final int PUSH_PERIOD = 7;
    public static final double PUSH_MAX_SPEED = 0.42;
    public static final double BOOST_PUSH_IMPULSE = 0.16;
    public static final int BOOST_PUSH_PERIOD = 5;
    public static final double BOOST_PUSH_MAX_SPEED = 0.50;
    /** Degrees per tick at rest on a sled. */
    public static final float MAX_YAW_RATE = 6.5f;
    /** Floor turn rate at high speed so downhill carving stays agile. */
    public static final float MIN_YAW_RATE = 3.2f;
    /** Sideways scrub during normal turns: speed lost per tick is SCRUB * |sin(slip angle)| * speed. */
    public static final double SCRUB = 0.02;
    /** Ultra-low scrub during controlled snow-drift so speed carries smoothly through long curves. */
    public static final double DRIFT_SCRUB = 0.0015;
    /** Minimum horizontal speed (b/t) to enter/charge a snow drift (works on flat snow & frozen lakes). */
    public static final double DRIFT_MIN_SPEED = 0.28;
    /** Maximum controlled drift slip angle (degrees) before anti-spinout grip ramps in. */
    public static final double DRIFT_MAX_SLIP = 54.0;
    /** Base drift charge gained per tick during a clean snow/ice slide. */
    public static final float DRIFT_CHARGE_RATE = 0.06f;
    /** Minimum drift charge needed to trigger a carve-exit speed boost. */
    public static final float DRIFT_BOOST_THRESHOLD = 0.40f;
    /** Extra forward impulse at carve-exit (0.18 + 0.22 * charge). */
    public static final double DRIFT_BOOST_BASE = 0.18;
    public static final double DRIFT_BOOST_SCALE = 0.22;
    public static final int DRIFT_BOOST_TICKS = 18;
    /** Steepest slope the sled hugs; beyond it the ground counts as an edge. */
    public static final double MAX_HUG_PITCH = Math.toRadians(50);
    /** Speed loss on a blunt wall hit required to crash & eject a sled rider (~23 b/s straight into a wall). */
    public static final double CRASH_THRESHOLD = 1.15;
    public static final double CRASH_DAMAGE_PER_SPEED = 5.0;
    /** Fraction of speed a max-height step-up costs (gentle so hills stay fluid). */
    public static final double BUMP_LOSS_AT_MAX_STEP = 0.05;
    /** Extra vertical pop when hopping off a downhill crest steeper than 8 degrees. */
    public static final double CREST_HOP_BONUS = 0.10;
}

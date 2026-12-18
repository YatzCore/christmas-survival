package com.christmassurvival.vehicle;

/** Steering and pulling force of up to three hitched horses; speed comes from the animals and the ground. Pure maths. */
public final class HorseTeam {
    public static final int PAIR_MAX_ANIMALS = 2;
    public static final int MAX_ANIMALS = 3;
    public static final float TURN_RATE = 3.2f;
    /** Blocks/tick of sleigh top speed per point of the horse's movement-speed attribute (faster than bareback on snow). */
    public static final double SPEED_PER_ATTRIBUTE = 2.95;
    /** A pair pulls meaningfully faster and with stronger hill torque than a single animal. */
    public static final double PAIR_BONUS = 1.12;
    public static final double PAIR_GAIN_BONUS = 1.35;
    /** Three horses abreast in a Russian troika gallop faster and surge harder uphill. */
    public static final double TROIKA_BONUS = 1.24;
    public static final double TROIKA_GAIN_BONUS = 1.65;
    public static final double BOOST_SPEED_MULT = 1.25;
    public static final double BOOST_GAIN_MULT = 1.7;

    private HorseTeam() {}

    /**
     * 0 for no animals, the animal's own speed for one, a fast-weighted blend with {@link #PAIR_BONUS} for two,
     * or a three-horse blend with {@link #TROIKA_BONUS} for three so adding faster horses always feels rewarding.
     */
    public static double topSpeed(double[] movementSpeedAttributes) {
        if (movementSpeedAttributes.length == 0) return 0;
        if (movementSpeedAttributes.length == 1) return movementSpeedAttributes[0] * SPEED_PER_ATTRIBUTE;
        if (movementSpeedAttributes.length == 2) {
            double min = Math.min(movementSpeedAttributes[0], movementSpeedAttributes[1]);
            double max = Math.max(movementSpeedAttributes[0], movementSpeedAttributes[1]);
            return (0.35 * min + 0.65 * max) * SPEED_PER_ATTRIBUTE * PAIR_BONUS;
        }
        double a = movementSpeedAttributes[0], b = movementSpeedAttributes[1], c = movementSpeedAttributes[2];
        double min = Math.min(a, Math.min(b, c));
        double max = Math.max(a, Math.max(b, c));
        double mid = a + b + c - min - max;
        return (0.20 * min + 0.30 * mid + 0.50 * max) * SPEED_PER_ATTRIBUTE * TROIKA_BONUS;
    }

    /** Share of top speed the horses keep on a surface (glides fast on snow/ice, wades slowly through shallow water). */
    public static double surfaceFactor(Surface s) {
        return switch (s) {
            case BLUE_ICE, ICE -> 1.05;
            case SNOW -> 1.0;
            case POWDER -> 0.85;
            case SOIL -> 0.80;
            case HARD -> 0.65;
            case WATER -> 0.35;
        };
    }

    public static float turn(float teamYaw, SledControls c) {
        return teamYaw + c.steer() * TURN_RATE;
    }

    /** Compatibility overload assuming flat ground and a single horse. */
    public static double pull(double v, double topSpeed, Surface surface, SledControls c) {
        return pull(v, topSpeed, surface, 0.0, 1, c, c.boost());
    }

    /**
     * Signed acceleration along the heading for a sleigh moving at {@code v}. Covers surface friction and uphill
     * slope gravity so horses climb snowy hills steadily without stalling. Traces only pull: a sleigh faster than
     * target gets nothing, never a brake, except on S/Ctrl.
     */
    public static double pull(double v, double topSpeed, Surface surface, double pitch, int count,
                              SledControls c, boolean boosting) {
        return pull(v, topSpeed, surface, pitch, count, c, boosting, 0.0, 0);
    }

    /**
     * Signed acceleration along the heading for a sleigh moving at {@code v}. Covers surface friction, uphill
     * slope gravity, and deep-snow traction bonus when reindeer pull through winter drifts.
     */
    public static double pull(double v, double topSpeed, Surface surface, double pitch, int count,
                              SledControls c, boolean boosting, double reindeerFraction, int snowLayers) {
        if (topSpeed <= 0) return 0;
        // Space handbrake while steering lets the sleigh sweep cleanly instead of slamming to a stop.
        if (c.brake()) {
            if (c.steer() != 0) return 0;
            return v > 0 ? -Math.min(DogTeam.HANDBRAKE_MAX, DogTeam.HANDBRAKE_GAIN * v) : 0;
        }
        if (c.back()) return v > 0 ? -Math.min(DogTeam.STOP_MAX, DogTeam.STOP_GAIN * v) : 0;
        if (!c.forward() && v < DogTeam.STOPPED) return 0;
        double snowBonus = com.christmassurvival.entity.wildlife.ReindeerRules.deepSnowTeamMultiplier(
                reindeerFraction, surface == Surface.SNOW || surface == Surface.POWDER, snowLayers);
        double full = topSpeed * surfaceFactor(surface) * snowBonus;
        if (boosting && c.forward()) full *= BOOST_SPEED_MULT;
        double target = c.forward() ? full : full / 4.0;
        if (v >= target) return 0;
        double speed = Math.max(0, v);
        double loss = surface.mu() * speed + surface.c() + SledTuning.DRAG * speed * speed;
        double pairGain = count >= 3 ? TROIKA_GAIN_BONUS : (count >= 2 ? PAIR_GAIN_BONUS : 1.0);
        double boostGain = (boosting && c.forward()) ? BOOST_GAIN_MULT : 1.0;
        double uphillFactor = (count >= 3 ? 1.25 : (count >= 2 ? 1.1 : 0.95))
                * com.christmassurvival.entity.wildlife.ReindeerRules.uphillTorqueMultiplier(reindeerFraction);
        double uphillAssist = pitch < 0
                ? -SledTuning.SLOPE_GRAVITY * Math.sin(pitch) * uphillFactor
                : 0.0;
        return DogTeam.GAIN * pairGain * boostGain * (target - v) + loss + uphillAssist;
    }
}

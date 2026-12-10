package com.christmassurvival.thermal;

/**
 * Pure deterministic rules for Frost Creep, Hearth Glow, Soaked water chill,
 * non-lethal player frostbite, and mob Ice Crystal encasement / shattering.
 */
public final class ThermalRules {
    public static final float HEARTH_PASSIVE_GLOW_CAP = 60f;
    public static final float BANYA_GLOW_CAP = 100f;
    public static final float HARDENED_FROST_MULTIPLIER = 0.25f;
    public static final float MERCY_MIN_HEALTH = 2.0f; // 1 full heart
    public static final int MOB_THAW_GRACE_TICKS = 200;
    public static final int MOB_SHATTER_GRACE_TICKS = 160;
    public static final float MOB_SAFE_THAW_FROST = 25f;

    private ThermalRules() {}

    public record Exposure(
            boolean inBlizzard,
            boolean blizzardEasing,
            boolean inFreezingWater,
            boolean nearHeatSource,
            boolean nearWarmPlayer,
            boolean inBanyaSteam,
            /** The air temperature around the body in °C, fires included (NaN: not counted, as for mobs). */
            float airC,
            /** 0..1: how much nearby fire warms the body through (1: a campfire at arm's length or a warm house). */
            float warmth
    ) {
        public Exposure(boolean inBlizzard, boolean blizzardEasing, boolean inFreezingWater,
                        boolean nearHeatSource, boolean nearWarmPlayer) {
            this(inBlizzard, blizzardEasing, inFreezingWater, nearHeatSource, nearWarmPlayer, false, Float.NaN);
        }

        public Exposure(boolean inBlizzard, boolean blizzardEasing, boolean inFreezingWater,
                        boolean nearHeatSource, boolean nearWarmPlayer, boolean inBanyaSteam) {
            this(inBlizzard, blizzardEasing, inFreezingWater, nearHeatSource, nearWarmPlayer, inBanyaSteam, Float.NaN);
        }

        public Exposure(boolean inBlizzard, boolean blizzardEasing, boolean inFreezingWater,
                        boolean nearHeatSource, boolean nearWarmPlayer, boolean inBanyaSteam, float airC) {
            this(inBlizzard, blizzardEasing, inFreezingWater, nearHeatSource, nearWarmPlayer, inBanyaSteam, airC,
                    nearHeatSource ? 1f : 0f);
        }
    }

    /**
     * Frost per second that freezing air puts on a body with no clothes: a body shrugs off a light frost (nothing
     * above {@value #AIR_COLD_FROM_C} °C), then more the colder it is (-10 °C: 0.125/s, chilled in over three
     * minutes; -20 °C: 0.375/s, about a minute; -30 °C: 0.625/s). Clothes cut it by their insulation, wet clothes
     * by less.
     */
    public static float airColdPerSecond(float airC) {
        if (Float.isNaN(airC) || airC >= AIR_COLD_FROM_C) return 0f;
        return (AIR_COLD_FROM_C - airC) / 40f;
    }

    public static final float AIR_COLD_FROM_C = -5f;

    // ---- hard mode: really hard, still survivable with a full set of warm clothes, a stove and food ----------
    /** Hard winter's open air is this much colder. */
    public static final float HARD_AIR_SHIFT_C = -5f;
    /** Cold gets into the body this much faster. */
    public static final float HARD_COLD_SCALE = 1.5f;
    /** The body warms itself back this much slower. */
    public static final float HARD_RECOVERY_SCALE = 0.6f;
    /** Dry clothes keep a blizzard out only as a full set (ushanka, shuba, valenki and mittens, or the like). */
    public static final float HARD_IMMUNITY_THRESHOLD = 0.999f;
    /** Frostbite at its worst takes this much health every few seconds, with no floor: the cold can kill. */
    public static final float HARD_FROSTBITE_DAMAGE = 1.0f;
    /** Shivering burns food: exhaustion per second while chilled. */
    public static final float HARD_SHIVER_EXHAUSTION_PER_SECOND = 0.1f;
    /** Cold per second at which the body stops recovering on its own. */
    public static final float RECOVERY_FADE = 0.05f;

    public enum MobStepResult {
        NONE,
        CRYSTALLIZED,
        THAWED_SAFELY
    }

    /**
     * Advances a player's thermal state by {@code dtSeconds}.
     */
    public static void stepPlayer(ThermalState state, Exposure exp, float rawInsulation, float dtSeconds) {
        stepPlayer(state, exp, rawInsulation, dtSeconds, false);
    }

    public static void stepPlayer(ThermalState state, Exposure exp, float rawInsulation, float dtSeconds, boolean hardened) {
        stepPlayer(state, exp, rawInsulation, dtSeconds, hardened, false);
    }

    public static void stepPlayer(ThermalState state, Exposure exp, float rawInsulation, float dtSeconds, boolean hardened,
                                  boolean hardMode) {
        if (dtSeconds <= 0f) return;
        float immunity = hardMode ? HARD_IMMUNITY_THRESHOLD : InsulationRules.BLIZZARD_IMMUNITY_THRESHOLD;
        float recoveryRate = 6.0f * (hardMode ? HARD_RECOVERY_SCALE : 1f);

        // 0. Active Banya steam under a roof: dries instantly, thaws frost rapidly, pushes Hearth Glow up to 100
        if (exp.inBanyaSteam()) {
            state.soaked = 0f;
            state.frost -= 35f * dtSeconds;
            state.hearthGlow = Math.min(BANYA_GLOW_CAP, state.hearthGlow + 18f * dtSeconds);
            state.clamp();
            return;
        }

        // 1. Freezing lake water rapidly soaks the player
        if (exp.inFreezingWater()) {
            state.soaked += 45f * dtSeconds;
        }

        // 2. By a fire: dries soaked, melts frost and builds Hearth Glow, all by how much it warms you (a campfire at
        // arm's length fully, up to glow 60; a torch barely). Warmed through, no cold gets at you.
        float w = Math.max(0f, Math.min(1f, exp.warmth()));
        if (w > 0f) {
            state.soaked -= 25f * w * dtSeconds;
            state.frost -= 18f * w * dtSeconds;
            float glowCap = HEARTH_PASSIVE_GLOW_CAP * w;
            if (state.hearthGlow < glowCap) {
                state.hearthGlow = Math.min(glowCap, state.hearthGlow + 10f * w * dtSeconds);
            }
            if (w >= 1f) {
                state.clamp();
                return;
            }
        }

        // 3. Compute incoming cold load after wearable insulation
        float coldPerSec = 0f;
        if (exp.inFreezingWater()) {
            float eff = InsulationRules.effectiveInsulation(rawInsulation, Math.max(state.soaked, 25f));
            coldPerSec += 12.0f * (1f - eff);
        } else if (exp.inBlizzard()) {
            if (rawInsulation < immunity || state.soaked > 0f) {
                float eff = InsulationRules.effectiveInsulation(rawInsulation, state.soaked);
                float baseBlizzard = exp.blizzardEasing() ? 2.25f : 4.5f;
                coldPerSec += baseBlizzard * (1f - eff) * (1f - w);
            }
        }

        // Freezing air: the colder, the faster, cut by clothing (dry clothes warm enough for a blizzard keep it out)
        boolean airImmune = rawInsulation >= immunity && state.soaked <= 0f;
        if (!exp.inFreezingWater() && !airImmune) {
            float air = airColdPerSecond(exp.airC());
            if (air > 0f) coldPerSec += air * (1f - InsulationRules.effectiveInsulation(rawInsulation, state.soaked));
        }

        // Residual chill while still soaked out in the cold (a blizzard, or any frosty air)
        if (!exp.inFreezingWater() && state.soaked > 0f) {
            float wetChill = exp.inBlizzard() ? 1f
                    : Float.isNaN(exp.airC()) ? 0f : Math.max(0f, Math.min(1f, (AIR_COLD_FROM_C - exp.airC()) / 15f));
            coldPerSec += 2.5f * Math.min(1f, state.soaked / 60f) * wetChill;
        }
        if (hardMode) coldPerSec *= HARD_COLD_SCALE;
        coldPerSec *= com.christmassurvival.config.ModConfig.get().frostBuildupMultiplier;

        // 4. Hearth Glow reserve: actively dries soaked, melts frost, and absorbs incoming cold first
        if (state.hearthGlow > 0f) {
            float glowDrain = 0.6f; // slow passive fade

            if (state.soaked > 0f && !exp.inFreezingWater()) {
                state.soaked -= 12f * dtSeconds;
                glowDrain += 1.2f;
            }
            if (state.frost > 0f) {
                state.frost -= 14f * dtSeconds;
                glowDrain += 2.0f;
            }
            if (coldPerSec > 0f) {
                float absorbed = Math.min(coldPerSec, state.hearthGlow / Math.max(0.05f, dtSeconds));
                glowDrain += absorbed * 0.85f;
                coldPerSec = Math.max(0f, coldPerSec - absorbed);
            }

            state.hearthGlow -= glowDrain * dtSeconds;
        }

        // 5. Apply remaining cold or natural sheltered recovery. A slight chill only slows the body's own recovery
        // (fully gone at RECOVERY_FADE/s), so frost does not jump between thawing and freezing at the edge.
        if (coldPerSec > 0f) {
            float frostScale = hardened ? HARDENED_FROST_MULTIPLIER : 1.0f;
            float recovery = recoveryRate * Math.max(0f, 1f - coldPerSec / RECOVERY_FADE);
            state.frost += (coldPerSec * frostScale - recovery) * dtSeconds;
        } else {
            // Sheltered or calm weather: gentle recovery
            state.frost -= recoveryRate * dtSeconds;
            if (!exp.inFreezingWater()) {
                state.soaked -= 4.0f * dtSeconds;
            }
        }

        state.clamp();
    }

    public static boolean shouldApplyMercyDamage(float frost, float currentHealth) {
        return frost >= ThermalState.FrostStage.FROSTBOUND.getMinFrost() && currentHealth > MERCY_MIN_HEALTH;
    }

    public static float mercyDamageAmount(float currentHealth) {
        if (currentHealth <= MERCY_MIN_HEALTH) return 0f;
        return Math.min(1.0f, currentHealth - MERCY_MIN_HEALTH);
    }

    /**
     * Advances a freeze-eligible mob's thermal state by {@code dtSeconds}.
     */
    public static MobStepResult stepMob(ThermalState state, Exposure exp, float dtSeconds) {
        if (dtSeconds <= 0f) return MobStepResult.NONE;

        if (state.thawGraceTicks > 0) {
            int tickStep = Math.max(1, Math.round(dtSeconds * 20f));
            state.thawGraceTicks = Math.max(0, state.thawGraceTicks - tickStep);
        }

        // how much nearby fire warms the mob through (each fire by its own heat and reach, see HeatSources)
        float w = Math.max(0f, Math.min(1f, exp.warmth()));
        if (exp.inFreezingWater()) {
            state.soaked += 50f * dtSeconds;
        } else {
            state.soaked -= (5f + 25f * w) * dtSeconds;
        }

        if (state.crystallized) {
            float thaw = 20f * w;
            if (exp.nearWarmPlayer()) thaw = Math.max(thaw, 14f);
            if (!exp.inBlizzard() && !exp.inFreezingWater()) thaw = Math.max(thaw, 3.5f);
            state.frost -= thaw * dtSeconds;
            state.clamp();
            if (state.frost <= MOB_SAFE_THAW_FROST) {
                state.crystallized = false;
                state.thawGraceTicks = MOB_THAW_GRACE_TICKS;
                return MobStepResult.THAWED_SAFELY;
            }
            return MobStepResult.NONE;
        }

        if (w >= 1f) {
            state.frost -= 20f * dtSeconds;
            state.clamp();
            return MobStepResult.NONE;
        }

        if (exp.nearWarmPlayer()) {
            state.frost -= Math.max(10f, 20f * w) * dtSeconds;
            state.clamp();
            return MobStepResult.NONE;
        }

        // a weaker or farther fire takes part of the cold off and melts some frost
        if (state.thawGraceTicks <= 0) {
            float gain = 0f;
            if (exp.inFreezingWater()) {
                gain += 16f;
            } else if (exp.inBlizzard()) {
                gain += exp.blizzardEasing() ? 2.8f : 5.5f;
            }
            gain *= 1f - w;

            if (gain > 0f) {
                state.frost += (gain - 20f * w) * dtSeconds;
            } else {
                state.frost -= (6f + 20f * w) * dtSeconds;
            }
        } else {
            state.frost -= (4f + 20f * w) * dtSeconds;
        }

        state.clamp();
        if (state.frost >= 100f) {
            state.crystallized = true;
            return MobStepResult.CRYSTALLIZED;
        }
        return MobStepResult.NONE;
    }

    public static float shatterDamage(float baseDamage, boolean isPickaxe) {
        if (isPickaxe) {
            return Math.max(baseDamage * 2.0f, baseDamage + 6.0f);
        }
        return Math.max(baseDamage * 1.5f, baseDamage + 4.0f);
    }
}

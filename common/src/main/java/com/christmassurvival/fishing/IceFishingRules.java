package com.christmassurvival.fishing;

import com.christmassurvival.season.WinterWeatherPhase;

/**
 * Pure, deterministic rules for winter ice fishing: bite timing, ecological catch rolls,
 * weight/trophy distribution, trophy tug-of-war physics, and cold slush refreezing.
 */
public final class IceFishingRules {
    public static final int BITE_WINDOW_TICKS = 50; // 2.5s reaction window
    public static final int JIG_COOLDOWN_TICKS = 50;
    public static final int JIG_SPEEDUP_TICKS = 18;
    public static final int APPROACH_TICKS = 40;
    public static final float SWEET_MIN = 0.28f;
    public static final float SWEET_MAX = 0.78f;
    public static final int SNAP_OVERLOAD_TICKS = 14; // 0.7s redline warning grace

    public enum CatchCategory { FISH, TREASURE, JUNK }

    public enum TugOutcome { ONGOING, CAUGHT, SNAPPED, ESCAPED }

    public static final class TugState {
        public float progress;
        public float tension;
        public boolean surging;
        public int surgeTimer;
        public int overloadTicks;

        public TugState() {
            this.progress = 0.32f;
            this.tension = 0.38f;
            this.surging = false;
            this.surgeTimer = 22;
            this.overloadTicks = 0;
        }
    }

    private IceFishingRules() {}

    /** Default open water takes 14–28s. Bait, Lure and the stool shorten the search, not the approach. */
    public static int computeBiteTicks(int lureLevel, FishingBait bait, int slushLevel,
                                       boolean seatedOnStool, double unitRand) {
        double search = 140 + 280 * Math.clamp(unitRand, 0, 1);
        if (bait != null) search *= bait.waitMultiplier();
        search *= 1 - Math.clamp(lureLevel, 0, 3) * .11;
        if (seatedOnStool) search *= .88;
        search *= 1 + Math.clamp(slushLevel, 0, 2) * .30;
        return Math.max(APPROACH_TICKS + 1, (int) Math.round((140 + search) / biteSpeed()));
    }

    /** A few deliberate lifts help. Never skip the swirl and swim cue, or postpone an imminent bite. */
    public static int jigSavings(int remaining, int budget) {
        return Math.max(0, Math.min(Math.min(JIG_SPEEDUP_TICKS, budget), remaining - APPROACH_TICKS));
    }

    /** Passive Tip-Up (Zherlitsa) strike countdown in ticks (~75-120s unbaited, ~50-90s base when baited). */
    public static int computeTipUpStrikeTicks(FishingBait bait, int waterDepth, double unitRand) {
        double r = Math.max(0.0, Math.min(1.0, unitRand));
        if (bait == null || bait == FishingBait.NONE) {
            float base = 1500f + (float) (r * 900.0); // 75s .. 120s
            if (waterDepth >= 3) base *= 0.90f;
            return Math.max(200, Math.round(Math.max(900f, base) / biteSpeed()));
        }
        float base = 1000f + (float) (r * 800.0); // 50s .. 90s
        base *= bait.waitMultiplier();
        if (waterDepth >= 3) base *= 0.85f;
        return Math.max(100, Math.round(Math.max(540f, base) / biteSpeed()));
    }

    /** Rolls FISH, TREASURE, or JUNK based on Luck of the Sea, depth, bait, and Tip-Up mode. */
    public static CatchCategory rollCategory(int luckLevel, int waterDepth, FishingBait bait,
                                             boolean tipUp, double unitRand) {
        double r = Math.max(0.0, Math.min(0.999999, unitRand));
        boolean hasBait = bait != null && bait != FishingBait.NONE;
        float treasureChance = tipUp ? (hasBait ? 0.025f : 0.01f) : (0.08f + Math.max(0, luckLevel) * 0.03f);
        if (waterDepth >= 4) treasureChance += (tipUp ? 0.01f : 0.025f);
        float junkChance = tipUp ? (hasBait ? 0.04f : 0.14f) : Math.max(0.01f, 0.08f - Math.max(0, luckLevel) * 0.02f);
        if (!tipUp && hasBait) junkChance *= 0.5f;

        if (r < treasureChance) return CatchCategory.TREASURE;
        if (r < treasureChance + junkChance) return CatchCategory.JUNK;
        return CatchCategory.FISH;
    }

    /** Rolls FISH, TREASURE, or JUNK for a hand rod: Luck of the Sea and depth; a fitted lure draws less junk. */
    public static CatchCategory rollRodCategory(int luckLevel, int waterDepth, boolean lureFitted, double unitRand) {
        double r = Math.max(0.0, Math.min(0.999999, unitRand));
        float treasureChance = 0.08f + Math.max(0, luckLevel) * 0.03f;
        if (waterDepth >= 4) treasureChance += 0.025f;
        float junkChance = Math.max(0.01f, 0.08f - Math.max(0, luckLevel) * 0.02f);
        if (lureFitted) junkChance *= 0.5f;
        if (r < treasureChance) return CatchCategory.TREASURE;
        if (r < treasureChance + junkChance) return CatchCategory.JUNK;
        return CatchCategory.FISH;
    }

    /**
     * How often each species comes to a hole with nothing to tempt it: water depth, day or night, the winter
     * weather and Luck of the Sea. Indexed by {@link WinterFishSpecies#ordinal()}.
     */
    static float[] baseSpeciesWeights(int waterDepth, boolean isNight, WinterWeatherPhase phase, int luckLevel) {
        boolean stormy = phase == WinterWeatherPhase.HEAVY_SNOW || phase == WinterWeatherPhase.BLIZZARD;
        boolean clearCold = phase == WinterWeatherPhase.CLEAR || phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM;
        float[] w = new float[WinterFishSpecies.values().length];
        w[WinterFishSpecies.PERCH.ordinal()] = isNight ? 18f : 42f;
        w[WinterFishSpecies.FROST_SMELT.ordinal()] = clearCold ? 38f : 22f;
        if (waterDepth >= WinterFishSpecies.PIKE.minDepth()) {
            w[WinterFishSpecies.PIKE.ordinal()] = isNight ? 10f : 26f;
        }
        if (waterDepth >= WinterFishSpecies.BURBOT.minDepth()) {
            float b = 10f;
            if (isNight) b *= 2.4f;
            if (stormy) b *= 2.2f;
            w[WinterFishSpecies.BURBOT.ordinal()] = b;
        }
        if (waterDepth >= WinterFishSpecies.STURGEON.minDepth()) {
            float st = 5.5f * (1.0f + Math.max(0, luckLevel) * 0.45f);
            if (stormy) st *= 1.35f;
            w[WinterFishSpecies.STURGEON.ordinal()] = st;
        }
        return w;
    }

    private static WinterFishSpecies pickSpecies(float[] w, double unitRand) {
        float total = 0f;
        for (float v : w) total += v;
        if (total <= 0f) return WinterFishSpecies.PERCH;
        double pick = Math.max(0.0, Math.min(0.999999, unitRand)) * total;
        WinterFishSpecies[] all = WinterFishSpecies.values();
        for (int i = 0; i < all.length; i++) {
            pick -= w[i];
            if (pick < 0) return all[i];
        }
        return all[all.length - 1];
    }

    /**
     * The species that takes a hand rod's hook. Only the fitted lure (with depth, time, weather and luck) decides
     * it: the bait on the rod changes how soon a fish bites, never which one.
     */
    public static WinterFishSpecies rollRodSpecies(int waterDepth, boolean isNight, WinterWeatherPhase phase,
                                                   FishingLure lure, int luckLevel, double unitRand) {
        FishingLure l = lure != null ? lure : FishingLure.NONE;
        float[] w = baseSpeciesWeights(waterDepth, isNight, phase, luckLevel);
        for (WinterFishSpecies sp : WinterFishSpecies.values()) w[sp.ordinal()] *= l.weight(sp);
        return pickSpecies(w, unitRand);
    }

    /**
     * Ecologically weighted species roll by bait, as a Tip-Up (Zherlitsa) uses it: a baited Tip-Up is a predator
     * trap, and the bait's kind tilts the catch.
     */
    public static WinterFishSpecies rollSpecies(int waterDepth, boolean isNight, WinterWeatherPhase phase,
                                                FishingBait bait, boolean tipUp, int luckLevel, double unitRand) {
        FishingBait b = bait != null ? bait : FishingBait.NONE;
        boolean baitedTipUp = tipUp && b != FishingBait.NONE;
        boolean unbaitedTipUp = tipUp && b == FishingBait.NONE;
        float[] w = baseSpeciesWeights(waterDepth, isNight, phase, luckLevel);
        int perch = WinterFishSpecies.PERCH.ordinal(), smelt = WinterFishSpecies.FROST_SMELT.ordinal();
        int pike = WinterFishSpecies.PIKE.ordinal(), burbot = WinterFishSpecies.BURBOT.ordinal();
        int sturgeon = WinterFishSpecies.STURGEON.ordinal();

        if (b == FishingBait.GRAIN || b == FishingBait.BUG) w[perch] *= 1.35f;
        if (baitedTipUp) w[perch] *= 0.55f;
        if (b == FishingBait.GRAIN || b == FishingBait.BERRY) w[smelt] *= 1.3f;
        if (baitedTipUp) w[smelt] *= 0.35f;
        if (baitedTipUp) w[pike] *= 2.2f;
        if (b == FishingBait.LIVE_FISH) w[pike] *= 2.2f;
        if (b == FishingBait.LIVE_FISH || b == FishingBait.BUG) w[burbot] *= 1.5f;
        if (baitedTipUp) w[burbot] *= 1.45f;
        if (b == FishingBait.LIVE_FISH || b == FishingBait.BERRY) w[sturgeon] *= 1.45f;
        if (unbaitedTipUp) w[sturgeon] *= 0.35f;
        return pickSpecies(w, unitRand);
    }

    /** The config's bite speed (2 = fish bite twice as soon). */
    static float biteSpeed() {
        return Math.max(0.25f, com.christmassurvival.config.ModConfig.get().fishingBiteSpeedMultiplier);
    }

    /**
     * Weight roll with the config's trophy chance: above 1 the heaviest of several rolls is kept (2x: best of two,
     * 1.5x: best of two half the time), below 1 a trophy-sized roll is sometimes rolled again and the lighter kept.
     */
    public static float rollWeightKgScaled(WinterFishSpecies species, int luckLevel, float trophyMultiplier,
                                           java.util.function.DoubleSupplier unit) {
        float w = rollWeightKg(species, luckLevel, unit.getAsDouble());
        float m = Math.max(0f, trophyMultiplier);
        if (m >= 1f) {
            int extra = (int) (m - 1f);
            if (unit.getAsDouble() < (m - 1f) - extra) extra++;
            for (int i = 0; i < extra && i < 9; i++) w = Math.max(w, rollWeightKg(species, luckLevel, unit.getAsDouble()));
        } else if (isTrophy(species, w) && unit.getAsDouble() >= m) {
            float again = rollWeightKg(species, luckLevel, unit.getAsDouble());
            w = Math.min(w, again);
            if (isTrophy(species, w)) w = Math.min(w, Math.max(species.minWeightKg(), species.trophyThresholdKg() - 0.01f));
        }
        return w;
    }

    /** Skewed realistic weight roll; Luck of the Sea shifts the curve toward larger trophy fish. */
    public static float rollWeightKg(WinterFishSpecies species, int luckLevel, double unitRand) {
        double r = Math.max(0.0, Math.min(1.0, unitRand));
        double power = Math.max(0.95, 1.85 - Math.max(0, luckLevel) * 0.25);
        double frac = Math.pow(r, power);
        float w = species.minWeightKg() + (float) (frac * (species.maxWeightKg() - species.minWeightKg()));
        return Math.round(w * 100f) / 100f;
    }

    public static boolean isTrophy(WinterFishSpecies species, float weightKg) {
        return weightKg >= species.trophyThresholdKg();
    }

    public static boolean shouldStartTug(WinterFishSpecies species, float weightKg) {
        return weightKg >= species.tugThresholdKg();
    }

    /**
     * Advances a Trophy Tug-of-War by 1 server tick (20 Hz).
     * Holding Right-Click reels in and raises tension; releasing always drops tension briskly.
     * Staying in the green/gold sweet zone (0.28..0.78) lands the fish in ~2.5-5s.
     */
    public static TugOutcome stepTug(TugState state, boolean reeling, boolean seatedOnStool,
                                     float difficulty, double unitRand) {
        float diff = Math.max(0.25f, difficulty);
        state.surgeTimer--;
        if (state.surgeTimer <= 0) {
            state.surging = !state.surging;
            state.surgeTimer = state.surging
                    ? (12 + (int) (unitRand * 10))
                    : (18 + (int) (unitRand * 14));
        }

        float stoolCalm = seatedOnStool ? 0.88f : 1.0f;
        float tensionDelta = 0f;
        if (reeling) {
            tensionDelta += (0.026f + 0.006f * diff) * stoolCalm;
        } else {
            tensionDelta -= 0.042f;
        }
        if (state.surging) {
            tensionDelta += 0.015f * diff * stoolCalm;
        }
        state.tension = Math.max(0f, Math.min(1.0f, state.tension + tensionDelta));

        if (state.tension >= 0.99f) {
            state.overloadTicks++;
            if (state.overloadTicks >= SNAP_OVERLOAD_TICKS) {
                return TugOutcome.SNAPPED;
            }
        } else {
            state.overloadTicks = Math.max(0, state.overloadTicks - 1);
        }

        if (state.tension >= SWEET_MIN && state.tension <= SWEET_MAX) {
            float gain = (reeling ? 0.0170f : 0.0095f) / (0.65f + 0.35f * diff);
            state.progress += gain;
        } else if (state.tension > SWEET_MAX) {
            // Fighting near redline still pulls slightly, at snap risk
            state.progress += 0.005f;
        } else {
            // Slack line lets the fish pull back
            state.progress -= (state.surging ? 0.0095f : 0.0050f) * diff;
        }

        if (state.progress >= 1.0f) {
            state.progress = 1.0f;
            return TugOutcome.CAUGHT;
        }
        if (state.progress <= 0.0f) {
            state.progress = 0.0f;
            return TugOutcome.ESCAPED;
        }
        return TugOutcome.ONGOING;
    }

    /** Probability per randomTick that an open/slushy Ice Hole advances one slush stage. */
    public static float slushFreezeChance(WinterWeatherPhase phase, boolean shelteredByTent,
                                          boolean nearHeat, boolean hasTipUp) {
        if (shelteredByTent || nearHeat) return 0f;
        if (!com.christmassurvival.config.ModConfig.get().iceHoleRefreezeEnabled) return 0f;
        float base = switch (phase) {
            case BLIZZARD -> 0.42f;
            case HEAVY_SNOW, BLIZZARD_EASING -> 0.24f;
            case LIGHT_SNOW -> 0.12f;
            case CLEAR, AFTER_BLIZZARD_CALM -> 0.06f;
        };
        if (hasTipUp) base *= 0.45f;
        return base;
    }
}

package com.christmassurvival.thermal;

/**
 * Pure, deterministic banya rules: body heat built up in kamenka steam, cooling off, the steam-and-cool "rounds"
 * (zakhody) a proper banya visit is made of, and the never-lethal sting of a venik.
 */
public final class BanyaRules {
    public static final float MAX_HEAT = 100f;
    /** Heat at which the steam starts to "take" you: venik whips and round progress count from here. */
    public static final float HOT = 45f;
    /** Too hot: slowed and told to go cool off. */
    public static final float SCALDING = 80f;
    /** Overheated: a small non-lethal hurt every few seconds until you step out. */
    public static final float BURNING = 95f;
    /** Cooling back down to here after getting HOT completes a round. */
    public static final float ROUND_COOL = 10f;
    /** Heat shed by one douse from a tub of cold water. */
    public static final float DOUSE_COOL = 30f;
    /** How long a douse keeps the steam from heating you again (ticks). */
    public static final long DOUSE_TICKS = 100L;
    /** Upper bound for {@link #rewardMultiplier}. */
    public static final float REWARD_CAP = 2.0f;
    public static final int MAX_ROUNDS = 3;
    /** Rounds are forgotten after this long without steam (10 minutes). */
    public static final long ROUND_MEMORY_TICKS = 12000L;
    /** Never let banya heat or a venik take anyone below one full heart. */
    public static final float MIN_HEALTH = ThermalRules.MERCY_MIN_HEALTH;
    /** Highest critical-hit multiplier a capped venik hit must survive (vanilla crits are x1.5). */
    public static final float CRIT_MARGIN = 1.5f;

    private BanyaRules() {}

    public enum Stage {
        COOL, WARM, HOT, SCALDING, BURNING;

        public static Stage of(float heat) {
            if (heat >= BanyaRules.BURNING) return BURNING;
            if (heat >= BanyaRules.SCALDING) return SCALDING;
            if (heat >= BanyaRules.HOT) return HOT;
            if (heat >= 15f) return WARM;
            return COOL;
        }
    }

    /** How the player is cooling off when out of the steam. */
    public enum Cooling {
        AIR(1.5f, false), SNOW(6f, true), WATER(10f, true), ICE_HOLE(1000f, true);

        final float perSecond;
        final boolean contrast;

        Cooling(float perSecond, boolean contrast) {
            this.perSecond = perSecond;
            this.contrast = contrast;
        }
    }

    public static final class State {
        public float heat;
        /** Highest heat since the last round was counted. */
        public float peak;
        public int rounds;
        public long lastSteamTick = Long.MIN_VALUE / 2;
        /** Cooled off in snow, cold water or the ice hole since leaving the steam. */
        public boolean contrast;
        /** Sat on a bench (polok) in the steam during this round. */
        public boolean rested;
        /** Drank tea between rounds: the next round's rewards are stronger. */
        public boolean tea;
        /** Just doused with a tub of cold water: the steam doesn't heat until this tick. */
        public long douseUntil = Long.MIN_VALUE / 2;

        public Stage stage() {
            return Stage.of(heat);
        }
    }

    // ---- the steam room's air ------------------------------------------------------------------------------

    /** Air temperature of a cold banya (°C). */
    public static final float AMBIENT_C = 20f;
    /** Air this hot starts to heat a body even without steam (dry heat). */
    public static final float DRY_HEAT_C = 50f;
    /** A banya this hot counts as "in the heat" for the venik, warmth and the HUD. */
    public static final float WARM_ROOM_C = 45f;

    /**
     * The temperature the room's air heads for: a sealed room gets close to the stones' heat (stones at 100% give
     * 90°C), a leaky one loses most of it through the gap, and one too big for its stove only gets lukewarm.
     */
    public static float roomTargetC(int stoneHeat, RoomScan.Seal seal) {
        float k = switch (seal) {
            case SEALED -> 0.70f;
            case TOO_BIG -> 0.35f;
            case LEAKING -> 0.20f;
        };
        return AMBIENT_C + k * Math.max(0, Math.min(100, stoneHeat));
    }

    /**
     * Moves the room's air toward {@code targetC} over {@code dtSeconds}. A sealed room warms slowly (slower the
     * bigger it is) and holds its heat; an open one loses it within seconds.
     */
    public static float stepRoomC(float tempC, float targetC, RoomScan.Seal seal, int volume, float dtSeconds) {
        float rate;
        if (seal == RoomScan.Seal.LEAKING) {
            rate = 0.2f;
        } else if (targetC > tempC) {
            rate = 0.03f * Math.max(0.4f, Math.min(2f, 150f / Math.max(1, volume)));
        } else {
            rate = seal == RoomScan.Seal.SEALED ? 0.008f : 0.03f;
        }
        float k = 1f - (float) Math.exp(-rate * dtSeconds);
        return tempC + (targetC - tempC) * k;
    }

    /** Steam lost per tick: a sealed room holds it, a leaky one blows it out several times faster. */
    public static int steamDrainPerTick(RoomScan.Seal seal) {
        return switch (seal) {
            case SEALED -> 1;
            case TOO_BIG -> 3;
            case LEAKING -> 6;
        };
    }

    /** The steam a body actually feels: a draught thins it out (but never takes it away entirely). */
    public static int effectiveSteam(int steamLevel, RoomScan.Seal seal) {
        if (steamLevel <= 0) return 0;
        return seal == RoomScan.Seal.SEALED ? steamLevel : (steamLevel + 1) / 2;
    }

    /**
     * Heat a body gains per second in a banya room: steam (which takes less in a cool room) plus dry heat from
     * the hot air; the upper shelf is hotter and a towel softens it.
     */
    public static float heatGainPerSecond(int steamLevel, float roomC, boolean upperShelf, boolean towel) {
        float warm = Math.max(0.4f, Math.min(1f, (roomC - AMBIENT_C) / 50f));
        float wet = heatGainPerSecond(steamLevel, false, false) * warm;
        float dry = Math.max(0f, Math.min(1f, (roomC - DRY_HEAT_C) / 40f)) * 0.9f;
        float gain = wet + dry;
        if (upperShelf) gain *= 1.4f;
        if (towel) gain *= 0.8f;
        return gain;
    }

    /** Heat gained per second in steam of strength 1..3; the upper shelf is hotter, a towel softens it. */
    public static float heatGainPerSecond(int steamLevel, boolean upperShelf, boolean towel) {
        if (steamLevel <= 0) return 0f;
        float gain = switch (Math.min(steamLevel, 3)) {
            case 1 -> 1.6f;
            case 2 -> 2.6f;
            default -> 3.8f;
        };
        if (upperShelf) gain *= 1.4f;
        if (towel) gain *= 0.8f;
        return gain;
    }

    /**
     * Advances one player by {@code dtSeconds}. Returns the number of the round just completed (1..MAX_ROUNDS),
     * or 0 when none was.
     */
    public static int step(State s, int steamLevel, boolean upperShelf, boolean towel, Cooling cooling,
                           float dtSeconds, long now) {
        return step(s, heatGainPerSecond(steamLevel, upperShelf, towel), towel, cooling, dtSeconds, now);
    }

    /** As above with the heat gain already worked out; a gain of 0 means the body is out of the heat. */
    public static int step(State s, float gainPerSecond, boolean towel, Cooling cooling, float dtSeconds, long now) {
        if (dtSeconds <= 0f) return 0;
        boolean doused = now < s.douseUntil;
        if (doused && cooling.perSecond < Cooling.WATER.perSecond) cooling = Cooling.WATER;
        if (gainPerSecond > 0f && !doused) {
            s.heat = Math.min(MAX_HEAT, s.heat + gainPerSecond * dtSeconds);
            s.peak = Math.max(s.peak, s.heat);
            s.lastSteamTick = now;
            s.contrast = false;
            return 0;
        }

        float cool = cooling.perSecond * (towel ? 1.25f : 1f);
        s.heat = Math.max(0f, s.heat - cool * dtSeconds);
        if (cooling.contrast && s.peak >= HOT) s.contrast = true;

        if (s.peak >= HOT && s.heat <= ROUND_COOL) {
            s.peak = 0f;
            if (s.rounds >= MAX_ROUNDS) return 0;   // the full visit is done: no repeat rewards until rounds reset
            s.rounds++;
            return s.rounds;
        }
        if (s.heat <= 0f && now - s.lastSteamTick > ROUND_MEMORY_TICKS) {
            s.rounds = 0;
            s.peak = 0f;
            s.contrast = false;
        }
        return 0;
    }

    /**
     * A tub of cold water over the head: sheds {@link #DOUSE_COOL} heat at once and holds off the steam for
     * {@link #DOUSE_TICKS}, so a round can finish right next to the stove. Returns true when it was a real
     * contrast (the body was hot first).
     */
    public static boolean douse(State s, long now) {
        s.heat = Math.max(0f, s.heat - DOUSE_COOL);
        s.douseUntil = now + DOUSE_TICKS;
        boolean contrast = s.peak >= HOT;
        if (contrast) s.contrast = true;
        return contrast;
    }

    /** How much longer a round's rewards last: cold contrast, resting on the polok and tea all add up, capped. */
    public static float rewardMultiplier(boolean contrast, boolean rested, boolean tea) {
        float m = 1f + (contrast ? 0.5f : 0f) + (rested ? 0.25f : 0f) + (tea ? 0.25f : 0f);
        return Math.min(REWARD_CAP, m);
    }

    /** Adds heat from a venik whip or a scalding burst of steam. */
    public static void addHeat(State s, float amount) {
        s.heat = Math.max(0f, Math.min(MAX_HEAT, s.heat + amount));
        s.peak = Math.max(s.peak, s.heat);
    }

    /** Overheat hurt: at most one point, never taking health below {@link #MIN_HEALTH}. */
    public static float overheatDamage(float health) {
        return Math.max(0f, Math.min(1.0f, health - MIN_HEALTH));
    }

    /** A venik's sting: at most {@code cap}, never taking health below {@link #MIN_HEALTH}. */
    public static float stingDamage(float health, float cap) {
        return Math.max(0f, Math.min(cap, health - MIN_HEALTH));
    }

    /**
     * Value for {@code Item#getAttackDamageBonus}: brings a melee hit's damage (before the critical multiplier)
     * down to at most {@code cap}, and low enough that even a critical hit leaves the target with
     * {@link #MIN_HEALTH}. Never raises the damage of a weak, uncharged swing.
     */
    public static float cappedHitBonus(float baseDamage, float targetHealth, float cap) {
        float allowed = Math.min(cap, Math.max(0f, targetHealth - MIN_HEALTH) / CRIT_MARGIN);
        float wanted = Math.min(baseDamage, allowed);
        return wanted - baseDamage;
    }

    // ---- black banya (no chimney): smoke while the stove burns, aired out through the door ---------------------

    /** Smoke at or above this spoils the steam (you can't breathe in there), and above SMOKE_CHOKE it makes you cough. */
    public static final float SMOKE_SPOILS = 30f, SMOKE_CHOKE = 55f, SMOKE_CLEAR = 10f;

    /**
     * Smoke 0..100 in the banya after {@code dt} seconds. A stove with no chimney fills a shut room with smoke; with
     * the door open while it burns the smoke only thickens so far; once the fire is out it clears, slowly through the
     * walls of a shut room, quickly through an open door.
     */
    public static float stepSmoke(float smoke, boolean burning, boolean chimney, RoomScan.Seal seal, float dt) {
        return stepSmoke(smoke, burning, chimney, seal, dt, false);
    }

    public static float stepSmoke(float smoke, boolean burning, boolean chimney, RoomScan.Seal seal, float dt, boolean seasonedBurn) {
        float clear = switch (seal) {
            case SEALED -> 0.4f;
            case TOO_BIG -> 1.0f;
            case LEAKING -> 6.0f;
        };
        if (burning && !chimney) {
            float cap = switch (seal) {
                case SEALED -> 100f;
                case TOO_BIG -> 60f;
                case LEAKING -> 40f;
            };
            float rate = FirewoodRules.blackSmokeRate(4f, seasonedBurn);
            if (smoke < cap) return Math.min(cap, smoke + rate * dt);
            return Math.max(cap, smoke - clear * dt);
        }
        return Math.max(0f, smoke - clear * dt);
    }

    /** A black banya, fired and aired out: the steam bites harder. */
    public static float blackBanyaGain(float gain, boolean blackFired, float smoke) {
        return blackFired && smoke < SMOKE_CLEAR ? gain * 1.25f : gain;
    }

    /** Ticks per point of stone heat lost after the fire: a black-fired kamenka's stones hold heat three times longer. */
    public static int stoneCoolTicks(boolean blackFired) {
        return blackFired ? 120 : 40;
    }
}

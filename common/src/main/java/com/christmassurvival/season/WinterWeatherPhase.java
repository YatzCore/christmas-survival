package com.christmassurvival.season;

/**
 * 6-stage realistic meteorological winter weather cycle:
 * CLEAR -> LIGHT_SNOW <-> HEAVY_SNOW -> BLIZZARD -> BLIZZARD_EASING -> AFTER_BLIZZARD_CALM -> CLEAR.
 *
 * Blizzards NEVER spawn out of nowhere: they build naturally from Light Snow -> Heavy Snow
 * (which may either escalate into a Blizzard or taper back to Light Snow -> Clear), and always
 * wind down gradually through Blizzard Easing into After-Blizzard Calm.
 */
public enum WinterWeatherPhase {
    CLEAR("clear"),
    LIGHT_SNOW("light_snow"),
    HEAVY_SNOW("heavy_snow"),
    BLIZZARD("blizzard"),
    BLIZZARD_EASING("blizzard_easing"),
    AFTER_BLIZZARD_CALM("calm");

    private final String id;

    WinterWeatherPhase(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return "season.christmassurvival.phase." + id;
    }

    public boolean isSnowing() {
        return this == LIGHT_SNOW || this == HEAVY_SNOW || this == BLIZZARD || this == BLIZZARD_EASING;
    }

    public boolean isStormy() {
        return this == BLIZZARD || this == BLIZZARD_EASING;
    }

    /** Smooth meteorological Hermite interpolation clamped to [0, 1]. */
    public static float smoothstep(float t) {
        float c = Math.max(0.0f, Math.min(1.0f, t));
        return c * c * (3.0f - 2.0f * c);
    }

    /** Continuous outdoor fog intensity target [0..1] for this weather phase and progress [0..1]. */
    public float targetFog(float progress) {
        float p = Math.max(0.0f, Math.min(1.0f, progress));
        return switch (this) {
            case CLEAR, AFTER_BLIZZARD_CALM -> 0.0f;
            case LIGHT_SNOW -> 0.05f;
            case HEAVY_SNOW -> 0.16f + 0.24f * smoothstep(p);
            case BLIZZARD -> 0.42f + 0.54f * smoothstep(p / 0.22f);
            case BLIZZARD_EASING -> 0.94f * (1.0f - smoothstep(p));
        };
    }

    /** Continuous wind intensity target [0..1] for particle drift and howling gusts. */
    public float targetWind(float progress) {
        float p = Math.max(0.0f, Math.min(1.0f, progress));
        return switch (this) {
            case CLEAR -> 0.0f;
            case AFTER_BLIZZARD_CALM -> 0.02f;
            case LIGHT_SNOW -> 0.10f;
            case HEAVY_SNOW -> 0.26f + 0.26f * smoothstep(p);
            case BLIZZARD -> 0.54f + 0.46f * smoothstep(p / 0.22f);
            case BLIZZARD_EASING -> 0.92f * (1.0f - smoothstep(p));
        };
    }

    /** Continuous snowfall particle density target [0..1]. */
    public float targetSnowRate(float progress) {
        float p = Math.max(0.0f, Math.min(1.0f, progress));
        return switch (this) {
            case CLEAR -> 0.0f;
            case AFTER_BLIZZARD_CALM -> 0.07f;
            case LIGHT_SNOW -> 0.30f;
            case HEAVY_SNOW -> 0.54f + 0.22f * smoothstep(p);
            case BLIZZARD -> 0.78f + 0.22f * smoothstep(p / 0.20f);
            case BLIZZARD_EASING -> 0.08f + 0.84f * (1.0f - smoothstep(p));
        };
    }

    public static WinterWeatherPhase byId(String raw) {
        if (raw == null) return LIGHT_SNOW;
        String norm = raw.trim().toLowerCase();
        for (WinterWeatherPhase phase : values()) {
            if (phase.id.equals(norm) || phase.name().equalsIgnoreCase(norm)) {
                return phase;
            }
        }
        return LIGHT_SNOW;
    }
}

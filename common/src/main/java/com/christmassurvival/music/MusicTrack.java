package com.christmassurvival.music;

import java.util.Locale;

/**
 * Six vintage holiday & Slavic winter music rolls playable on the Brass Gramophone.
 * Exact BPM, meter, and palette drive beat-synchronized Garland, Tree, and Reindeer Antler shows.
 */
public enum MusicTrack {
    SLEIGH_WALTZ("sleigh_waltz", 114, 3, 7970,
            new int[]{0xFFD75A, 0xFFF2D6, 0x7ED4FF, 0xFF9E44}, Pattern.WALTZ_SWAY),
    WINTER_BELL_CAROL("winter_bell_carol", 152, 3, 3294,
            new int[]{0xE8F6FF, 0x4FC3F7, 0xFFD700, 0xFFFFFF}, Pattern.OSTINATO_CHASE),
    SNOWSTORM_LULLABY("snowstorm_lullaby", 84, 6, 4728,
            new int[]{0x56E8A6, 0x4EC5FF, 0xB888FF, 0xE6F7FF}, Pattern.AURORA_BREATH),
    HEARTH_POLKA("hearth_polka", 132, 2, 4256,
            new int[]{0xE62E2D, 0xFFD700, 0x2FD654, 0xFFF2D6}, Pattern.POLKA_BOUNCE),
    MIDNIGHT_CHIMES("midnight_chimes", 96, 4, 1608,
            new int[]{0xD4141A, 0xFFD700, 0xFFF2D6, 0xFFAA22}, Pattern.CHIME_PULSE),
    TOY_SOLDIER_MARCH("toy_soldier_march", 120, 4, 3970,
            new int[]{0xD4141A, 0xFFFFFF, 0xFFD700, 0x2678D4}, Pattern.MARCH_STEP);

    public enum Pattern {
        WALTZ_SWAY,
        OSTINATO_CHASE,
        AURORA_BREATH,
        POLKA_BOUNCE,
        CHIME_PULSE,
        MARCH_STEP
    }

    private final String id;
    private final int bpm;
    private final int beatsPerBar;
    private final int durationTicks;
    private final int[] palette;
    private final Pattern pattern;

    MusicTrack(String id, int bpm, int beatsPerBar, int durationTicks, int[] palette, Pattern pattern) {
        this.id = id;
        this.bpm = bpm;
        this.beatsPerBar = beatsPerBar;
        this.durationTicks = durationTicks;
        this.palette = palette;
        this.pattern = pattern;
    }

    public String id() {
        return id;
    }

    public String itemId() {
        return "music_roll_" + id;
    }

    public int bpm() {
        return bpm;
    }

    public int beatsPerBar() {
        return beatsPerBar;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public int[] palette() {
        return palette;
    }

    public Pattern pattern() {
        return pattern;
    }

    public static MusicTrack byId(String id) {
        if (id != null) {
            String clean = id.toLowerCase(Locale.ROOT);
            for (MusicTrack t : values()) {
                if (t.id.equals(clean)) return t;
            }
        }
        return SLEIGH_WALTZ;
    }

    public static MusicTrack byOrdinal(int ordinal) {
        MusicTrack[] vals = values();
        return ordinal >= 0 && ordinal < vals.length ? vals[ordinal] : SLEIGH_WALTZ;
    }
}

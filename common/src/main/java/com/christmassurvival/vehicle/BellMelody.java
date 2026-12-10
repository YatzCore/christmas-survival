package com.christmassurvival.vehicle;

/**
 * Musical sequencer for Sled Bells and Harness Bells: plays short, recognizable winter/festive melodies in real
 * note-block semitone tuning, paced cleanly to movement speed with a strict tempo cap and generous breathing rests
 * between phrases so bells always sound cozy and musical instead of chaotic spam. Pure maths.
 */
public final class BellMelody {
    private static final int REST = -1;

    /** Melody motifs in G major (semitone offsets in Minecraft's 0..24 note-block range: G4=13, A4=15, B4=17, C5=18, D5=20, E5=22). */
    private static final int[][] MELODIES = {
            // Jingle Bells chorus
            {17, 17, 17, REST, 17, 17, 17, REST, 17, 20, 13, 15, 17},
            // Deck the Halls
            {20, 18, 17, 15, 13, 15, 17, 13},
            // We Wish You a Merry Christmas
            {8, 13, 13, 15, 13, 12, 10, 10},
            // Cozy Winter Chime Arpeggio
            {13, 17, 20, 22, 20, 17, 15, 13}
    };

    /** Soft harmonic accompaniment notes (played on NOTE_BLOCK_CHIME when Harness Bells accompany the vehicle). */
    private static final int[][] HARMONIES = {
            {13, REST, 13, REST, 13, REST, 13, REST, 13, 17, 8, 12, 13},
            {17, REST, 13, REST, 8, REST, 13, 8},
            {REST, 8, REST, 12, REST, 8, 6, REST},
            {8, REST, 13, REST, 13, REST, 12, 8}
    };

    /** Short gentle motifs for a free-running pet wearing Harness Bells (not hitched to a sled). */
    private static final int[][] PET_MOTIFS = {
            {13, 17, 20, 17},
            {17, 15, 13, 15},
            {13, 15, 17, 20}
    };

    public static final int DEFAULT_PHRASE_REST = 55;
    public static final int MIN_TICKS_BETWEEN_NOTES = 4;

    private final boolean petMode;
    private final int transpose;
    private int phraseIndex;
    private int noteIndex;
    private double beatAccum;
    private int ticksSinceNote = MIN_TICKS_BETWEEN_NOTES;
    private int restTicks;
    private int flourishCooldown;

    public record Beat(float melodyPitch, float harmonyPitch) {
        public boolean hasMelody() { return melodyPitch > 0f; }
        public boolean hasHarmony() { return harmonyPitch > 0f; }
    }

    /** Creates a vehicle bell melody sequencer (transpose 0 for sled, -3 for warmer sleigh bells). */
    public BellMelody(int transpose) {
        this(false, transpose);
    }

    /** Creates a pet Harness Bells sequencer (shorter, sparser cozy chimes when running free). */
    public static BellMelody forPet() {
        return new BellMelody(true, 0);
    }

    private BellMelody(boolean petMode, int transpose) {
        this.petMode = petMode;
        this.transpose = transpose;
    }

    /** Converts a Minecraft note-block semitone (0..24) to playback pitch (0.5..2.0). */
    public static float notePitch(int semitone) {
        int clamped = Math.max(0, Math.min(24, semitone));
        return (float) Math.pow(2.0, (clamped - 12) / 12.0);
    }

    /**
     * Advances one tick at horizontal speed {@code speed} (blocks/tick). Returns a {@link Beat} to play on this
     * tick, or {@code null} during rests / between beats / when stationary.
     */
    public Beat tick(double speed) {
        if (flourishCooldown > 0) flourishCooldown--;
        ticksSinceNote++;

        if (speed < 0.04) {
            return null;
        }
        if (restTicks > 0) {
            restTicks--;
            return null;
        }

        // Tempo gently follows speed, capped so high speeds stay musical (~4 notes/sec max on vehicle, ~2.5 on pet).
        double tempo = petMode
                ? Math.min(0.14, 0.06 + speed * 0.14)
                : Math.min(0.22, 0.08 + speed * 0.16);
        beatAccum += tempo;

        int minGap = petMode ? 7 : MIN_TICKS_BETWEEN_NOTES;
        if (beatAccum < 1.0 || ticksSinceNote < minGap) {
            return null;
        }
        beatAccum -= 1.0;
        ticksSinceNote = 0;

        int[][] bank = petMode ? PET_MOTIFS : MELODIES;
        int[] phrase = bank[phraseIndex % bank.length];
        int melodyNote = phrase[noteIndex];
        int harmonyNote = petMode ? REST : HARMONIES[phraseIndex % HARMONIES.length][noteIndex];

        noteIndex++;
        if (noteIndex >= phrase.length) {
            noteIndex = 0;
            phraseIndex = (phraseIndex + 1) % bank.length;
            restTicks = petMode ? 65 : DEFAULT_PHRASE_REST;
        }

        if (melodyNote == REST && harmonyNote == REST) {
            return null;
        }
        float melPitch = melodyNote == REST ? 0f : notePitch(melodyNote + transpose);
        float harmPitch = harmonyNote == REST ? 0f : notePitch(harmonyNote + transpose);
        return new Beat(melPitch, harmPitch);
    }

    /**
     * Requests a soft, rate-limited 2-note chime flourish (e.g., on carve-exit boost, hop, or landing).
     * Returns two pitches {root, fifth}, or {@code null} if still on cooldown.
     */
    public float[] tryFlourish() {
        if (flourishCooldown > 0) return null;
        flourishCooldown = 16;
        return new float[]{notePitch(13 + transpose), notePitch(20 + transpose)};
    }
}

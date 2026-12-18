package com.christmassurvival.music;

import com.christmassurvival.block.LightGlow;
import com.christmassurvival.lights.LightColors;
import com.christmassurvival.lights.LightShow;

/**
 * Pure musical beat synchronization math shared across Garland strands, Christmas Trees,
 * Hanging Garlands, shader light color updates, and linked Reindeer Antlers.
 */
public final class MusicBeatShow {
    private MusicBeatShow() {}

    /** Continuous beat position since track start (`0.0` at t=0, `1.0` after 1 quarter-note beat). */
    public static float beatPosition(MusicTrack track, float elapsedTicks) {
        if (elapsedTicks <= 0f) return 0f;
        float seconds = elapsedTicks / 20.0f;
        return seconds * (track.bpm() / 60.0f);
    }

    /** Integer beat index and normalized phase `[0..1)` within the beat. */
    public static LightShow.BulbState bulb(MusicTrack track, float elapsedTicks, int bulbIndex) {
        if (elapsedTicks < 0f || elapsedTicks >= track.durationTicks()) {
            return new LightShow.BulbState(0xFFFFFF, 0f);
        }
        float beatPos = beatPosition(track, elapsedTicks);
        int beat = (int) Math.floor(beatPos);
        float frac = beatPos - beat;
        int beatsPerBar = Math.max(1, track.beatsPerBar());
        int beatInBar = Math.floorMod(beat, beatsPerBar);
        boolean downbeat = beatInBar == 0;

        int[] pal = track.palette();
        int colorIdx = bulbIndex;
        float brightness;

        switch (track.pattern()) {
            case WALTZ_SWAY -> {
                float sway = 0.5f + 0.5f * (float) Math.sin((beatPos * (2.0 * Math.PI / beatsPerBar)) - bulbIndex * 0.65f);
                float pulse = downbeat ? (float) Math.exp(-frac * 3.0f) : 0.35f * (float) Math.exp(-frac * 3.5f);
                brightness = 0.20f + 0.50f * sway + 0.30f * pulse;
                colorIdx = bulbIndex + Math.floorDiv(beat, beatsPerBar);
            }
            case OSTINATO_CHASE -> {
                int head = Math.floorMod(beat * 2 + (frac >= 0.5f ? 1 : 0), 4);
                int dist = Math.floorMod(bulbIndex - head, 4);
                float hit = (float) Math.exp(-(frac >= 0.5f ? frac - 0.5f : frac) * 5.0f);
                brightness = dist == 0 ? (0.45f + 0.55f * hit) : (dist == 1 ? 0.38f : 0.10f);
                colorIdx = bulbIndex + beat;
            }
            case AURORA_BREATH -> {
                float barProgress = (beatInBar + frac) / beatsPerBar;
                float breath = 0.5f - 0.5f * (float) Math.cos(barProgress * 2.0 * Math.PI - bulbIndex * 0.45f);
                brightness = 0.18f + 0.82f * breath;
                colorIdx = Math.floorDiv(beat, beatsPerBar) + Math.floorMod(bulbIndex, pal.length);
            }
            case POLKA_BOUNCE -> {
                boolean evenGroup = Math.floorMod(bulbIndex, 2) == Math.floorMod(beat, 2);
                float snap = (float) Math.exp(-frac * 4.5f);
                brightness = evenGroup ? (0.35f + 0.65f * snap) : (0.10f + 0.20f * (1f - snap));
                colorIdx = bulbIndex + beat;
            }
            case CHIME_PULSE -> {
                float ring = (float) Math.exp(-frac * (downbeat ? 2.2f : 3.8f));
                boolean litBand = downbeat || Math.floorMod(bulbIndex + beat, 3) != 0;
                brightness = litBand ? (0.22f + 0.78f * ring) : 0.14f;
                colorIdx = downbeat ? 1 : (bulbIndex + Math.floorDiv(beat, 2)); // Gold surge on downbeat
            }
            case MARCH_STEP -> {
                int squad = Math.floorMod(beat, 4);
                int lane = Math.floorMod(bulbIndex, 4);
                float snap = (float) Math.exp(-frac * 4.0f);
                brightness = lane <= squad ? (0.35f + 0.65f * snap) : 0.10f;
                colorIdx = bulbIndex + Math.floorDiv(beat, 2);
            }
            default -> brightness = 1.0f;
        }

        int rgb = pal[Math.floorMod(colorIdx, pal.length)];
        return new LightShow.BulbState(rgb, Math.max(0f, Math.min(1f, brightness)));
    }

    public static LightGlow blockGlow(MusicTrack track, long elapsedTicks, int chaseIndex, int firstBulbIndex) {
        if (elapsedTicks < 0 || elapsedTicks >= track.durationTicks()) {
            return LightGlow.GOLD;
        }
        LightShow.BulbState st = bulb(track, (float) elapsedTicks, firstBulbIndex + chaseIndex);
        return LightColors.glowFor(st.rgb());
    }
}

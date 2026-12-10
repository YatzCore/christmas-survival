package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BellMelodyTest {
    @Test
    void silentWhenStoppedAndPacedMusicallyAtHighSpeed() {
        BellMelody melody = new BellMelody(0);
        for (int i = 0; i < 40; i++) {
            assertNull(melody.tick(0.0));
        }

        int notes = 0;
        int harmonyNotes = 0;
        int minGap = Integer.MAX_VALUE;
        int lastTick = -100;
        for (int t = 0; t < 200; t++) {
            BellMelody.Beat beat = melody.tick(1.5); // fast 30 b/s downhill
            if (beat != null) {
                if (beat.hasMelody()) {
                    assertTrue(beat.melodyPitch() >= 0.5f && beat.melodyPitch() <= 2.0f);
                    if (lastTick >= 0) minGap = Math.min(minGap, t - lastTick);
                    lastTick = t;
                    notes++;
                }
                if (beat.hasHarmony()) {
                    assertTrue(beat.harmonyPitch() >= 0.5f && beat.harmonyPitch() <= 2.0f);
                    harmonyNotes++;
                }
            }
        }
        assertTrue(notes >= 10 && notes <= 35, "musical note count in 10s: " + notes);
        assertTrue(harmonyNotes >= 4, "harmonies present: " + harmonyNotes);
        assertTrue(minGap >= BellMelody.MIN_TICKS_BETWEEN_NOTES, "tempo cap respected, min gap " + minGap);
    }

    @Test
    void sleighTransposeIsLowerAndFlourishHasCooldown() {
        BellMelody sled = new BellMelody(0);
        BellMelody sleigh = new BellMelody(-3);
        float[] sledChord = sled.tryFlourish();
        float[] sleighChord = sleigh.tryFlourish();
        assertNotNull(sledChord);
        assertNotNull(sleighChord);
        assertTrue(sleighChord[0] < sledChord[0], "sleigh bells sound warmer/lower");
        assertNull(sled.tryFlourish(), "flourish respects cooldown");
    }

    @Test
    void petMelodyPlaysSparseCozyNotes() {
        BellMelody pet = BellMelody.forPet();
        int notes = 0;
        for (int t = 0; t < 160; t++) {
            BellMelody.Beat b = pet.tick(0.35);
            if (b != null && b.hasMelody()) notes++;
        }
        assertTrue(notes >= 4 && notes <= 14, "pet notes in 8s: " + notes);
    }
}

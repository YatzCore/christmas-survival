package com.christmassurvival.music;

import com.christmassurvival.lights.LightShow;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MusicBeatShowTest {
    @Test
    void beatPositionQuantizesFromBpmAndDrivesAllSixTracks() {
        assertEquals(2.0f, MusicBeatShow.beatPosition(MusicTrack.TOY_SOLDIER_MARCH, 20f), 0.001f); // 120 BPM = 2 beats/sec
        assertEquals(0.0f, MusicBeatShow.beatPosition(MusicTrack.SLEIGH_WALTZ, -5f), 0.001f);

        for (MusicTrack track : MusicTrack.values()) {
            LightShow.BulbState active = MusicBeatShow.bulb(track, 10f, 3);
            assertTrue(active.brightness() >= 0.05f && active.brightness() <= 1.0f,
                    "Track " + track + " must yield bounded brightness");
            LightShow.BulbState expired = MusicBeatShow.bulb(track, track.durationTicks() + 1f, 0);
            assertEquals(0.0f, expired.brightness(), 0.001f);
            assertNotNull(MusicBeatShow.blockGlow(track, 10L, 1, 0));
        }
    }
}

package com.christmassurvival.client.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrackTrailTest {
    @Test
    void clearWeatherTrackLastsOneFullGameDay() {
        assertEquals(1.0f, TrackTrail.decayRate(0f, 0f, 0f, true), 1e-6f);
        assertEquals(1.0f, TrackTrail.fadeAlpha(0f, TrackTrail.FULL_GAME_DAY_TICKS), 1e-6f);
        assertEquals(1.0f, TrackTrail.fadeAlpha(15_000f, TrackTrail.FULL_GAME_DAY_TICKS), 1e-6f);
        float lateFade = TrackTrail.fadeAlpha(21_000f, TrackTrail.FULL_GAME_DAY_TICKS);
        assertTrue(lateFade > 0f && lateFade < 1f, "smooth fade near end: " + lateFade);
        assertEquals(0f, TrackTrail.fadeAlpha(TrackTrail.FULL_GAME_DAY_TICKS, TrackTrail.FULL_GAME_DAY_TICKS), 1e-6f);
    }

    @Test
    void snowfallAndBlizzardsFadeExposedTracksMuchFasterWhileShelteredTracksStay() {
        float clear = TrackTrail.decayRate(0f, 0f, 0f, true);
        float snowing = TrackTrail.decayRate(1.0f, 0.5f, 0f, true);
        float blizzard = TrackTrail.decayRate(1.0f, 1.0f, 1.0f, true);
        float sheltered = TrackTrail.decayRate(1.0f, 1.0f, 1.0f, false);

        assertEquals(1.0f, clear, 1e-6f);
        assertEquals(1.0f, sheltered, 1e-6f);
        assertTrue(snowing >= 4.0f, "steady snowfall decays faster: " + snowing);
        assertTrue(blizzard > snowing * 2.0f, "blizzard decays dramatically faster: " + blizzard);
    }

    @Test
    void continuousPathEmitsSegmentsAndJumpsBreakCleanly() {
        TrackTrail trail = new TrackTrail();
        for (int i = 0; i < 10; i++) {
            trail.record(1L, 0, 64, i * 0.5, 0.04f,
                    TrackTrail.SurfaceKind.SNOW, TrackTrail.Style.SLED_RUNNER, true, 1.0f, i);
        }
        assertEquals(9, trail.size());

        // Jumping across a 4-block gap starts a new anchor without bridging through mid-air
        trail.record(1L, 0, 64, 10.0, 0.04f,
                TrackTrail.SurfaceKind.SNOW, TrackTrail.Style.SLED_RUNNER, true, 1.0f, 11);
        assertEquals(9, trail.size());

        // Blizzard ages & removes exposed tracks quickly (~1,715 ticks instead of 24,000)
        for (int t = 0; t < 2_000; t++) {
            trail.tick(1.0f, 1.0f, 1.0f, 20 + t);
        }
        assertEquals(0, trail.size(), "blizzard should bury exposed tracks well before 2000 ticks");
    }

    @Test
    void pruneUnsupportedRemovesSegmentsOverBrokenBlocks() {
        TrackTrail trail = new TrackTrail();
        for (int i = 0; i < 8; i++) {
            trail.record(1L, i * 0.5, 64.018, 0.5, 0.04f,
                    TrackTrail.SurfaceKind.ICE, TrackTrail.Style.SLEIGH_RUNNER, true, 1.0f, i);
        }
        assertEquals(7, trail.size());

        // Simulate breaking the ice blocks between x = 1.0 and x = 2.5
        int removed = trail.pruneUnsupported(seg -> !(seg.x0 >= 1.0 && seg.x0 <= 2.5) && !(seg.x1 >= 1.0 && seg.x1 <= 2.5));
        assertTrue(removed >= 3);
        assertEquals(7 - removed, trail.size());
        for (TrackTrail.Segment seg : trail.segments()) {
            assertFalse(seg.x0 >= 1.0 && seg.x0 <= 2.5);
            assertFalse(seg.x1 >= 1.0 && seg.x1 <= 2.5);
        }
    }
}

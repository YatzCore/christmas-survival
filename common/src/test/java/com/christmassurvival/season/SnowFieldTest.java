package com.christmassurvival.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.christmassurvival.season.SnowField.WindFacts;
import org.junit.jupiter.api.Test;

class SnowFieldTest {
    private static final WindFacts FLAT = new WindFacts(0f, 0f, 0f);

    @Test
    void flatOpenGroundFollowsSnowfall() {
        assertEquals(1, SnowField.targetLayers(1.0f, FLAT, 0.5f));
        assertEquals(3, SnowField.targetLayers(3.0f, FLAT, 0.5f));
        assertEquals(0, SnowField.targetLayers(0.4f, FLAT, 0.5f));
        assertEquals(1, SnowField.targetLayers(0.6f, FLAT, 0.5f));
    }

    @Test
    void leeOfWallGetsMore() {
        WindFacts f = SnowField.windFacts(64, 66, 64, 64, 64);
        assertEquals(1f, f.lee(), 1e-6f);
        assertEquals(1f, f.slope(), 1e-6f);
        assertEquals(4, SnowField.targetLayers(3.0f, f, 0.5f));
    }

    @Test
    void crestGetsScoured() {
        WindFacts f = SnowField.windFacts(70, 67, 67, 67, 67);
        assertEquals(1f, f.scour(), 1e-6f);
        assertEquals(1f, f.slope(), 1e-6f);
        assertEquals(2, SnowField.targetLayers(3.0f, f, 0.5f));
    }

    @Test
    void noiseMovesAtMostOneLayer() {
        for (int i = 0; i <= 40; i++) {
            float s = i * 0.1f;
            int d = Math.abs(SnowField.targetLayers(s, FLAT, 0f) - SnowField.targetLayers(s, FLAT, 1f));
            assertTrue(d <= 1, "snowfall " + s + " differed by " + d);
        }
    }

    @Test
    void neighboursDifferByAtMostOneOnFlatGround() {
        int prev = SnowField.targetLayers(2.5f, FLAT, 0f);
        for (int i = 1; i <= 20; i++) {
            int cur = SnowField.targetLayers(2.5f, FLAT, i * 0.05f);
            assertTrue(Math.abs(cur - prev) <= 1, "step " + i);
            prev = cur;
        }
    }

    @Test
    void bankedLayersMatchesLegacyBanking() {
        // snowfall 2.0, n 0.5: round(2.0 * 2.675) = 5 -> max(base 1 + 2, min(14, 5)) = 5
        assertEquals(5, SnowField.bankedLayers(2.0f, 0.5f, 1));
        // base + 2 floor wins
        assertEquals(9, SnowField.bankedLayers(2.0f, 0.5f, 7));
        // below the banking threshold returns base
        assertEquals(3, SnowField.bankedLayers(1.6f, 0.5f, 3));
        // cap at 14
        assertEquals(14, SnowField.bankedLayers(6.0f, 1f, 2));
    }
}

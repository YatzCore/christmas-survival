package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VanillaPrecipitationGateTest {
    @Test
    void vanillaSnowBlockedOnlyInOverworldDuringSeason() {
        assertFalse(WorldSnowEngine.vanillaSnowAllowed(true, true));
        assertTrue(WorldSnowEngine.vanillaSnowAllowed(true, false));
        assertTrue(WorldSnowEngine.vanillaSnowAllowed(false, true));
        assertTrue(WorldSnowEngine.vanillaSnowAllowed(false, false));
    }

    @Test
    void vanillaFreezeBlockedOnlyWhenModIceTakesOver() {
        assertFalse(WorldSnowEngine.vanillaFreezeAllowed(true, true, true));
        // Realistic ice disabled in config: the engine never freezes water, so vanilla must keep doing it
        assertTrue(WorldSnowEngine.vanillaFreezeAllowed(true, true, false));
        assertTrue(WorldSnowEngine.vanillaFreezeAllowed(true, false, true));
        assertTrue(WorldSnowEngine.vanillaFreezeAllowed(false, true, true));
    }

    @Test
    void seasonEndMeltsVanillaIceOnlyWithoutRealisticIce() {
        // Realistic ice off: vanilla froze warm-biome water in season, so the season end melts it as before
        assertTrue(WorldSnowEngine.seasonEndMeltsVanillaIce(false));
        // Realistic ice on: minecraft:ice is never removed by the engine
        assertFalse(WorldSnowEngine.seasonEndMeltsVanillaIce(true));
    }
}

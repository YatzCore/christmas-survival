package com.christmassurvival.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnBiomesTest {
    @Test
    void hotBiomesAreAvoidedAndTemperateOnesAreNot() {
        assertTrue(SpawnBiomes.isHot(2.0f), "desert, savanna, badlands");
        assertTrue(SpawnBiomes.isHot(0.95f), "jungle");
        assertFalse(SpawnBiomes.isHot(0.8f), "plains");
        assertFalse(SpawnBiomes.isHot(0.7f), "forest");
        assertFalse(SpawnBiomes.isHot(0.0f), "snowy plains");
    }
}

package com.christmassurvival.wearable;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The armor numbers must match the plan's material table (§1.1). */
class ArmorTotalsTest {

    @Test
    void knitMatchesTable() {
        assertStats(ArmorStats.KNIT, 2, 5, 4, 1, 12, 0.0f, 0.0f, 10, 17);
    }

    @Test
    void frostMatchesTable() {
        assertStats(ArmorStats.FROST, 2, 6, 5, 2, 15, 0.5f, 0.0f, 16, 12);
    }

    @Test
    void furMatchesTable() {
        assertStats(ArmorStats.FUR, 2, 6, 5, 2, 15, 0.5f, 0.0f, 18, 15);
    }

    @Test
    void santaMatchesTable() {
        assertStats(ArmorStats.SANTA, 3, 7, 6, 3, 19, 1.5f, 0.0f, 25, 22);
    }

    @Test
    void krampusMatchesNetherite() {
        assertStats(ArmorStats.KRAMPUS, 3, 8, 6, 3, 20, 3.0f, 0.1f, 37, 14);
    }

    @Test
    void santaSitsBetweenIronAndDiamond() {
        // iron = 15 total, diamond = 20 total
        assertTrue(ArmorStats.SANTA.total() > 15 && ArmorStats.SANTA.total() < 20);
    }

    private static void assertStats(ArmorStats s, int helm, int chest, int legs, int boots, int total,
                                    float tough, float kb, int durMult, int ench) {
        assertEquals(helm, s.helmet(), "helmet");
        assertEquals(chest, s.chestplate(), "chestplate");
        assertEquals(legs, s.leggings(), "leggings");
        assertEquals(boots, s.boots(), "boots");
        assertEquals(total, s.total(), "total");
        assertEquals(tough, s.toughness(), 1e-6, "toughness");
        assertEquals(kb, s.knockbackResistance(), 1e-6, "knockback");
        assertEquals(durMult, s.durabilityMultiplier(), "durability multiplier");
        assertEquals(ench, s.enchantability(), "enchantability");
    }
}

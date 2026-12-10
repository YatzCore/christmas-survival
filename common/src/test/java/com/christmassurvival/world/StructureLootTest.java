package com.christmassurvival.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StructureLootTest {
    @Test
    void chestsGetTheirPlacesTheme() {
        assertEquals("fisher", StructureLoot.themeIdFor("chests/village/village_fisher"));
        assertEquals("north_house", StructureLoot.themeIdFor("chests/village/village_snowy_house"));
        assertEquals("north_house", StructureLoot.themeIdFor("chests/village/village_taiga_house"));
        assertEquals("house", StructureLoot.themeIdFor("chests/village/village_plains_house"));
        assertEquals("smith", StructureLoot.themeIdFor("chests/village/village_weaponsmith"));
        assertEquals("igloo", StructureLoot.themeIdFor("chests/igloo_chest"));
        assertEquals("dungeon", StructureLoot.themeIdFor("chests/simple_dungeon"));
        assertEquals("treasure", StructureLoot.themeIdFor("chests/bastion_treasure"));
        assertEquals("dungeon", StructureLoot.themeIdFor("chests/trial_chambers/reward"));
        assertNull(StructureLoot.themeIdFor("entities/zombie"));
    }
}

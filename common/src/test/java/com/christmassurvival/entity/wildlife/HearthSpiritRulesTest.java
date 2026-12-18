package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModItems;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HearthSpiritRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void moodClampsAndSeparatesHappyFromMischievous() {
        assertEquals(100, HearthSpiritRules.clampMood(500));
        assertEquals(-100, HearthSpiritRules.clampMood(-500));
        assertTrue(HearthSpiritRules.isHappy(25));
        assertFalse(HearthSpiritRules.isHappy(24));
        assertTrue(HearthSpiritRules.isMischievous(-25));
        assertFalse(HearthSpiritRules.isMischievous(-24));
    }

    @Test
    void domovoiAndBannikLikeTheirOwnOfferings() {
        assertEquals(20, HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.DOMOVOI, new ItemStack(Items.MILK_BUCKET)));
        assertEquals(0, HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.BANNIK, new ItemStack(Items.MILK_BUCKET)));

        assertEquals(30, HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.BANNIK, new ItemStack(Items.HONEY_BOTTLE)));
        assertEquals(0, HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.DOMOVOI, new ItemStack(Items.HONEY_BOTTLE)));

        if (ModItems.KASHA != null) {
            assertEquals(35, HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.DOMOVOI, new ItemStack(ModItems.KASHA.get())));
        }
        if (ModItems.VENIK != null) {
            assertEquals(35, HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.BANNIK, new ItemStack(ModItems.VENIK.get())));
        }
        assertTrue(HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.BANNIK, new ItemStack(Items.BREAD)) > 0);
        assertTrue(HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.BANNIK, new ItemStack(Items.SWEET_BERRIES)) > 0);
        if (ModItems.BLINY != null) {
            assertTrue(HearthSpiritRules.offeringMoodDelta(HearthSpiritRules.Kind.BANNIK, new ItemStack(ModItems.BLINY.get())) > 0);
        }
    }

    @Test
    void spiritSpawnsAreShyAndMoreLikelyAtNight() {
        float dayWatched = HearthSpiritRules.spawnChance(false, true);
        float dayQuiet = HearthSpiritRules.spawnChance(false, false);
        float nightWatched = HearthSpiritRules.spawnChance(true, true);
        float nightQuiet = HearthSpiritRules.spawnChance(true, false);

        assertTrue(nightQuiet > nightWatched);
        assertTrue(nightQuiet > dayQuiet);
        assertTrue(dayQuiet > dayWatched);
        assertTrue(dayWatched > 0f && nightQuiet < 0.15f);
    }

    @Test
    void fuelStretchAndWarningsRequireHappyMood() {
        assertTrue(HearthSpiritRules.shouldExtendFuel(30, 100));
        assertFalse(HearthSpiritRules.shouldExtendFuel(10, 100));
        assertFalse(HearthSpiritRules.shouldExtendFuel(30, 10));

        assertTrue(HearthSpiritRules.shouldWarnOfDanger(30, true, HearthSpiritRules.WARN_COOLDOWN_TICKS));
        assertFalse(HearthSpiritRules.shouldWarnOfDanger(10, true, HearthSpiritRules.WARN_COOLDOWN_TICKS));
        assertFalse(HearthSpiritRules.shouldWarnOfDanger(30, false, HearthSpiritRules.WARN_COOLDOWN_TICKS));
        assertFalse(HearthSpiritRules.shouldWarnOfDanger(30, true, 100));
    }
}

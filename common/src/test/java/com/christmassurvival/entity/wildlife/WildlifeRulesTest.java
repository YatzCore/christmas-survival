package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WildlifeRulesTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void bullfinchChirpsInCalmAndClearAndSheltersInStorms() {
        assertTrue(WildlifeRules.shouldChirp(WinterWeatherPhase.CLEAR));
        assertTrue(WildlifeRules.shouldChirp(WinterWeatherPhase.AFTER_BLIZZARD_CALM));
        assertFalse(WildlifeRules.shouldChirp(WinterWeatherPhase.BLIZZARD));
        assertFalse(WildlifeRules.shouldChirp(WinterWeatherPhase.HEAVY_SNOW));

        assertTrue(WildlifeRules.shouldShelter(WinterWeatherPhase.BLIZZARD));
        assertTrue(WildlifeRules.shouldShelter(WinterWeatherPhase.HEAVY_SNOW));
        assertFalse(WildlifeRules.shouldShelter(WinterWeatherPhase.CLEAR));
        assertFalse(WildlifeRules.shouldShelter(WinterWeatherPhase.AFTER_BLIZZARD_CALM));
    }

    @Test
    void birdFeederAcceptsSeedsBerriesAndBiscuitsWithAppropriateFill() {
        assertTrue(WildlifeRules.isBirdFeederFood(new ItemStack(Items.WHEAT_SEEDS)));
        assertTrue(WildlifeRules.isBirdFeederFood(new ItemStack(Items.SWEET_BERRIES)));
        assertTrue(WildlifeRules.isBirdFeederFood(new ItemStack(Items.BREAD)));
        assertFalse(WildlifeRules.isBirdFeederFood(new ItemStack(Items.COBBLESTONE)));
        assertFalse(WildlifeRules.isBirdFeederFood(ItemStack.EMPTY));

        assertEquals(1, WildlifeRules.feederAddAmount(new ItemStack(Items.WHEAT_SEEDS)));
        assertEquals(2, WildlifeRules.feederAddAmount(new ItemStack(Items.SWEET_BERRIES)));
        assertEquals(0, WildlifeRules.feederAddAmount(new ItemStack(Items.STICK)));
        if (ModItems.SUGAR_COOKIE != null) {
            assertTrue(WildlifeRules.isBirdFeederFood(new ItemStack(ModItems.SUGAR_COOKIE.get())));
        }
    }

    @Test
    void feederKarmaAndCoaxingGateOnWinterAndCapacity() {
        assertTrue(WildlifeRules.shouldAwardFeedDeed(0, true));
        assertFalse(WildlifeRules.shouldAwardFeedDeed(1, true));
        assertFalse(WildlifeRules.shouldAwardFeedDeed(0, false));

        assertTrue(WildlifeRules.canFeederCoaxBird(2, 1, true, WinterWeatherPhase.CLEAR));
        assertFalse(WildlifeRules.canFeederCoaxBird(0, 0, true, WinterWeatherPhase.CLEAR));
        assertFalse(WildlifeRules.canFeederCoaxBird(2, 2, true, WinterWeatherPhase.CLEAR));
        assertFalse(WildlifeRules.canFeederCoaxBird(2, 0, false, WinterWeatherPhase.CLEAR));
        assertFalse(WildlifeRules.canFeederCoaxBird(2, 0, true, WinterWeatherPhase.BLIZZARD));
    }
}

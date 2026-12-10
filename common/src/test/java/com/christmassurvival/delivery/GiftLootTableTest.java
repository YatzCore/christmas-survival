package com.christmassurvival.delivery;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.karma.KarmaTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GiftLootTableTest {

    @Test
    void treasureRollsScaleSmoothlyWithoutRunawayStacking() {
        assertEquals(0, GiftLootTable.treasureRollCount(KarmaTier.NEUTRAL, true, true, 3));
        assertEquals(1, GiftLootTable.treasureRollCount(KarmaTier.NICE, false, false, 0));
        assertEquals(3, GiftLootTable.treasureRollCount(KarmaTier.NICE, true, true, 0));
        assertEquals(5, GiftLootTable.treasureRollCount(KarmaTier.NICE, true, true, 5));
        assertEquals(2, GiftLootTable.treasureRollCount(KarmaTier.SAINT, false, false, 0));
        assertEquals(4, GiftLootTable.treasureRollCount(KarmaTier.SAINT, true, true, 0));
        assertEquals(6, GiftLootTable.treasureRollCount(KarmaTier.SAINT, true, true, 4));
    }

    @Test
    void deliveryIntervalDefaultsToFourDays() {
        assertEquals(4, ModConfig.get().deliveryIntervalDays);
    }
}

package com.christmassurvival.delivery;

import com.christmassurvival.karma.PlayerKarmaRecord;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WishlistAndAdventRulesTest {
    @Test
    void deniedLetterCitesWorstNegativeSinFromLedgerHistory() {
        PlayerKarmaRecord record = new PlayerKarmaRecord();
        record.recordDeed("trample_crops", -15, 100L, 0);
        record.recordDeed("arson", -65, 200L, 0);
        record.recordDeed("feed_animal", 10, 300L, 0);

        DeniedData denied = WishlistMailRules.buildDeniedData(record, "GrinchPlayer", 4242);
        assertEquals("arson", denied.worstDeedId());
        assertEquals(65, denied.penaltyPoints());
        assertEquals(-70, denied.karmaScore());
        assertEquals(4242, denied.invoiceNumber());
    }

    @Test
    void adventDoorsUnlockByElapsedDaysAndPersistBitmask() {
        assertTrue(WishlistMailRules.isDoorUnlocked(10L, 10L, 0));   // Day 1 open on Day 0
        assertFalse(WishlistMailRules.isDoorUnlocked(10L, 10L, 1));  // Day 2 locked until next day
        assertTrue(WishlistMailRules.isDoorUnlocked(33L, 10L, 23));  // Day 24 open on Day +23

        int mask = 0;
        assertFalse(WishlistMailRules.isDoorOpen(mask, 5));
        mask = WishlistMailRules.openDoor(mask, 5);
        assertTrue(WishlistMailRules.isDoorOpen(mask, 5));
        assertFalse(WishlistMailRules.isDoorOpen(mask, 4));
    }
}

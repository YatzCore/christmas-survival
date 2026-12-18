package com.christmassurvival.season;

import com.christmassurvival.wearable.ModWearables;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RitualsAndFinaleTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void maslenitsaPyreRequiresAllFourCeremonialConditions() {
        assertTrue(MaslenitsaRitualRules.isComplete(true, 9, 4, true));
        assertFalse(MaslenitsaRitualRules.isComplete(false, 9, 4, true));
        assertFalse(MaslenitsaRitualRules.isComplete(true, 8, 4, true));
        assertFalse(MaslenitsaRitualRules.isComplete(true, 9, 3, true));
        assertFalse(MaslenitsaRitualRules.isComplete(true, 9, 4, false));
    }

    @Test
    void partyCrownAndMidnightToastChecksStaySafe() {
        assertTrue(ModWearables.PAPER_PARTY_CROWN.id().equals("paper_party_crown"));
        assertFalse(MidnightChimesManager.isHoldingToastItem(new ItemStack(Items.STONE)));
    }
}

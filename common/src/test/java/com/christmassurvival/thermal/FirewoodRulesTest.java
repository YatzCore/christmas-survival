package com.christmassurvival.thermal;

import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.PechBlock;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FirewoodRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void splittingAndSeasoningIncreaseValueAndReduceBlackSmoke() {
        assertTrue(FirewoodRules.SPLIT_PER_LOG * FirewoodRules.SPLIT_FUEL_TICKS > PechBlock.fuelTicksFor(new ItemStack(Items.OAK_LOG)));
        assertTrue(FirewoodRules.SEASONED_FUEL_TICKS > FirewoodRules.SPLIT_FUEL_TICKS);
        assertTrue(FirewoodRules.blackSmokeRate(4.0f, true) < FirewoodRules.blackSmokeRate(4.0f, false));
        assertTrue(FirewoodRules.canChopWith(new ItemStack(Items.OAK_LOG), new ItemStack(Items.IRON_AXE)));
        assertFalse(FirewoodRules.canChopWith(new ItemStack(Items.OAK_LOG), new ItemStack(Items.STICK)));
        assertEquals(600, KamenkaBlock.fuelTicksFor(new ItemStack(Items.OAK_LOG)));
        assertEquals(2, FirewoodRules.requiredChops(new ItemStack(Items.IRON_AXE)));
        assertEquals(3, FirewoodRules.requiredChops(new ItemStack(Items.STONE_AXE)));
        assertTrue(FirewoodRules.isRhythmWindow(10L));
        assertFalse(FirewoodRules.isRhythmWindow(25L));
    }
}

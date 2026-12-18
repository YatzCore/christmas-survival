package com.christmassurvival.entity.wildlife;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FriendlySnowmanRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void recognizesBuildCatalystsAndLanterns() {
        assertTrue(FriendlySnowmanRules.isBuildCatalyst(new ItemStack(Items.CARROT)));
        assertTrue(FriendlySnowmanRules.isBuildCatalyst(new ItemStack(Items.BUCKET)));
        assertFalse(FriendlySnowmanRules.isBuildCatalyst(new ItemStack(Items.STONE)));
        assertTrue(FriendlySnowmanRules.isLanternItem(new ItemStack(Items.LANTERN)));
        assertTrue(FriendlySnowmanRules.isLanternItem(new ItemStack(Items.SOUL_LANTERN)));
    }
}

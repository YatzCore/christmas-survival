package com.christmassurvival.gift;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GiftCaptureRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void tierCapabilitiesScaleProperly() {
        assertEquals(1, GiftBoxTier.PAPER.getItemSlots());
        assertEquals(9, GiftBoxTier.WOODEN.getItemSlots());
        assertEquals(9, GiftBoxTier.IRON.getItemSlots());
        assertEquals(9, GiftBoxTier.REINFORCED.getItemSlots());

        assertFalse(GiftBoxTier.PAPER.allowsPassiveMobs());
        assertTrue(GiftBoxTier.WOODEN.allowsPassiveMobs());
        assertFalse(GiftBoxTier.WOODEN.allowsHostileMobs());
        assertTrue(GiftBoxTier.IRON.allowsHostileMobs());
        assertTrue(GiftBoxTier.IRON.supportsHazard(GiftHazardType.PRIMED_TNT));
        assertFalse(GiftBoxTier.IRON.supportsHazard(GiftHazardType.LAVA));
        assertTrue(GiftBoxTier.REINFORCED.supportsHazard(GiftHazardType.LAVA));
        assertTrue(GiftBoxTier.REINFORCED.supportsHazard(GiftHazardType.SHORT_FUSE_TNT));
        assertTrue(GiftBoxTier.REINFORCED.isFireResistant());
    }

    @Test
    void mobCaptureGatingByTier() {
        assertEquals(GiftCaptureRules.MobCaptureCheck.NEEDS_WOODEN,
                GiftCaptureRules.checkMobCapture(GiftBoxTier.PAPER, false));
        assertEquals(GiftCaptureRules.MobCaptureCheck.ALLOWED,
                GiftCaptureRules.checkMobCapture(GiftBoxTier.WOODEN, false));
        assertEquals(GiftCaptureRules.MobCaptureCheck.NEEDS_IRON,
                GiftCaptureRules.checkMobCapture(GiftBoxTier.WOODEN, true));
        assertEquals(GiftCaptureRules.MobCaptureCheck.ALLOWED,
                GiftCaptureRules.checkMobCapture(GiftBoxTier.IRON, true));
        assertEquals(GiftCaptureRules.MobCaptureCheck.ALLOWED,
                GiftCaptureRules.checkMobCapture(GiftBoxTier.REINFORCED, true));
    }

    @Test
    void hazardCatalystDetectionRespectsTierAndSingleStack() {
        assertNull(GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.PAPER, new ItemStack(Items.TNT)));
        assertNull(GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.WOODEN, new ItemStack(Items.ANVIL)));
        assertEquals(GiftHazardType.PRIMED_TNT,
                GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.IRON, new ItemStack(Items.TNT)));
        assertEquals(GiftHazardType.SHORT_FUSE_TNT,
                GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.REINFORCED, new ItemStack(Items.TNT)));
        assertNull(GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.IRON, new ItemStack(Items.TNT, 2)));
        assertNull(GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.IRON, new ItemStack(Items.LAVA_BUCKET)));
        assertEquals(GiftHazardType.LAVA,
                GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.REINFORCED, new ItemStack(Items.LAVA_BUCKET)));
        assertEquals(GiftHazardType.FALLING_ANVIL,
                GiftCaptureRules.hazardFromCatalyst(GiftBoxTier.IRON, new ItemStack(Items.ANVIL)));
    }

    @Test
    void blockStateHazardResolution() {
        assertEquals(GiftHazardType.FALLING_ANVIL, GiftCaptureRules.hazardFromBlockState(Blocks.ANVIL.defaultBlockState()));
        assertEquals(GiftHazardType.COBWEB, GiftCaptureRules.hazardFromBlockState(Blocks.COBWEB.defaultBlockState()));
        assertEquals(GiftHazardType.POWDER_SNOW, GiftCaptureRules.hazardFromBlockState(Blocks.POWDER_SNOW.defaultBlockState()));
        assertEquals(GiftHazardType.WATER, GiftCaptureRules.hazardFromBlockState(Blocks.WATER.defaultBlockState()));
        assertEquals(GiftHazardType.LAVA, GiftCaptureRules.hazardFromBlockState(Blocks.LAVA.defaultBlockState()));
        assertNull(GiftCaptureRules.hazardFromBlockState(Blocks.STONE.defaultBlockState()));
    }

    @Test
    void containerNestingIsRejected() {
        assertTrue(GiftCaptureRules.canStoreItem(new ItemStack(Items.DIAMOND, 12)));
        assertFalse(GiftCaptureRules.canStoreItem(new ItemStack(Items.SHULKER_BOX)));
    }

    @Test
    void naughtyAndStolenGiftRules() {
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        UUID eve = UUID.randomUUID();

        GiftPayload nice = GiftPayload.ofItems(List.of(new ItemStack(Items.COOKIE)), alice, "Alice", "Bob", "Enjoy!");
        GiftPayload trap = GiftPayload.ofHazard(GiftHazardType.LAVA, alice, "Alice", "Bob", "Open me!");

        assertFalse(GiftCaptureRules.isNaughtyPayload(nice));
        assertTrue(GiftCaptureRules.isNaughtyPayload(trap));

        // Bob opening Bob's gift: not stolen
        assertFalse(GiftCaptureRules.isStolenGift(nice, bob, "Bob"));
        // Alice reclaiming her own gift: not stolen
        assertFalse(GiftCaptureRules.isStolenGift(nice, alice, "Alice"));
        // Eve opening Bob's gift: STOLEN!
        assertTrue(GiftCaptureRules.isStolenGift(nice, eve, "Eve"));
    }
}

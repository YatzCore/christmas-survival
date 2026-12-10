package com.christmassurvival.wearable;

import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** What Santa's Sack accepts, and how a morning gift is packed into it. */
class SackRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void ordinaryItemsGoInContainerItemsDoNot() {
        assertTrue(SantasSack.canStore(new ItemStack(Items.DIRT)));
        assertTrue(SantasSack.canStore(new ItemStack(Items.COOKIE, 16)));
        assertFalse(SantasSack.canStore(new ItemStack(Items.SHULKER_BOX)));
        assertFalse(SantasSack.canStore(new ItemStack(Items.RED_SHULKER_BOX)));
    }

    @Test
    void giftsMergeIntoMatchingStacksFirst() {
        NonNullList<ItemStack> sack = NonNullList.withSize(27, ItemStack.EMPTY);
        sack.set(5, new ItemStack(Items.COOKIE, 60));
        ItemStack left = SantasSack.insert(sack, new ItemStack(Items.COOKIE, 10));
        assertTrue(left.isEmpty());
        assertEquals(64, sack.get(5).getCount());
        assertEquals(6, sack.get(0).getCount());
        assertTrue(sack.get(0).is(Items.COOKIE));
    }

    @Test
    void aFullSackHandsBackTheOverflow() {
        NonNullList<ItemStack> sack = NonNullList.withSize(27, ItemStack.EMPTY);
        for (int i = 0; i < 27; i++) sack.set(i, new ItemStack(Items.STONE, 64));
        ItemStack left = SantasSack.insert(sack, new ItemStack(Items.DIAMOND, 3));
        assertEquals(3, left.getCount());
        assertTrue(left.is(Items.DIAMOND));
    }

    @Test
    void forbiddenGiftsAreNotPacked() {
        NonNullList<ItemStack> sack = NonNullList.withSize(27, ItemStack.EMPTY);
        ItemStack left = SantasSack.insert(sack, new ItemStack(Items.SHULKER_BOX));
        assertEquals(1, left.getCount());
        assertTrue(sack.stream().allMatch(ItemStack::isEmpty));
    }

    @Test
    void theHandHoldingTheSackIsLocked() {
        assertEquals(4, SantasSack.lockedSlotFor(net.minecraft.world.InteractionHand.MAIN_HAND, 4));
        assertEquals(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND,
                SantasSack.lockedSlotFor(net.minecraft.world.InteractionHand.OFF_HAND, 4));
    }
}

package com.christmassurvival.wearable;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pin compatibility and the un-pin round trip (vanilla items stand in for trinkets). */
class TrinketSlotRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void faceOnlyOnHelmetsOthersOnlyOnChestplates() {
        assertTrue(TrinketSlot.FACE.canPinOnto(EquipmentSlot.HEAD));
        assertFalse(TrinketSlot.FACE.canPinOnto(EquipmentSlot.CHEST));
        for (TrinketSlot s : new TrinketSlot[]{TrinketSlot.NECKLACE, TrinketSlot.CHARM, TrinketSlot.HAND}) {
            assertTrue(s.canPinOnto(EquipmentSlot.CHEST), s.name());
            assertFalse(s.canPinOnto(EquipmentSlot.HEAD), s.name());
            assertFalse(s.canPinOnto(EquipmentSlot.FEET), s.name());
        }
        for (EquipmentSlot e : EquipmentSlot.values()) assertFalse(TrinketSlot.BACK.canPinOnto(e));
    }

    @Test
    void pinningOntoTheWrongArmorFails() {
        assertNull(TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.LEGS, TrinketSlot.CHARM, new ItemStack(Items.EMERALD)));
        assertNull(TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.FACE, new ItemStack(Items.EMERALD)));
        assertNull(TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.CHARM, ItemStack.EMPTY));
    }

    @Test
    void oneTrinketPerCategoryTheOldOneComesBack() {
        var first = TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.CHARM, new ItemStack(Items.EMERALD));
        assertNotNull(first);
        assertTrue(first.displaced().isEmpty());
        var second = TrinketPinning.pin(first.pins(), EquipmentSlot.CHEST, TrinketSlot.CHARM, new ItemStack(Items.DIAMOND));
        assertNotNull(second);
        assertTrue(second.displaced().is(Items.EMERALD));
        assertEquals(1, second.pins().asMap().size());
        assertTrue(second.pins().contains(Items.DIAMOND));
    }

    @Test
    void differentCategoriesShareAChestplate() {
        var a = TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.CHARM, new ItemStack(Items.EMERALD));
        var b = TrinketPinning.pin(a.pins(), EquipmentSlot.CHEST, TrinketSlot.NECKLACE, new ItemStack(Items.STRING));
        var c = TrinketPinning.pin(b.pins(), EquipmentSlot.CHEST, TrinketSlot.HAND, new ItemStack(Items.LEATHER));
        assertEquals(3, c.pins().asMap().size());
    }

    @Test
    void unpinRoundTripReturnsEachTrinketOnce() {
        var a = TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.CHARM, new ItemStack(Items.EMERALD));
        var b = TrinketPinning.pin(a.pins(), EquipmentSlot.CHEST, TrinketSlot.NECKLACE, new ItemStack(Items.STRING));
        var u1 = TrinketPinning.unpinOne(b.pins(), s -> false);
        assertNotNull(u1);
        var u2 = TrinketPinning.unpinOne(u1.remaining(), s -> false);
        assertNotNull(u2);
        assertTrue(u2.remaining().isEmpty());
        assertNull(TrinketPinning.unpinOne(u2.remaining(), s -> false));
        assertTrue((u1.removed().is(Items.EMERALD) && u2.removed().is(Items.STRING))
                || (u1.removed().is(Items.STRING) && u2.removed().is(Items.EMERALD)));
    }

    @Test
    void lockedTrinketsStayPinned() {
        var a = TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.HAND, new ItemStack(Items.LEATHER));
        assertNull(TrinketPinning.unpinOne(a.pins(), s -> s.is(Items.LEATHER)));
        var b = TrinketPinning.pin(a.pins(), EquipmentSlot.CHEST, TrinketSlot.CHARM, new ItemStack(Items.EMERALD));
        var u = TrinketPinning.unpinOne(b.pins(), s -> s.is(Items.LEATHER));
        assertTrue(u.removed().is(Items.EMERALD));
        assertTrue(u.remaining().contains(Items.LEATHER));
    }

    @Test
    void aLockedPinCannotBeReplacedEither() {
        var a = TrinketPinning.pin(PinnedTrinkets.EMPTY, EquipmentSlot.CHEST, TrinketSlot.HAND, new ItemStack(Items.LEATHER));
        assertNull(TrinketPinning.pin(a.pins(), EquipmentSlot.CHEST, TrinketSlot.HAND, new ItemStack(Items.RABBIT_HIDE),
                s -> s.is(Items.LEATHER)));
    }
}

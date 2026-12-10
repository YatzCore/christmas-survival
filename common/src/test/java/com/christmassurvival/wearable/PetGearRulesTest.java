package com.christmassurvival.wearable;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.christmassurvival.wearable.PetGear.Action.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who may put gear on a pet, and what a click with gear or shears does. */
class PetGearRulesTest {
    // decide(heldIsGear, fits, owner, sneaking, heldIsShears, hasGear)

    @Test
    void ownerPutsFittingGearOn() {
        assertEquals(EQUIP, PetGear.decide(true, true, true, false, false, false));
        assertEquals(EQUIP, PetGear.decide(true, true, true, true, false, false));
    }

    @Test
    void fittingGearSwapsWhatIsAlreadyOn() {
        assertEquals(SWAP, PetGear.decide(true, true, true, false, false, true));
    }

    @Test
    void gearThatDoesNotFitDoesNothing() {
        assertEquals(PASS, PetGear.decide(true, false, true, false, false, false));
    }

    @Test
    void strangersCannotTouchSomeoneElsesPet() {
        assertEquals(PASS, PetGear.decide(true, true, false, false, false, false));
        assertEquals(PASS, PetGear.decide(false, false, false, true, true, true));
    }

    @Test
    void sneakingWithShearsTakesGearOff() {
        assertEquals(REMOVE, PetGear.decide(false, false, true, true, true, true));
        assertEquals(PASS, PetGear.decide(false, false, true, false, true, true));   // not sneaking: vanilla shears use
        assertEquals(PASS, PetGear.decide(false, false, true, true, true, false));   // nothing to remove
    }

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void harnessFitsWolvesOnly() {
        assertTrue(PetGearItem.fits(PetGearItem.Kind.HARNESS, EntityType.WOLF));
        assertFalse(PetGearItem.fits(PetGearItem.Kind.HARNESS, EntityType.CAT));
        assertFalse(PetGearItem.fits(PetGearItem.Kind.HARNESS, EntityType.HORSE));
    }

    @Test
    void harnessAndCollarShareTheSlot() {
        // Harness Bells on a dog already wearing a Jingle Collar (or the reverse) swap, exactly like other gear.
        assertEquals(SWAP, PetGear.decide(true, true, true, false, false, true));
    }

    @Test
    void costumesAreSpeciesSpecific() {
        assertTrue(PetGearItem.fits(PetGearItem.Kind.DOG_COSTUME, EntityType.WOLF));
        assertFalse(PetGearItem.fits(PetGearItem.Kind.DOG_COSTUME, EntityType.CAT));
        assertFalse(PetGearItem.fits(PetGearItem.Kind.DOG_COSTUME, EntityType.HORSE));

        assertTrue(PetGearItem.fits(PetGearItem.Kind.CAT_COSTUME, EntityType.CAT));
        assertFalse(PetGearItem.fits(PetGearItem.Kind.CAT_COSTUME, EntityType.WOLF));
        assertFalse(PetGearItem.fits(PetGearItem.Kind.CAT_COSTUME, EntityType.HORSE));
    }

    @Test
    void costumeAndGearUseSeparateSlots() {
        // decideSlot(heldIsGear, heldIsCostume, fits, owner, sneaking, heldIsShears, hasGear, hasCostume)
        assertEquals(PetGear.SlotAction.EQUIP_COSTUME,
                PetGear.decideSlot(true, true, true, true, false, false, true, false));
        assertEquals(PetGear.SlotAction.SWAP_COSTUME,
                PetGear.decideSlot(true, true, true, true, false, false, true, true));
        assertEquals(PetGear.SlotAction.EQUIP_GEAR,
                PetGear.decideSlot(true, false, true, true, false, false, false, true));
        assertEquals(PetGear.SlotAction.SWAP_GEAR,
                PetGear.decideSlot(true, false, true, true, false, false, true, true));
    }

    @Test
    void sneakShearsRemovesOutsideIn() {
        // Costume comes off first, then collar/harness on the next sneak-shear; non-sneak shears leaves Wolf Armor untouched.
        assertEquals(PetGear.SlotAction.REMOVE_COSTUME,
                PetGear.decideSlot(false, false, false, true, true, true, true, true));
        assertEquals(PetGear.SlotAction.REMOVE_GEAR,
                PetGear.decideSlot(false, false, false, true, true, true, true, false));
        assertEquals(PetGear.SlotAction.PASS,
                PetGear.decideSlot(false, false, false, true, false, true, true, true));
        assertEquals(PetGear.SlotAction.PASS,
                PetGear.decideSlot(false, false, false, true, true, true, false, false));
    }

    @Test
    void strangersCannotEquipOrRemoveCostumes() {
        assertEquals(PetGear.SlotAction.PASS,
                PetGear.decideSlot(true, true, true, false, false, false, false, false));
        assertEquals(PetGear.SlotAction.PASS,
                PetGear.decideSlot(false, false, false, false, true, true, true, true));
    }
}

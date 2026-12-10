package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static com.christmassurvival.vehicle.SledHitch.HitchedClick.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Only a main-hand click from someone not riding that vehicle unhitches an animal. */
class HitchedClickHandAndRiderTest {
    @Test
    void notOnAVehicleLeadIsAlwaysNormal() {
        for (boolean empty : new boolean[]{true, false})
            for (boolean main : new boolean[]{true, false})
                for (boolean rider : new boolean[]{true, false})
                    assertEquals(NORMAL, SledHitch.hitchedAnimalInteraction(false, empty, main, rider));
    }

    @Test
    void anEmptyMainHandFromTheGroundUnhitches() {
        assertEquals(UNHITCH, SledHitch.hitchedAnimalInteraction(true, true, true, false));
        assertEquals(BLOCK, SledHitch.hitchedAnimalInteraction(true, false, true, false), "holding something");
    }

    @Test
    void theOffHandFallbackNeverUnhitches() {
        // Minecraft.startUseItem retries with the off hand (usually empty) after the main hand fails
        assertEquals(BLOCK, SledHitch.hitchedAnimalInteraction(true, true, false, false));
        assertEquals(BLOCK, SledHitch.hitchedAnimalInteraction(true, false, false, false));
    }

    @Test
    void ridersOfThatVehicleCannotUnhitch() {
        assertEquals(BLOCK, SledHitch.hitchedAnimalInteraction(true, true, true, true));
        assertEquals(BLOCK, SledHitch.hitchedAnimalInteraction(true, true, false, true));
        assertEquals(BLOCK, SledHitch.hitchedAnimalInteraction(true, false, true, true));
    }
}

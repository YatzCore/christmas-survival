package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HitchedAnimalClickTest {
    @Test
    void hitchedAnimalInteraction() {
        assertEquals(SledHitch.HitchedClick.NORMAL, SledHitch.hitchedAnimalInteraction(false, true));
        assertEquals(SledHitch.HitchedClick.NORMAL, SledHitch.hitchedAnimalInteraction(false, false));
        assertEquals(SledHitch.HitchedClick.UNHITCH, SledHitch.hitchedAnimalInteraction(true, true));
        assertEquals(SledHitch.HitchedClick.BLOCK, SledHitch.hitchedAnimalInteraction(true, false));
    }
}

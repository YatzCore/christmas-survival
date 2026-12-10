package com.christmassurvival.vehicle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HoovesTest {
    @Test
    void hoofSoundFollowsSpeed() {
        assertNull(Hooves.sound(0.01));
        assertEquals(Hooves.Gait.WALK, Hooves.sound(0.2));
        assertEquals(Hooves.Gait.GALLOP, Hooves.sound(0.6));
        assertEquals(Hooves.Gait.GALLOP, Hooves.sound(0.25));
    }

    @Test
    void gallopBeatsAreLongerThanWalkBeats() {
        assertEquals(0.9, Hooves.stride(0.2), 1e-9);
        assertEquals(2.4, Hooves.stride(0.6), 1e-9);
        // one walk stride of travel is exactly one rhythm step
        assertEquals(BellRhythm.STRIDE, Hooves.rhythmStep(0.2) * 0.9 / 0.2, 1e-9);
    }
}

package com.christmassurvival.entity.moroz;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TroikaLayoutTest {
    @Test
    void threeHorsesAreArrangedAbreastWithOuterHorsesSplayed() {
        float[] center = TroikaLayout.horseTransform(0, 0f, 0f);
        float[] left = TroikaLayout.horseTransform(1, 0f, 0f);
        float[] right = TroikaLayout.horseTransform(2, 0f, 0f);

        assertEquals(0f, center[0], 0.001f);
        assertTrue(left[0] > 0.9f);
        assertTrue(right[0] < -0.9f);
        assertTrue(center[2] > left[2], "Center korennik leads slightly ahead");
        assertTrue(left[3] > 0f && right[3] < 0f, "Outer horses angle outward");
    }
}

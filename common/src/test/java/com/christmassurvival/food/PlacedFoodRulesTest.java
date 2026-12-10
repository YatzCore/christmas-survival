package com.christmassurvival.food;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlacedFoodRulesTest {

    @Test
    void sliceNutritionPreservesExactTotalAcrossAllFoodConfigs() {
        int[][] configs = {
                {12, 4}, // Karavai, Kulich
                {8, 4},  // Cozonac
                {7, 4},  // Banitsa
                {4, 4},  // Fruitcake
                {9, 3},  // Olivier Salad
                {10, 3}, // Herring Under Fur Coat, Borscht
                {7, 3},  // Kutia
                {8, 3},  // Kasha
                {3, 3},  // Uzvar
        };
        for (int[] cfg : configs) {
            int total = cfg[0];
            int servings = cfg[1];
            int sum = 0;
            for (int i = 0; i < servings; i++) {
                int s = PlacedFoodRules.sliceNutrition(total, servings, i);
                assertTrue(s > 0, "Each serving should grant at least 1 nutrition for " + total + "/" + servings);
                sum += s;
            }
            assertEquals(total, sum, "Sum of slices must equal total nutrition for " + total + "/" + servings);
            assertEquals(0, PlacedFoodRules.sliceNutrition(total, servings, -1));
            assertEquals(0, PlacedFoodRules.sliceNutrition(total, servings, servings));
        }
    }

    @Test
    void sliceWarmthConservesTotalAcrossServings() {
        float totalFrost = 45f;
        float sum = 0f;
        for (int i = 0; i < 3; i++) {
            sum += PlacedFoodRules.sliceWarmth(totalFrost, 3);
        }
        assertEquals(totalFrost, sum, 0.001f);
        assertEquals(0f, PlacedFoodRules.sliceWarmth(0f, 4));
        assertEquals(0f, PlacedFoodRules.sliceWarmth(25f, 0));
    }

    @Test
    void mugSlotOffsetsStayInBoundsAndNonOverlapping() {
        for (int count = 1; count <= PlacedFoodRules.MAX_MUGS; count++) {
            for (int facing = 0; facing < 4; facing++) {
                double[][] pts = new double[count][];
                for (int i = 0; i < count; i++) {
                    pts[i] = PlacedFoodRules.mugSlotOffset(count, i, facing);
                    assertTrue(pts[i][0] > 0.15 && pts[i][0] < 0.85, "X out of bounds");
                    assertTrue(pts[i][1] > 0.15 && pts[i][1] < 0.85, "Z out of bounds");
                }
                for (int a = 0; a < count; a++) {
                    for (int b = a + 1; b < count; b++) {
                        double d = Math.hypot(pts[a][0] - pts[b][0], pts[a][1] - pts[b][1]);
                        assertTrue(d >= 0.35, "Mugs too close in count=" + count + ": d=" + d);
                    }
                }
            }
        }
    }

    @Test
    void nearestMugSlotTargetsClosestEligibleMug() {
        // 4 mugs facing=0: (0.28,0.28), (0.72,0.28), (0.28,0.72), (0.72,0.72)
        boolean[] allFull = {true, true, true, true};
        assertEquals(0, PlacedFoodRules.nearestMugSlot(0.25, 0.25, 4, 0, allFull));
        assertEquals(1, PlacedFoodRules.nearestMugSlot(0.75, 0.25, 4, 0, allFull));
        assertEquals(2, PlacedFoodRules.nearestMugSlot(0.25, 0.75, 4, 0, allFull));
        assertEquals(3, PlacedFoodRules.nearestMugSlot(0.75, 0.75, 4, 0, allFull));

        // Slot 0 is empty -> clicking near slot 0 picks nearest remaining full slot
        boolean[] slot0Empty = {false, true, true, true};
        int picked = PlacedFoodRules.nearestMugSlot(0.26, 0.25, 4, 0, slot0Empty);
        assertTrue(picked == 1 || picked == 2);

        // All empty -> returns -1
        boolean[] allEmpty = {false, false, false, false};
        assertEquals(-1, PlacedFoodRules.nearestMugSlot(0.5, 0.5, 4, 0, allEmpty));
    }
}

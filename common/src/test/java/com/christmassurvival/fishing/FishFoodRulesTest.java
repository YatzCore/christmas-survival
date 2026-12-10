package com.christmassurvival.fishing;

import com.christmassurvival.food.PlacedFoodRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishFoodRulesTest {

    @Test
    void portionsScaleFromOneToSixWithWeight() {
        assertEquals(1, FishFoodRules.portionsForWeight(0.14f));
        assertEquals(2, FishFoodRules.portionsForWeight(0.65f));
        assertEquals(3, FishFoodRules.portionsForWeight(2.60f));
        assertEquals(4, FishFoodRules.portionsForWeight(6.00f));
        assertEquals(5, FishFoodRules.portionsForWeight(12.00f));
        assertEquals(6, FishFoodRules.portionsForWeight(22.00f));
    }

    @Test
    void nutritionScalesMonotonicallyAndRewardsTrophies() {
        FishFoodRules.Stats small = FishFoodRules.compute(0.14f, false, false);
        FishFoodRules.Stats mid = FishFoodRules.compute(2.50f, false, false);
        FishFoodRules.Stats big = FishFoodRules.compute(14.0f, false, false);
        FishFoodRules.Stats trophyBig = FishFoodRules.compute(14.0f, true, false);

        assertTrue(small.totalNutrition() < mid.totalNutrition());
        assertTrue(mid.totalNutrition() < big.totalNutrition());
        assertEquals(big.totalNutrition() + 2, trophyBig.totalNutrition());
        assertTrue(trophyBig.saturationModifier() > big.saturationModifier());
    }

    @Test
    void curedDiffersProperlyFromSmoked() {
        FishFoodRules.Stats smoked = FishFoodRules.compute(4.0f, false, false);
        FishFoodRules.Stats cured = FishFoodRules.compute(4.0f, false, true);

        assertFalse(smoked.fastEat());
        assertTrue(cured.fastEat());
        assertTrue(smoked.frostClear() > 0f);
        assertEquals(0f, cured.frostClear());
        assertTrue(cured.totalNutrition() < smoked.totalNutrition());
        assertEquals(smoked.portions(), cured.portions());
    }

    @Test
    void sliceNutritionConservesExactTotalAcrossAllPortionCounts() {
        float[] weights = {0.15f, 0.75f, 2.5f, 6.0f, 12.5f, 22.0f};
        for (float w : weights) {
            for (boolean cured : new boolean[]{false, true}) {
                FishFoodRules.Stats stats = FishFoodRules.compute(w, true, cured);
                int sum = 0;
                for (int i = 0; i < stats.portions(); i++) {
                    int bite = PlacedFoodRules.sliceNutrition(stats.totalNutrition(), stats.portions(), i);
                    assertTrue(bite >= 1, "Every portion should restore at least 1 hunger");
                    sum += bite;
                }
                assertEquals(stats.totalNutrition(), sum, "Sum of portions must equal total nutrition");
            }
        }
    }

    @Test
    void visualScaleAndDefaultWeightsCoverAllSpecies() {
        float prev = 0f;
        for (float w : new float[]{0.05f, 0.5f, 3.0f, 12.0f, 25.0f}) {
            float s = FishFoodRules.visualScale(w);
            assertTrue(s > prev && s >= 0.68f && s <= 1.28f);
            prev = s;
        }
        for (WinterFishSpecies sp : WinterFishSpecies.values()) {
            assertTrue(FishFoodRules.defaultWeightKg(sp) > 0f);
        }
    }
}

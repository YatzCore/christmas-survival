package com.christmassurvival.food;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SantaTreatRulesTest {
    @Test
    void garlandAddsFifteenNicePointsToAnyTreat() {
        assertEquals(20, SantaTreatRules.pointsWithGarland(SantaTreatRules.BASE_TREAT_POINTS, false));
        assertEquals(35, SantaTreatRules.pointsWithGarland(SantaTreatRules.BASE_TREAT_POINTS, true));
        assertEquals(30, SantaTreatRules.pointsWithGarland(SantaTreatRules.UPGRADED_TREAT_POINTS, false));
        assertEquals(45, SantaTreatRules.pointsWithGarland(SantaTreatRules.UPGRADED_TREAT_POINTS, true));
        assertEquals(0, SantaTreatRules.pointsWithGarland(0, true));
    }
}

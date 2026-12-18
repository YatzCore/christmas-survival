package com.christmassurvival.entity.wildlife;

import com.christmassurvival.tree.TreeStage;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NutcrackerRulesTest {
    @Test
    void treePatrolRingStaysOutsideCanopyForAllSizes() {
        for (TreeStage stage : TreeStage.values()) {
            double r = NutcrackerRules.patrolRadiusFor(stage);
            assertTrue(r > stage.getCanopyRadius() + 0.85,
                    "Patrol radius for " + stage + " should clear canopy (" + r + " vs " + stage.getCanopyRadius() + ")");
            for (int step = 0; step < NutcrackerRules.PATROL_STEPS; step++) {
                int[] off = NutcrackerRules.perimeterOffset(step, NutcrackerRules.PATROL_STEPS, r);
                double d = Math.hypot(off[0], off[1]);
                assertTrue(d >= stage.getCanopyRadius() + 0.5,
                        "Perimeter waypoint " + step + " cuts too close to " + stage);
            }
        }
    }
    @Test
    void windingCapsAtMaxAndDetectsActiveState() {
        assertFalse(NutcrackerRules.isWound(0));
        assertTrue(NutcrackerRules.isWound(1));
        assertEquals(8000, NutcrackerRules.windUp(0, NutcrackerRules.WIND_PER_TURN));
        assertEquals(NutcrackerRules.MAX_WIND_TICKS, NutcrackerRules.windUp(20000, NutcrackerRules.WIND_PER_TURN));
    }

    @Test
    void patrolModeTogglesBetweenGuardPostAndTreePatrol() {
        assertEquals(NutcrackerRules.Mode.TREE_PATROL, NutcrackerRules.nextMode(NutcrackerRules.Mode.GUARD_POST));
        assertEquals(NutcrackerRules.Mode.GUARD_POST, NutcrackerRules.nextMode(NutcrackerRules.Mode.TREE_PATROL));
    }

    @Test
    void dyeMapsToSixDistinctUniforms() {
        assertEquals(0, NutcrackerRules.uniformFromDye(DyeColor.RED));
        assertEquals(1, NutcrackerRules.uniformFromDye(DyeColor.BLUE));
        assertEquals(2, NutcrackerRules.uniformFromDye(DyeColor.GREEN));
        assertEquals(3, NutcrackerRules.uniformFromDye(DyeColor.PURPLE));
        assertEquals(4, NutcrackerRules.uniformFromDye(DyeColor.WHITE));
        assertEquals(5, NutcrackerRules.uniformFromDye(DyeColor.BLACK));
    }
}

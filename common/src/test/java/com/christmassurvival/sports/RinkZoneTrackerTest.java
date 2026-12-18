package com.christmassurvival.sports;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RinkZoneTrackerTest {

    @Test
    void circularRadiusBoundaryCheckIsExact() {
        assertTrue(RinkZoneTracker.isWithinRadiusSq(100, 200, 100, 200, 24));
        assertTrue(RinkZoneTracker.isWithinRadiusSq(124, 200, 100, 200, 24));
        assertFalse(RinkZoneTracker.isWithinRadiusSq(125, 200, 100, 200, 24));
        // Diagonal (17^2 + 17^2 = 578 > 576 = 24^2; 16^2 + 17^2 = 545 <= 576)
        assertTrue(RinkZoneTracker.isWithinRadiusSq(116, 217, 100, 200, 24));
        assertFalse(RinkZoneTracker.isWithinRadiusSq(117, 217, 100, 200, 24));
    }

    @Test
    void protectsHockeyGoalAndCurlingZonesAndRespectsRemoval() {
        List<BlockPos> goals = new ArrayList<>();
        List<BlockPos> houses = new ArrayList<>();

        BlockPos goal = new BlockPos(0, 62, 0);
        BlockPos house = new BlockPos(200, 62, -150);
        goals.add(goal);
        houses.add(house);

        // Inside Goal radius (24)
        assertTrue(RinkZoneTracker.isProtectedColumn(20, 10, goals, houses));
        assertFalse(RinkZoneTracker.isProtectedColumn(25, 0, goals, houses));

        // Inside Curling House radius (18)
        assertTrue(RinkZoneTracker.isProtectedColumn(218, -150, goals, houses));
        assertFalse(RinkZoneTracker.isProtectedColumn(219, -150, goals, houses));

        // Unprotect when broken/removed
        goals.remove(goal);
        houses.remove(house);
        assertFalse(RinkZoneTracker.isProtectedColumn(20, 10, goals, houses));
        assertFalse(RinkZoneTracker.isProtectedColumn(218, -150, goals, houses));
    }
}

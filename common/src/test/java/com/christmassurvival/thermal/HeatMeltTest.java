package com.christmassurvival.thermal;

import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeatMeltTest {

    @Test
    void pechBoxDistanceMeasuresFromNearestBlockInAllFacings() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int fx = facing.getStepX();
            int fz = facing.getStepZ();
            int cx = 10, cy = 64, cz = 10;

            // Mouth front bottom corner (controller) and back-top opposite corner
            int bx = cx - fx, bz = cz - fz;
            int[] s = com.christmassurvival.block.PechPart.sideStep(fx, fz);
            int topBackX = cx + s[0] - fx;
            int topBackZ = cz + s[1] - fz;

            assertEquals(1.0, HeatSources.pechBoxDistance(cx, cy, cz, fx, fz, cx, cy + 2, cz, false), 1e-4,
                    "directly atop controller side for " + facing);
            assertEquals(1.0, HeatSources.pechBoxDistance(cx, cy, cz, fx, fz, topBackX, cy + 2, topBackZ, false), 1e-4,
                    "directly atop top_back corner for " + facing);
            assertEquals(1.0, HeatSources.pechBoxDistance(cx, cy, cz, fx, fz, bx - fx, cy, bz - fz, false), 1e-4,
                    "adjacent to back masonry wall for " + facing);
            assertEquals(0.75, HeatSources.pechBoxDistance(cx, cy, cz, fx, fz, topBackX, cy + 2, topBackZ, true), 1e-4,
                    "upward-rising heat distance above top_back for " + facing);
        }
    }

    @Test
    void stovesChimneysAndFurnacesScaleMeltRadiusWithAirTemperature() {
        float mildC = -3f;
        float lightSnowC = -10f;
        float blizzardC = -18f;

        assertTrue(HeatMelt.meltRadius(HeatSources.CHIMNEY_HOT, mildC) > 2.0f);
        assertTrue(HeatMelt.meltRadius(HeatSources.CHIMNEY_HOT, lightSnowC) > 1.3f);
        assertTrue(HeatMelt.meltRadius(HeatSources.CHIMNEY_HOT, blizzardC) < HeatMelt.meltRadius(HeatSources.CHIMNEY_HOT, lightSnowC));

        assertTrue(HeatMelt.meltRadius(HeatSources.PIPE_HOT, blizzardC) > 0.5f);
        assertTrue(HeatMelt.meltRadius(HeatSources.PECH, blizzardC) > 1.0f);
        assertTrue(HeatMelt.meltRadius(HeatSources.FURNACE, mildC) > 1.5f);
        assertTrue(HeatMelt.meltRadius(HeatSources.SAMOVAR, mildC) > 1.0f);
        assertTrue(HeatMelt.meltRadius(HeatSources.MAGMA, mildC) > 1.0f);

        // Even in a -18C blizzard, snow sitting on top of the active 2x2x2 Pech body clears
        double onTop = HeatSources.pechBoxDistance(0, 64, 0, 0, -1, -1, 66, 1, true);
        assertTrue(HeatSources.contribution(HeatSources.PECH, onTop) >= HeatMelt.need(blizzardC));

        // Decorative lights remain exempt from melting snow
        assertTrue(HeatSources.isMeltSource(HeatSources.CHIMNEY_HOT));
        assertTrue(HeatSources.isMeltSource(HeatSources.LAVA));
        assertTrue(HeatSources.isMeltSource(HeatSources.TORCH));
        assertFalse(HeatSources.isMeltSource(HeatSources.CHRISTMAS_TREE));
        assertFalse(HeatSources.isMeltSource(HeatSources.WALL_LIGHTS));
    }

    @Test
    void coolingMasonryRetainsDecreasingHeatAndStopsWhenCold() {
        HeatSources.Heat hotBricks = HeatSources.storedMasonryHeat(HeatSources.PECH, 95);
        HeatSources.Heat lukewarmBricks = HeatSources.storedMasonryHeat(HeatSources.PECH, 35);
        assertNotNull(hotBricks);
        assertNotNull(lukewarmBricks);
        assertTrue(HeatMelt.meltRadius(hotBricks, -7f) > HeatMelt.meltRadius(lukewarmBricks, -7f));
        assertNull(HeatSources.storedMasonryHeat(HeatSources.PECH, 19));
    }

    @Test
    void warmHouseConductionMeltsWallsAndRoofsByTempGradient() {
        float warmHouseC = 26f;

        // Light snow (-7C): 1-block roof (eff d=1.7) and exterior wall face (d=2.0) + eaves (d=2.6) melt
        assertTrue(HeatMelt.roomConductiveLift(warmHouseC, -7f, 1.7) >= HeatMelt.need(-7f));
        assertTrue(HeatMelt.roomConductiveLift(warmHouseC, -7f, 2.0) >= HeatMelt.need(-7f));
        assertTrue(HeatMelt.roomConductiveLift(warmHouseC, -7f, 2.6) >= HeatMelt.need(-7f));

        // Blizzard (-18C): warm 1-block roof (d=1.7) melts, but distant eaves/yard (d=2.8) keep snow
        assertTrue(HeatMelt.roomConductiveLift(warmHouseC, -18f, 1.7) >= HeatMelt.need(-18f));
        assertTrue(HeatMelt.roomConductiveLift(warmHouseC, -18f, 2.8) < HeatMelt.need(-18f));

        // Lukewarm or cold room cannot shed blizzard snow or melt anything when <= 2C
        assertTrue(HeatMelt.roomConductiveLift(10f, -18f, 1.7) < HeatMelt.need(-18f));
        assertEquals(0f, HeatMelt.roomConductiveLift(1.5f, -7f, 1.7), 1e-4f);
    }

    @Test
    void roomScanPrecomputesBoundingBox() {
        RoomScan.Result res = RoomScan.scan(0, 64, 0, new RoomScan.Cells() {
            @Override
            public boolean loaded(int x, int y, int z) {
                return true;
            }

            @Override
            public boolean conducts(int x, int y, int z) {
                return Math.abs(x) <= 2 && Math.abs(z) <= 2 && y >= 64 && y <= 66;
            }
        });
        assertTrue(res.sealed());
        assertEquals(-2, res.minX);
        assertEquals(2, res.maxX);
        assertEquals(64, res.minY);
        assertEquals(66, res.maxY);
        assertEquals(-2, res.minZ);
        assertEquals(2, res.maxZ);
    }

    @Test
    void weatherEfficiencyScalesHeatByPhaseAndShelter() {
        float clear = HeatSources.openWeatherEfficiency(WinterWeatherPhase.CLEAR, 0f, true);
        float calm = HeatSources.openWeatherEfficiency(WinterWeatherPhase.AFTER_BLIZZARD_CALM, 0f, true);
        float light = HeatSources.openWeatherEfficiency(WinterWeatherPhase.LIGHT_SNOW, 0f, true);
        float heavy = HeatSources.openWeatherEfficiency(WinterWeatherPhase.HEAVY_SNOW, 0f, true);
        float easingEarly = HeatSources.openWeatherEfficiency(WinterWeatherPhase.BLIZZARD_EASING, 0f, true);
        float easingLate = HeatSources.openWeatherEfficiency(WinterWeatherPhase.BLIZZARD_EASING, 1f, true);
        float blizzard = HeatSources.openWeatherEfficiency(WinterWeatherPhase.BLIZZARD, 0f, true);

        assertEquals(1.00f, clear, 1e-4f);
        assertEquals(0.95f, calm, 1e-4f);
        assertEquals(0.85f, light, 1e-4f);
        assertEquals(0.70f, heavy, 1e-4f);
        assertEquals(0.50f, blizzard, 1e-4f);
        assertTrue(easingLate > easingEarly);
        assertTrue(clear > calm && calm > light && light > heavy && heavy > blizzard);

        // Roofed / sheltered sources retain higher output during storms than sky-exposed ones
        assertTrue(HeatSources.weatherEfficiency(WinterWeatherPhase.HEAVY_SNOW, 0f, true, false) > heavy);
        assertTrue(HeatSources.weatherEfficiency(WinterWeatherPhase.BLIZZARD, 0f, true, false) > blizzard);

        // Scaling a furnace by weather %, even at identical temperature, visibly shrinks its melt radius
        float fullRadius = HeatMelt.meltRadius(HeatSources.PECH, -8f);
        float heavyRadius = HeatMelt.meltRadius(HeatSources.scaleHeat(HeatSources.PECH, heavy), -8f);
        float blizzardRadius = HeatMelt.meltRadius(HeatSources.scaleHeat(HeatSources.PECH, blizzard), -8f);
        assertTrue(fullRadius > heavyRadius && heavyRadius > blizzardRadius);

        // Warm enclosed houses lose less heat through sealed walls than exposed fires
        assertTrue(HeatMelt.roomWeatherEfficiency(WinterWeatherPhase.BLIZZARD, 0f, true) > blizzard);
    }

    @Test
    void flameSnuffChanceTargetsHeavySnowAndBlizzardsOnly() {
        assertEquals(0f, ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.CLEAR, 0f, false), 1e-4f);
        assertEquals(0f, ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.LIGHT_SNOW, 0f, false), 1e-4f);
        assertEquals(0f, ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.AFTER_BLIZZARD_CALM, 0f, false), 1e-4f);

        float heavyFlame = ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.HEAVY_SNOW, 0f, false);
        float heavyCampfire = ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.HEAVY_SNOW, 0f, true);
        float blizzardFlame = ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.BLIZZARD, 0f, false);
        float blizzardCampfire = ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.BLIZZARD, 0f, true);

        assertTrue(heavyFlame > heavyCampfire && heavyCampfire > 0f);
        assertTrue(blizzardFlame > heavyFlame);
        assertTrue(blizzardCampfire > heavyCampfire);
        assertTrue(ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.BLIZZARD_EASING, 0.2f, false) > 0f);
        assertEquals(0f, ChristmasSeasonManager.flameSnuffChance(WinterWeatherPhase.BLIZZARD_EASING, 0.7f, false), 1e-4f);
    }
}

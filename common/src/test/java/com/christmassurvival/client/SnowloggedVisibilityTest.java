package com.christmassurvival.client;

import com.christmassurvival.client.SnowloggedBlockEntityRenderer.PlantKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SnowloggedVisibilityTest {
    @Test
    void shortFlowersHideAsSoonAsSnowCoversThem() {
        for (int layers = 1; layers <= 8; layers++) {
            assertFalse(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.SHORT_FLOWER, layers),
                    "short flowers should be buried at layer " + layers);
        }
    }

    @Test
    void shortGrassShowsOnlyInOneLayerDusting() {
        assertTrue(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.SHORT_GRASS, 1));
        for (int layers = 2; layers <= 8; layers++) {
            assertFalse(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.SHORT_GRASS, layers),
                    "short grass should be buried at layer " + layers);
        }
    }

    @Test
    void woodyPlantsHideAtSixLayers() {
        for (int layers = 1; layers <= 5; layers++) {
            assertTrue(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.WOODY, layers),
                    "woody plants should show at layer " + layers);
        }
        for (int layers = 6; layers <= 8; layers++) {
            assertFalse(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.WOODY, layers),
                    "woody plants should bury at layer " + layers);
        }
    }

    @Test
    void tallPlantsHideOnlyAtFullSnowBlockAndFencesNeverHide() {
        for (int layers = 1; layers <= 7; layers++) {
            assertTrue(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.TALL_PLANT, layers));
        }
        assertFalse(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.TALL_PLANT, 8));

        for (int layers = 1; layers <= 8; layers++) {
            assertTrue(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.FENCE, layers));
        }
    }

    @Test
    void shortGrassInOneLayerSnowLeavesOnlyRareSmallClumps() {
        int size = 200;
        boolean[][] grid = new boolean[size][size];
        int visible = 0;
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                boolean shown = SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.SHORT_GRASS, 1, x, z);
                grid[x][z] = shown;
                if (shown) visible++;
                assertFalse(SnowloggedBlockEntityRenderer.shouldRenderContained(PlantKind.SHORT_GRASS, 2, x, z));
            }
        }
        double rate = visible / (double) (size * size);
        assertTrue(rate > 0.02 && rate < 0.14, "expected sparse visible rate, got " + rate);

        int withNeighbor = 0;
        for (int x = 1; x < size - 1; x++) {
            for (int z = 1; z < size - 1; z++) {
                if (!grid[x][z]) continue;
                if (grid[x - 1][z] || grid[x + 1][z] || grid[x][z - 1] || grid[x][z + 1]) {
                    withNeighbor++;
                }
            }
        }
        double clusterRate = withNeighbor / (double) visible;
        assertTrue(clusterRate > 0.55, "visible grass should form small clumps rather than isolated noise, got " + clusterRate);
    }
}

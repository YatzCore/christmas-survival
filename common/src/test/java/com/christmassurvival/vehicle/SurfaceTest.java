package com.christmassurvival.vehicle;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SurfaceTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void blueIceIsSlipperiestThenIceThenSnow() {
        assertEquals(Surface.BLUE_ICE, Surface.of(Blocks.BLUE_ICE.defaultBlockState()));
        assertEquals(Surface.ICE, Surface.of(Blocks.PACKED_ICE.defaultBlockState()));
        assertEquals(Surface.ICE, Surface.of(Blocks.ICE.defaultBlockState()));
        assertEquals(Surface.SNOW, Surface.of(Blocks.SNOW_BLOCK.defaultBlockState()));
    }

    @Test
    void snowLayerDepthSplitsSnowFromPowder() {
        assertEquals(Surface.SNOW, Surface.of(Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 5)));
        assertEquals(Surface.POWDER, Surface.of(Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 6)));
        assertEquals(Surface.POWDER, Surface.of(Blocks.POWDER_SNOW.defaultBlockState()));
    }

    @Test
    void snowyGrassRidesLikeSnow() {
        assertEquals(Surface.SNOW, Surface.of(Blocks.GRASS_BLOCK.defaultBlockState().setValue(BlockStateProperties.SNOWY, true)));
        assertEquals(Surface.SOIL, Surface.of(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertEquals(Surface.SOIL, Surface.of(Blocks.SAND.defaultBlockState()));
        assertEquals(Surface.HARD, Surface.of(Blocks.STONE.defaultBlockState()));
        assertEquals(Surface.HARD, Surface.of(Blocks.OAK_PLANKS.defaultBlockState()));
        assertEquals(Surface.WATER, Surface.of(Blocks.WATER.defaultBlockState()));
    }

    @Test
    void frictionOrderMatchesTheReworkTable() {
        // rework 2026-12-04: (viscous mu, constant c) per surface
        assertEquals(0.0003, Surface.BLUE_ICE.mu(), 1e-12);
        assertEquals(0.0004, Surface.BLUE_ICE.c(), 1e-12);
        assertEquals(0.0005, Surface.ICE.mu(), 1e-12);
        assertEquals(0.0008, Surface.ICE.c(), 1e-12);
        assertEquals(0.003, Surface.SNOW.mu(), 1e-12);
        assertEquals(0.004, Surface.SNOW.c(), 1e-12);
        assertEquals(0.02, Surface.POWDER.mu(), 1e-12);
        assertEquals(0.012, Surface.POWDER.c(), 1e-12);
        assertEquals(0.03, Surface.SOIL.mu(), 1e-12);
        assertEquals(0.02, Surface.SOIL.c(), 1e-12);
        assertEquals(0.05, Surface.HARD.mu(), 1e-12);
        assertEquals(0.03, Surface.HARD.c(), 1e-12);
        Surface[] order = {Surface.BLUE_ICE, Surface.ICE, Surface.SNOW, Surface.POWDER, Surface.SOIL, Surface.HARD};
        for (int i = 1; i < order.length; i++) {
            assertTrue(loss(order[i - 1]) < loss(order[i]), order[i - 1] + " vs " + order[i]);
        }
    }

    private static double loss(Surface s) {
        return s.mu() * 0.5 + s.c();
    }

    @Test
    void thinSnowOnTopDecidesTheSurface() {
        var layer1 = Blocks.SNOW.defaultBlockState();   // 1 layer: no collision, so the support is the block below
        assertEquals(Surface.SNOW, Surface.of(Blocks.STONE.defaultBlockState(), layer1));
        assertEquals(Surface.SNOW, Surface.of(Blocks.SAND.defaultBlockState(), layer1));
        assertEquals(Surface.POWDER, Surface.of(Blocks.STONE.defaultBlockState(), layer1.setValue(SnowLayerBlock.LAYERS, 7)));
        assertEquals(Surface.HARD, Surface.of(Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState()));
        assertEquals(Surface.ICE, Surface.of(Blocks.ICE.defaultBlockState(), Blocks.AIR.defaultBlockState()));
        assertTrue(Surface.isIceBlockClass(com.christmassurvival.block.GorkaIceBlock.class));
        assertTrue(Surface.isIceBlockClass(com.christmassurvival.block.GorkaIceSlabBlock.class));
        assertTrue(Surface.isIceBlockClass(com.christmassurvival.block.GorkaIceStairsBlock.class));
    }
}

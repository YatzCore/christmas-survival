package com.christmassurvival.wearable;

import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SweaterPatternTest {

    @Test
    void holdsAtMostThreeLayers() {
        SweaterPattern p = SweaterPattern.EMPTY;
        for (int i = 0; i < 3; i++) {
            p = p.withLayer(StencilPattern.SNOWFLAKE, DyeColor.WHITE);
            assertNotNull(p);
        }
        assertTrue(p.isFull());
        assertNull(p.withLayer(StencilPattern.CREEPER, DyeColor.GREEN));
        assertEquals(3, p.layerCount());
    }

    @Test
    void fullSetNeedsThreeMatchingLayers() {
        SweaterPattern two = SweaterPattern.EMPTY.withLayer(StencilPattern.KRAMPUS, DyeColor.RED)
                .withLayer(StencilPattern.KRAMPUS, DyeColor.BLACK);
        assertNull(two.fullSetPattern());
        SweaterPattern three = two.withLayer(StencilPattern.KRAMPUS, DyeColor.WHITE);
        assertEquals(StencilPattern.KRAMPUS, three.fullSetPattern());
        SweaterPattern mixed = two.withLayer(StencilPattern.REINDEER, DyeColor.WHITE);
        assertNull(mixed.fullSetPattern());
    }

    @Test
    void layersKeepTheirOrderAndColours() {
        SweaterPattern p = SweaterPattern.EMPTY.withLayer(StencilPattern.CHRISTMAS_TREE, DyeColor.GREEN)
                .withLayer(StencilPattern.SNOWFLAKE, DyeColor.LIGHT_BLUE);
        assertEquals(StencilPattern.CHRISTMAS_TREE, p.layers().get(0).pattern());
        assertEquals(DyeColor.LIGHT_BLUE, p.layers().get(1).color());
    }

    @Test
    void addingALayerDoesNotMutateTheOriginal() {
        SweaterPattern one = SweaterPattern.EMPTY.withLayer(StencilPattern.CREEPER, DyeColor.LIME);
        one.withLayer(StencilPattern.CREEPER, DyeColor.LIME);
        assertEquals(1, one.layerCount());
    }
}

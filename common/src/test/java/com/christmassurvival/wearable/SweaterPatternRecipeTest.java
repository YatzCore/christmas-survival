package com.christmassurvival.wearable;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Matching rules of the sweater + stencil + dye recipe, with vanilla stand-ins (leather tunic = sweater, paper = stencil). */
class SweaterPatternRecipeTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static SweaterPatternRecipe.Match scan(SweaterPattern existing, ItemStack... stacks) {
        List<ItemStack> grid = new ArrayList<>(Arrays.asList(stacks));
        while (grid.size() < 9) grid.add(ItemStack.EMPTY);
        return SweaterPatternRecipe.scan(grid,
                s -> s.is(Items.LEATHER_CHESTPLATE),
                s -> s.is(Items.PAPER) ? StencilPattern.CREEPER : null,
                s -> existing);
    }

    @Test
    void sweaterStencilAndDyeMatch() {
        var m = scan(SweaterPattern.EMPTY, new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.PAPER), new ItemStack(Items.LIME_DYE));
        assertNotNull(m);
        assertEquals(StencilPattern.CREEPER, m.pattern());
        assertEquals(DyeColor.LIME, m.color());
        assertEquals(1, m.stencilSlot());
    }

    @Test
    void anyMissingPartFails() {
        assertNull(scan(SweaterPattern.EMPTY, new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.PAPER)));
        assertNull(scan(SweaterPattern.EMPTY, new ItemStack(Items.PAPER), new ItemStack(Items.RED_DYE)));
        assertNull(scan(SweaterPattern.EMPTY, new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.RED_DYE)));
    }

    @Test
    void extrasOrDuplicatesFail() {
        assertNull(scan(SweaterPattern.EMPTY, new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.PAPER),
                new ItemStack(Items.RED_DYE), new ItemStack(Items.RED_DYE)));
        assertNull(scan(SweaterPattern.EMPTY, new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.PAPER),
                new ItemStack(Items.RED_DYE), new ItemStack(Items.STICK)));
    }

    @Test
    void aFullSweaterTakesNoMoreLayers() {
        SweaterPattern full = SweaterPattern.EMPTY.withLayer(StencilPattern.REINDEER, DyeColor.RED)
                .withLayer(StencilPattern.REINDEER, DyeColor.RED).withLayer(StencilPattern.REINDEER, DyeColor.RED);
        assertNull(scan(full, new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.PAPER), new ItemStack(Items.RED_DYE)));
    }
}

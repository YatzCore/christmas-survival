package com.christmassurvival.wearable;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class LightStrungRecipeTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    // stand-ins: a leather chestplate is "the chest wearable", a lantern is "the christmas lights"
    private static final Predicate<ItemStack> CHEST = s -> s.is(Items.LEATHER_CHESTPLATE);
    private static final Predicate<ItemStack> LIGHTS = s -> s.is(Items.LANTERN);

    private static List<ItemStack> grid(ItemStack... items) {
        ItemStack[] g = new ItemStack[9];
        Arrays.fill(g, ItemStack.EMPTY);
        System.arraycopy(items, 0, g, 0, items.length);
        return Arrays.asList(g);
    }

    @Test
    void chestPieceAndLightsMatchAnywhere() {
        assertEquals(0, LightStrungRecipe.scan(grid(new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LANTERN)),
                CHEST, LIGHTS, s -> false));
    }

    @Test
    void alreadyStrungPiecesDoNotMatch() {
        assertEquals(-1, LightStrungRecipe.scan(grid(new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LANTERN)),
                CHEST, LIGHTS, s -> true));
    }

    @Test
    void needsExactlyOneOfEach() {
        assertEquals(-1, LightStrungRecipe.scan(grid(new ItemStack(Items.LEATHER_CHESTPLATE)), CHEST, LIGHTS, s -> false));
        assertEquals(-1, LightStrungRecipe.scan(grid(new ItemStack(Items.LANTERN)), CHEST, LIGHTS, s -> false));
        assertEquals(-1, LightStrungRecipe.scan(grid(new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LANTERN),
                new ItemStack(Items.LANTERN)), CHEST, LIGHTS, s -> false));
    }

    @Test
    void strayItemsBreakTheMatch() {
        assertEquals(-1, LightStrungRecipe.scan(grid(new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LANTERN),
                new ItemStack(Items.STICK)), CHEST, LIGHTS, s -> false));
    }

    @Test
    void petCostumesCanAlsoBeStrungWithLights() {
        Predicate<ItemStack> chestOrCostume = s -> s.is(Items.LEATHER_CHESTPLATE) || s.is(Items.WHITE_WOOL);
        assertEquals(0, LightStrungRecipe.scan(grid(new ItemStack(Items.WHITE_WOOL), new ItemStack(Items.LANTERN)),
                chestOrCostume, LIGHTS, s -> false));
        assertEquals(-1, LightStrungRecipe.scan(grid(new ItemStack(Items.WHITE_WOOL), new ItemStack(Items.LANTERN)),
                chestOrCostume, LIGHTS, s -> true));
    }
}

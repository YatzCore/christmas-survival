package com.christmassurvival.registry;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.food.PechRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;

import java.util.function.Supplier;

/** The Russian stove's own cooking recipes ("christmassurvival:pech"); bound by each loader. */
public final class ModRecipeTypes {
    public static Supplier<RecipeType<PechRecipe>> PECH;
    public static Supplier<RecipeSerializer<PechRecipe>> PECH_SERIALIZER;

    private ModRecipeTypes() {}

    public static RecipeType<PechRecipe> createPechType() {
        String name = ChristmasSurvival.id("pech").toString();
        return new RecipeType<>() {
            @Override
            public String toString() {
                return name;
            }
        };
    }

    public static RecipeSerializer<PechRecipe> createPechSerializer() {
        return new SimpleCookingSerializer<>(PechRecipe::new, 400);
    }
}

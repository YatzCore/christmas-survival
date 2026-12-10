package com.christmassurvival.food;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.registry.ModRecipeTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** A dish that bakes only in a Russian stove (see PechBlockEntity), e.g. borscht or kasha in a clay pot. */
public class PechRecipe extends AbstractCookingRecipe {
    public PechRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int cookingTime) {
        super(ModRecipeTypes.PECH.get(), group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeTypes.PECH_SERIALIZER.get();
    }

    @Override
    public ItemStack getToastSymbol() {
        return ModItems.PECH != null ? new ItemStack(ModItems.PECH.get()) : ItemStack.EMPTY;
    }

    /** Not in the recipe book (it has no tab for the stove): you learn these from the stove itself. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}

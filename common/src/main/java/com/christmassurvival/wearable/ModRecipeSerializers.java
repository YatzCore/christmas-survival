package com.christmassurvival.wearable;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

import java.util.function.Supplier;

/** Code-driven crafting recipes of the wearables; bound by each loader. */
public final class ModRecipeSerializers {
    public static Supplier<RecipeSerializer<SweaterPatternRecipe>> SWEATER_PATTERN;
    public static Supplier<RecipeSerializer<PinTrinketRecipe>> PIN_TRINKET;
    public static Supplier<RecipeSerializer<UnpinTrinketRecipe>> UNPIN_TRINKET;
    public static Supplier<RecipeSerializer<LightStrungRecipe>> LIGHT_STRUNG;
    public static Supplier<RecipeSerializer<com.christmassurvival.gift.WrapGiftRecipe>> WRAP_GIFT;

    private ModRecipeSerializers() {}

    public static RecipeSerializer<SweaterPatternRecipe> createSweaterPattern() {
        return new SimpleCraftingRecipeSerializer<>(SweaterPatternRecipe::new);
    }

    public static RecipeSerializer<PinTrinketRecipe> createPinTrinket() {
        return new SimpleCraftingRecipeSerializer<>(PinTrinketRecipe::new);
    }

    public static RecipeSerializer<UnpinTrinketRecipe> createUnpinTrinket() {
        return new SimpleCraftingRecipeSerializer<>(UnpinTrinketRecipe::new);
    }

    public static RecipeSerializer<LightStrungRecipe> createLightStrung() {
        return new SimpleCraftingRecipeSerializer<>(LightStrungRecipe::new);
    }

    public static RecipeSerializer<com.christmassurvival.gift.WrapGiftRecipe> createWrapGift() {
        return new SimpleCraftingRecipeSerializer<>(com.christmassurvival.gift.WrapGiftRecipe::new);
    }
}

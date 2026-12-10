package com.christmassurvival.compat.jei;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** JEI category showing all 5 winter fish catches, required gear/baits, and water depth/weather conditions. */
public class IceFishingCategory extends AbstractRecipeCategory<IceFishingCategory.IceFishingRecipe> {
    public record IceFishingRecipe(
            List<ItemStack> gear,
            List<ItemStack> baits,
            List<ItemStack> iceBlocks,
            ItemStack catchItem,
            Component conditionNote
    ) {}

    public static final RecipeType<IceFishingRecipe> TYPE =
            RecipeType.create(ChristmasSurvival.MOD_ID, "ice_fishing", IceFishingRecipe.class);

    public IceFishingCategory(IGuiHelper guiHelper) {
        super(
                TYPE,
                Component.translatable("jei.christmassurvival.category.ice_fishing"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.ICE_FISHING_ROD.get())),
                156,
                54
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, IceFishingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 6, 8)
                .setStandardSlotBackground()
                .addItemStacks(recipe.gear());

        builder.addSlot(RecipeIngredientRole.INPUT, 28, 8)
                .setStandardSlotBackground()
                .addItemStacks(recipe.baits());

        builder.addSlot(RecipeIngredientRole.CATALYST, 50, 8)
                .setStandardSlotBackground()
                .addItemStacks(recipe.iceBlocks());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 126, 8)
                .setOutputSlotBackground()
                .addItemStack(recipe.catchItem());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, IceFishingRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(84, 9);
        builder.addText(recipe.conditionNote(), 148, 20)
                .setPosition(4, 32)
                .setColor(0xFF4A4A4A);
    }
}

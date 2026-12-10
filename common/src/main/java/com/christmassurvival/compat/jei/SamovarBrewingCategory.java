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

/** JEI category for boiling water in the Brass Samovar and pouring Samovar Tea into Ceramic Mugs. */
public class SamovarBrewingCategory extends AbstractRecipeCategory<SamovarBrewingCategory.SamovarRecipe> {
    public record SamovarRecipe(List<ItemStack> water, List<ItemStack> fuels, List<ItemStack> mug, ItemStack output) {}

    public static final RecipeType<SamovarRecipe> TYPE =
            RecipeType.create(ChristmasSurvival.MOD_ID, "samovar", SamovarRecipe.class);

    public SamovarBrewingCategory(IGuiHelper guiHelper) {
        super(
                TYPE,
                Component.translatable("jei.christmassurvival.category.samovar"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.SAMOVAR.get())),
                150,
                60
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SamovarRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 6, 8)
                .setStandardSlotBackground()
                .addItemStacks(recipe.water());

        builder.addSlot(RecipeIngredientRole.INPUT, 42, 8)
                .setStandardSlotBackground()
                .addItemStacks(recipe.fuels());

        builder.addSlot(RecipeIngredientRole.INPUT, 78, 8)
                .setStandardSlotBackground()
                .addItemStacks(recipe.mug());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 126, 8)
                .setOutputSlotBackground()
                .addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, SamovarRecipe recipe, IFocusGroup focuses) {
        builder.addRecipePlusSignWidget().setPosition(26, 10);
        builder.addRecipePlusSignWidget().setPosition(62, 10);
        builder.addAnimatedRecipeFlameWidget(300).setPosition(44, 28);
        builder.addAnimatedRecipeArrowWidget(600).setPosition(98, 9);

        builder.addText(Component.translatable("jei.christmassurvival.samovar.note"), 142, 12)
                .setPosition(4, 45)
                .setColor(0xFF555555);
    }
}

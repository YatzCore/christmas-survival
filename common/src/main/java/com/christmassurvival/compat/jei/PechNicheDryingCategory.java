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

/** JEI category for drying fruit and wet felt garments inside warm Pech niches (pechurki). */
public class PechNicheDryingCategory extends AbstractRecipeCategory<PechNicheDryingCategory.NicheDryingRecipe> {
    public record NicheDryingRecipe(ItemStack input, ItemStack output, int ticks) {}

    public static final RecipeType<NicheDryingRecipe> TYPE =
            RecipeType.create(ChristmasSurvival.MOD_ID, "pech_drying", NicheDryingRecipe.class);

    public PechNicheDryingCategory(IGuiHelper guiHelper) {
        super(
                TYPE,
                Component.translatable("jei.christmassurvival.category.pech_drying"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.DRIED_FRUIT.get())),
                132,
                50
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, NicheDryingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 12, 8)
                .setStandardSlotBackground()
                .addItemStack(recipe.input());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 96, 8)
                .setOutputSlotBackground()
                .addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, NicheDryingRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrowWidget(Math.max(40, recipe.ticks()))
                .setPosition(48, 9);
        int secs = Math.max(1, recipe.ticks() / 20);
        builder.addText(Component.translatable("jei.christmassurvival.pech_drying.note", secs), 120, 12)
                .setPosition(6, 33)
                .setColor(0xFF555555);
    }
}

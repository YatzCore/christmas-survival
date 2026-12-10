package com.christmassurvival.compat.jei;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.food.PechRecipe;
import com.christmassurvival.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** JEI category for dishes baked inside the Russian Stove (Pech) mouth. */
public class PechBakingCategory extends AbstractRecipeCategory<RecipeHolder<PechRecipe>> {
    public static final RecipeType<RecipeHolder<PechRecipe>> TYPE =
            RecipeType.createRecipeHolderType(ChristmasSurvival.id("pech"));

    public PechBakingCategory(IGuiHelper guiHelper) {
        super(
                TYPE,
                Component.translatable("jei.christmassurvival.category.pech"),
                guiHelper.createDrawableItemStack(new ItemStack(ModItems.PECH.get())),
                122,
                52
        );
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<PechRecipe> holder, IFocusGroup focuses) {
        PechRecipe recipe = holder.value();
        Minecraft mc = Minecraft.getInstance();
        RegistryAccess reg = mc.level != null ? mc.level.registryAccess() : RegistryAccess.EMPTY;

        builder.addSlot(RecipeIngredientRole.INPUT, 10, 8)
                .setStandardSlotBackground()
                .addIngredients(recipe.getIngredients().get(0));

        builder.addSlot(RecipeIngredientRole.OUTPUT, 86, 8)
                .setOutputSlotBackground()
                .addItemStack(recipe.getResultItem(reg));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<PechRecipe> holder, IFocusGroup focuses) {
        int cookTicks = Math.max(20, holder.value().getCookingTime());
        builder.addAnimatedRecipeFlameWidget(300)
                .setPosition(11, 29);
        builder.addAnimatedRecipeArrowWidget(cookTicks)
                .setPosition(44, 9);

        int secs = Math.max(1, cookTicks / 20);
        builder.addText(Component.translatable("jei.christmassurvival.pech.time", secs), 84, 12)
                .setPosition(34, 34)
                .setColor(0xFF555555);
    }
}

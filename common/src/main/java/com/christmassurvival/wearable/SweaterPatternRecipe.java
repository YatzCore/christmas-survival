package com.christmassurvival.wearable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Ugly Sweater + sweater stencil + any dye: adds one pattern layer (max 3) and hands the stencil back. */
public class SweaterPatternRecipe extends CustomRecipe {
    public record Match(int sweaterSlot, int stencilSlot, StencilPattern pattern, DyeColor color) {}

    public SweaterPatternRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Exactly one sweater (with room for a layer), one stencil and one dye, nothing else; else null. */
    @Nullable
    public static Match scan(List<ItemStack> grid, Predicate<ItemStack> isSweater,
                             Function<ItemStack, StencilPattern> stencilOf, Function<ItemStack, SweaterPattern> patternOf) {
        int sweater = -1, stencil = -1;
        StencilPattern pattern = null;
        DyeColor color = null;
        for (int i = 0; i < grid.size(); i++) {
            ItemStack stack = grid.get(i);
            if (stack.isEmpty()) continue;
            StencilPattern p;
            if (isSweater.test(stack)) {
                if (sweater >= 0) return null;
                sweater = i;
            } else if ((p = stencilOf.apply(stack)) != null) {
                if (stencil >= 0) return null;
                stencil = i;
                pattern = p;
            } else if (stack.getItem() instanceof DyeItem dye) {
                if (color != null) return null;
                color = dye.getDyeColor();
            } else {
                return null;
            }
        }
        if (sweater < 0 || stencil < 0 || color == null) return null;
        SweaterPattern existing = patternOf.apply(grid.get(sweater));
        if (existing != null && existing.isFull()) return null;
        return new Match(sweater, stencil, pattern, color);
    }

    @Nullable
    private static Match scan(CraftingInput input) {
        return scan(input.items(),
                s -> s.is(ModWearables.UGLY_SWEATER.get()),
                s -> s.getItem() instanceof StencilItem st ? st.getPattern() : null,
                s -> s.getOrDefault(ModDataComponents.SWEATER_PATTERN.get(), SweaterPattern.EMPTY));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return scan(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Match m = scan(input);
        if (m == null) return ItemStack.EMPTY;
        ItemStack out = input.getItem(m.sweaterSlot()).copyWithCount(1);
        SweaterPattern next = out.getOrDefault(ModDataComponents.SWEATER_PATTERN.get(), SweaterPattern.EMPTY)
                .withLayer(m.pattern(), m.color());
        if (next == null) return ItemStack.EMPTY;
        out.set(ModDataComponents.SWEATER_PATTERN.get(), next);
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        Match m = scan(input);
        if (m != null) remaining.set(m.stencilSlot(), input.getItem(m.stencilSlot()).copyWithCount(1));
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SWEATER_PATTERN.get();
    }
}

package com.christmassurvival.gift;

import com.christmassurvival.wearable.ModRecipeSerializers;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Shapeless recipe: 1 sealed PlayerGiftBoxItem + 1 WrappingPaperItem -> disguised Wrapped Gift.
 * Works in both the 2x2 player inventory grid and a 3x3 crafting table.
 */
public class WrapGiftRecipe extends CustomRecipe {
    public WrapGiftRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack box = ItemStack.EMPTY;
        ItemStack paper = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof PlayerGiftBoxItem) {
                if (!box.isEmpty() || !PlayerGiftBoxItem.isSealed(s)) return false;
                box = s;
            } else if (s.getItem() instanceof WrappingPaperItem) {
                if (!paper.isEmpty()) return false;
                paper = s;
            } else {
                return false;
            }
        }
        return !box.isEmpty() && !paper.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack box = ItemStack.EMPTY;
        WrappingPaperItem paperItem = null;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof PlayerGiftBoxItem) {
                box = s;
            } else if (s.getItem() instanceof WrappingPaperItem wp) {
                paperItem = wp;
            }
        }
        if (box.isEmpty() || paperItem == null) return ItemStack.EMPTY;
        ItemStack result = box.copyWithCount(1);
        GiftPayload payload = PlayerGiftBoxItem.getPayload(result);
        PlayerGiftBoxItem.setPayload(result, payload.withWrapStyle(paperItem.getWrapStyle()));
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.WRAP_GIFT.get();
    }
}

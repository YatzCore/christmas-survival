package com.christmassurvival.wearable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A single pinned armor piece: one trinket comes off per craft (it lands in the armor's grid slot), the
 * armor keeps the rest. Cursed (Curse of Binding) trinkets never come off.
 */
public class UnpinTrinketRecipe extends CustomRecipe {
    private record Match(int armorSlot, TrinketPinning.UnpinResult result) {}

    public UnpinTrinketRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Nullable
    private static Match scan(CraftingInput input) {
        int armor = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (armor >= 0) return null;
            armor = i;
        }
        if (armor < 0) return null;
        PinnedTrinkets pins = PinnedTrinkets.of(input.getItem(armor));
        if (pins.isEmpty()) return null;
        TrinketPinning.UnpinResult r = TrinketPinning.unpinOne(pins, TrinketPinning.CURSED);
        return r == null ? null : new Match(armor, r);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return scan(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Match m = scan(input);
        if (m == null) return ItemStack.EMPTY;
        ItemStack out = input.getItem(m.armorSlot()).copyWithCount(1);
        TrinketPinning.store(out, m.result().remaining());
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        Match m = scan(input);
        if (m != null) remaining.set(m.armorSlot(), m.result().removed());
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.UNPIN_TRINKET.get();
    }
}

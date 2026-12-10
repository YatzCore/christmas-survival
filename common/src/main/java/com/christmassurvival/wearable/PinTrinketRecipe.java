package com.christmassurvival.wearable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Armor + a compatible trinket: the trinket is pinned on (replacing, and returning, one of the same category). */
public class PinTrinketRecipe extends CustomRecipe {
    private record Match(int armorSlot, int trinketSlot, TrinketPinning.PinResult result) {}

    public PinTrinketRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Nullable
    private static Match scan(CraftingInput input) {
        int armor = -1, trinket = -1;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof TrinketItem) {
                if (trinket >= 0) return null;
                trinket = i;
            } else if (TrinketPinning.pinnableSlot(s) != null) {
                if (armor >= 0) return null;
                armor = i;
            } else {
                return null;
            }
        }
        if (armor < 0 || trinket < 0) return null;
        ItemStack armorStack = input.getItem(armor);
        ItemStack trinketStack = input.getItem(trinket);
        EquipmentSlot slot = TrinketPinning.pinnableSlot(armorStack);
        TrinketPinning.PinResult r = TrinketPinning.pin(PinnedTrinkets.of(armorStack), slot,
                ((TrinketItem) trinketStack.getItem()).getSlot(), trinketStack, TrinketPinning.CURSED);
        return r == null ? null : new Match(armor, trinket, r);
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
        TrinketPinning.store(out, m.result().pins());
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        Match m = scan(input);
        if (m != null && !m.result().displaced().isEmpty()) remaining.set(m.trinketSlot(), m.result().displaced());
        return remaining;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.PIN_TRINKET.get();
    }
}

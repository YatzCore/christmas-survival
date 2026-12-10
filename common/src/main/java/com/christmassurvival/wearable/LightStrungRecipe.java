package com.christmassurvival.wearable;

import com.christmassurvival.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Predicate;

/** A chest wearable + Christmas Lights: wraps the piece in a string of bulbs (it can then be linked to a light group). */
public class LightStrungRecipe extends CustomRecipe {
    public LightStrungRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** The slot of the (not yet strung) chest piece when the grid holds exactly it and one string of lights; else -1. */
    public static int scan(List<ItemStack> grid, Predicate<ItemStack> isChest, Predicate<ItemStack> isLights,
                           Predicate<ItemStack> isStrung) {
        int chest = -1, lights = -1;
        for (int i = 0; i < grid.size(); i++) {
            ItemStack stack = grid.get(i);
            if (stack.isEmpty()) continue;
            if (isChest.test(stack)) {
                if (chest >= 0) return -1;
                chest = i;
            } else if (isLights.test(stack)) {
                if (lights >= 0) return -1;
                lights = i;
            } else {
                return -1;
            }
        }
        if (chest < 0 || lights < 0 || isStrung.test(grid.get(chest))) return -1;
        return chest;
    }

    private static int scan(CraftingInput input) {
        return scan(input.items(),
                s -> (s.getItem() instanceof WearableItem w && w.getType() == ArmorItem.Type.CHESTPLATE)
                        || (s.getItem() instanceof PetGearItem pg && pg.getKind().isCostume()),
                s -> s.is(ModItems.CHRISTMAS_LIGHTS.get()),
                s -> Boolean.TRUE.equals(s.get(ModDataComponents.LIGHT_STRUNG.get())));
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return scan(input) >= 0;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        int slot = scan(input);
        if (slot < 0) return ItemStack.EMPTY;
        ItemStack out = input.getItem(slot).copyWithCount(1);
        out.set(ModDataComponents.LIGHT_STRUNG.get(), true);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.LIGHT_STRUNG.get();
    }
}

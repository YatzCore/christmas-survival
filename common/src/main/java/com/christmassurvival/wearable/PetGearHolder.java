package com.christmassurvival.wearable;

import net.minecraft.world.item.ItemStack;

/** Duck interface mixed into TamableAnimal and AbstractHorse: synced, saved pet-gear (and costume) slots. */
public interface PetGearHolder {
    ItemStack christmassurvival$getPetGear();

    void christmassurvival$setPetGear(ItemStack stack);

    default ItemStack christmassurvival$getPetCostume() {
        return ItemStack.EMPTY;
    }

    default void christmassurvival$setPetCostume(ItemStack stack) {}
}

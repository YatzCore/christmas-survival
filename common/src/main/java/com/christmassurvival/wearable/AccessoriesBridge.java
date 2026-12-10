package com.christmassurvival.wearable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Hook for the optional Accessories mod. The default does nothing; {@code AccessoriesCompat} installs a
 * real implementation at init only when that mod is loaded, so its classes are never touched otherwise.
 */
public interface AccessoriesBridge {
    AccessoriesBridge NONE = new AccessoriesBridge() {};

    default boolean isEquipped(LivingEntity entity, Item item) {
        return false;
    }

    /** Wearable stacks the entity has in Accessories slots. */
    default List<ItemStack> equipped(LivingEntity entity) {
        return List.of();
    }

    /** True when Accessories renders its own slots (so our layer must not draw those stacks again). */
    default boolean rendersOwnSlots() {
        return false;
    }
}

package com.christmassurvival.vehicle;

import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Predicate;

/**
 * Crafting a vehicle into a bigger one (sled into sleigh, sleigh into chest sleigh) keeps what was put on it: the
 * dye colour, tied-on Sled Bells and an anvil name are copied from the vehicle in the grid to the result.
 */
public final class VehicleUpgrade {
    private VehicleUpgrade() {}

    /** The components that carry over. */
    public static List<DataComponentType<?>> carried() {
        return List.of(DataComponents.DYED_COLOR, ModDataComponents.SLED_BELLS.get(), DataComponents.CUSTOM_NAME);
    }

    /** Whether a grid stack is the vehicle being upgraded (any sled-family item). */
    public static boolean isVehicle(ItemStack stack) {
        return stack.getItem() instanceof SledItem;
    }

    /**
     * {@code result} with each of {@code types} copied from the first stack in {@code grid} that {@code isVehicle}
     * accepts. A component the vehicle lacks is left as the result has it.
     */
    public static ItemStack carryOver(List<ItemStack> grid, ItemStack result, Predicate<ItemStack> isVehicle,
                                      List<DataComponentType<?>> types) {
        for (ItemStack stack : grid) {
            if (!stack.isEmpty() && isVehicle.test(stack)) {
                for (DataComponentType<?> type : types) copy(type, stack, result);
                break;
            }
        }
        return result;
    }

    private static <T> void copy(DataComponentType<T> type, ItemStack from, ItemStack to) {
        T value = from.get(type);
        if (value != null) to.set(type, value);
    }
}

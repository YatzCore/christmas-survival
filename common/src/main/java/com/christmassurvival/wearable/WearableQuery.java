package com.christmassurvival.wearable;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The one place every effect asks "is this entity wearing X?": armor slots, trinkets pinned onto
 * armor, and Accessories slots (when that mod is installed).
 */
public final class WearableQuery {
    public static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static AccessoriesBridge bridge = AccessoriesBridge.NONE;

    private WearableQuery() {}

    public static void setBridge(AccessoriesBridge newBridge) {
        bridge = newBridge == null ? AccessoriesBridge.NONE : newBridge;
    }

    public static AccessoriesBridge bridge() {
        return bridge;
    }

    public static boolean wears(LivingEntity entity, Item item) {
        if (entity == null || item == null) return false;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            if (stack.is(item) || PinnedTrinkets.of(stack).contains(item)) return true;
        }
        return bridge.isEquipped(entity, item);
    }

    public static boolean wears(LivingEntity entity, ModWearables.Ref<?> ref) {
        return wears(entity, ref.get());
    }

    /** The worn stack of {@code item} (armor slot, pin or accessory), or EMPTY. */
    public static ItemStack find(LivingEntity entity, Item item) {
        for (ItemStack stack : allWorn(entity, true)) {
            if (stack.is(item)) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack find(LivingEntity entity, ModWearables.Ref<?> ref) {
        return find(entity, ref.get());
    }

    /** Pieces of {@code set} worn in the four armor slots (pins and accessories do not count). */
    public static int setPieces(LivingEntity entity, WearableSet set) {
        int n = 0;
        for (EquipmentSlot slot : ARMOR) {
            if (entity.getItemBySlot(slot).getItem() instanceof WearableItem w && w.getSet() == set) n++;
        }
        return n;
    }

    public static boolean fullSet(LivingEntity entity, WearableSet set) {
        return setPieces(entity, set) == 4;
    }

    /**
     * Every worn wearable stack: armor-slot wearables (and the sack), trinkets pinned on any armor piece,
     * and, if {@code includeAccessories}, stacks in Accessories slots.
     */
    public static List<ItemStack> allWorn(LivingEntity entity, boolean includeAccessories) {
        List<ItemStack> out = new ArrayList<>(6);
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof WearableItem || stack.getItem() instanceof SantasSackItem) out.add(stack);
            PinnedTrinkets pins = stack.get(ModDataComponents.PINNED_TRINKETS.get());
            if (pins != null) out.addAll(pins.stacks());
        }
        if (includeAccessories) out.addAll(bridge.equipped(entity));
        return out;
    }

    public static List<ItemStack> allWorn(LivingEntity entity) {
        return allWorn(entity, true);
    }
}

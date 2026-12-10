package com.christmassurvival.fishing;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

/**
 * The tackle fitted to an ice fishing rod, kept on the rod itself in the vanilla container component: slot 0 holds
 * one lure, slot 1 a stack of bait.
 */
public final class RodTackle {
    public static final int LURE = 0;
    public static final int BAIT = 1;
    public static final int SLOTS = 2;

    private RodTackle() {}

    /** Copies of what is fitted: [lure, bait]. */
    public static NonNullList<ItemStack> read(ItemStack rod) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemContainerContents contents = rod.get(DataComponents.CONTAINER);
        if (contents != null) contents.copyInto(items);
        return items;
    }

    public static void write(ItemStack rod, List<ItemStack> items) {
        boolean empty = items.stream().allMatch(ItemStack::isEmpty);
        if (empty) rod.remove(DataComponents.CONTAINER);
        else rod.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    public static ItemStack lureStack(ItemStack rod) {
        return read(rod).get(LURE);
    }

    public static ItemStack baitStack(ItemStack rod) {
        return read(rod).get(BAIT);
    }

    public static FishingLure lure(ItemStack rod) {
        return FishingLure.fromStack(lureStack(rod));
    }

    public static FishingBait bait(ItemStack rod) {
        return FishingBait.fromStack(baitStack(rod));
    }

    public static boolean acceptsLure(ItemStack stack) {
        return FishingLure.fromStack(stack) != FishingLure.NONE;
    }

    public static boolean acceptsBait(ItemStack stack) {
        return FishingBait.fromStack(stack) != FishingBait.NONE;
    }

    /** Uses up one piece of bait from the rod (a fish took it). */
    public static void consumeBait(ItemStack rod) {
        NonNullList<ItemStack> items = read(rod);
        ItemStack bait = items.get(BAIT);
        if (bait.isEmpty()) return;
        bait.shrink(1);
        write(rod, items);
    }

    /** Hands everything on the rod back to the player (inventory, or dropped at their feet) and clears the rod. */
    public static void giveBack(Player player, ItemStack rod) {
        NonNullList<ItemStack> items = read(rod);
        rod.remove(DataComponents.CONTAINER);
        giveAll(player, items);
    }

    public static void giveAll(Player player, List<ItemStack> items) {
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            if (!player.getInventory().add(s)) player.drop(s, false);
        }
    }
}

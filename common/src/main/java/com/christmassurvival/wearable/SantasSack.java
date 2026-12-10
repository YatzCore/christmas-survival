package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Opening Santa's Sack and packing items into a worn sack. Contents live in vanilla DataComponents.CONTAINER. */
public final class SantasSack {
    private SantasSack() {}

    /** No nesting: sacks, shulker boxes and anything else that refuses to sit inside container items. */
    public static boolean canStore(ItemStack stack) {
        return stack.isEmpty() || stack.getItem().canFitInsideContainerItems();
    }

    /** Packs {@code gift} into {@code contents} (merging first, then empty slots); returns what did not fit. */
    public static ItemStack insert(NonNullList<ItemStack> contents, ItemStack gift) {
        ItemStack left = gift.copy();
        if (left.isEmpty() || !canStore(left)) return left;
        for (ItemStack slot : contents) {
            if (left.isEmpty()) break;
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, left) && slot.getCount() < slot.getMaxStackSize()) {
                int move = Math.min(left.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(move);
                left.shrink(move);
            }
        }
        for (int i = 0; i < contents.size() && !left.isEmpty(); i++) {
            if (contents.get(i).isEmpty()) {
                int move = Math.min(left.getCount(), left.getMaxStackSize());
                contents.set(i, left.split(move));
            }
        }
        return left;
    }

    public static NonNullList<ItemStack> contents(ItemStack sack) {
        NonNullList<ItemStack> items = NonNullList.withSize(SantasSackItem.SIZE, ItemStack.EMPTY);
        sack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void store(ItemStack sack, NonNullList<ItemStack> items) {
        sack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    public static void openFromHand(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp)) return;
        open(sp, sp.getItemInHand(hand), lockedSlotFor(hand, sp.getInventory().selected));
    }

    /** The inventory index of the hand holding the sack (the selected hotbar slot, or the offhand). */
    public static int lockedSlotFor(InteractionHand hand, int selectedHotbarSlot) {
        return hand == InteractionHand.MAIN_HAND ? selectedHotbarSlot : net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND;
    }

    /** The keybind: opens the sack worn on the chest (or in the Accessories back slot). */
    public static void openWorn(ServerPlayer player) {
        ItemStack sack = WearableQuery.find(player, ModWearables.SANTAS_SACK);
        if (!sack.isEmpty()) open(player, sack, -1);
    }

    private static void open(ServerPlayer player, ItemStack sack, int lockedSlot) {
        if (!(sack.getItem() instanceof SantasSackItem)) return;
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.6f, 0.8f);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new SantasSackMenu(id, inventory, sack, lockedSlot),
                Component.translatable("container.christmassurvival.santas_sack")));
    }

    /** Morning gifts go straight into a worn sack. Returns what did not fit (to be delivered as usual). */
    public static ItemStack giftToWornSack(ServerPlayer player, ItemStack gift) {
        ItemStack sack = WearableQuery.find(player, ModWearables.SANTAS_SACK);
        if (sack.isEmpty() || gift.isEmpty()) return gift;
        NonNullList<ItemStack> items = contents(sack);
        ItemStack left = insert(items, gift);
        if (left.getCount() != gift.getCount()) {
            store(sack, items);
            player.displayClientMessage(Component.translatable("message.christmassurvival.sack_gift")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.ITALIC), true);
        }
        return left;
    }
}

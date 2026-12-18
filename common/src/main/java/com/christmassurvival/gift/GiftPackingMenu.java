package com.christmassurvival.gift;

import com.christmassurvival.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Container menu for packing items or hazard catalysts into an unsealed PlayerGiftBoxItem.
 * Always declares 9 packing slots + 36 player inventory slots; for Paper tier, slots 1..8 are inactive.
 * Locks the held gift box slot so it cannot be moved or dropped while packing.
 */
public class GiftPackingMenu extends AbstractContainerMenu {
    public static final int MAX_PACK_SLOTS = 9;
    public static final int PLAYER_INV_Y = 104;

    private final SimpleContainer packContainer = new SimpleContainer(MAX_PACK_SLOTS);
    private final Inventory playerInventory;
    private final ItemStack boxStack;
    private final int lockedSlot;
    private final GiftBoxTier tier;
    private boolean sealedAndClosed = false;

    /** Client constructor used by MenuType. */
    public GiftPackingMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, findHeldBox(playerInventory), findHeldBoxSlot(playerInventory), detectTier(findHeldBox(playerInventory)));
    }

    /** Server constructor. */
    public GiftPackingMenu(int containerId, Inventory playerInventory, ItemStack boxStack, int lockedSlot, GiftBoxTier tier) {
        super(ModMenus.GIFT_PACKING.get(), containerId);
        this.playerInventory = playerInventory;
        this.boxStack = boxStack;
        this.lockedSlot = lockedSlot;
        this.tier = tier;

        int activeSlots = tier.getItemSlots();
        // Packing slots (indices 0..8)
        for (int i = 0; i < MAX_PACK_SLOTS; i++) {
            int col = i % 3;
            int row = i / 3;
            int x = (activeSlots == 1 && i == 0) ? 38 : (20 + col * 18);
            int y = (activeSlots == 1 && i == 0) ? 36 : (18 + row * 18);
            boolean active = i < activeSlots;
            this.addSlot(new PackingSlot(packContainer, i, x, y, active));
        }

        // Player inventory (3 rows of 9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        // Player hotbar (9 slots)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, PLAYER_INV_Y + 58));
        }
    }

    private static ItemStack findHeldBox(Inventory inv) {
        ItemStack main = inv.getSelected();
        if (main.getItem() instanceof PlayerGiftBoxItem) return main;
        ItemStack off = inv.player.getOffhandItem();
        if (off.getItem() instanceof PlayerGiftBoxItem) return off;
        return ItemStack.EMPTY;
    }

    private static int findHeldBoxSlot(Inventory inv) {
        if (inv.getSelected().getItem() instanceof PlayerGiftBoxItem) return inv.selected;
        if (inv.player.getOffhandItem().getItem() instanceof PlayerGiftBoxItem) return Inventory.SLOT_OFFHAND;
        return -1;
    }

    private static GiftBoxTier detectTier(ItemStack stack) {
        if (stack.getItem() instanceof PlayerGiftBoxItem boxItem) {
            return boxItem.getTier();
        }
        return GiftBoxTier.PAPER;
    }

    public GiftBoxTier getTier() {
        return tier;
    }

    public GiftPayload getInitialPayload() {
        return PlayerGiftBoxItem.getPayload(boxStack);
    }

    public boolean hasAnyItem() {
        for (int i = 0; i < tier.getItemSlots(); i++) {
            if (!packContainer.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    /**
     * If the box is Iron/Reinforced and contains exactly ONE non-empty slot holding a valid hazard catalyst,
     * returns that GiftHazardType; otherwise null.
     */
    @Nullable
    public GiftHazardType detectHazardCatalyst() {
        if (!tier.allowsAnyHazard()) return null;
        ItemStack single = ItemStack.EMPTY;
        for (int i = 0; i < tier.getItemSlots(); i++) {
            ItemStack s = packContainer.getItem(i);
            if (!s.isEmpty()) {
                if (!single.isEmpty()) return null; // More than 1 slot filled -> normal multi-item gift
                single = s;
            }
        }
        if (single.isEmpty()) return null;
        return GiftCaptureRules.hazardFromCatalyst(tier, single);
    }

    /** Saves draft To/Note labels onto an unsealed box (so players can pre-label before catching a mob/hazard). */
    public void saveDraftLabels(String recipient, String note) {
        if (sealedAndClosed || boxStack.isEmpty()) return;
        GiftPayload current = PlayerGiftBoxItem.getPayload(boxStack);
        if (current.sealed()) return;
        String cleanTo = GiftPayload.sanitize(recipient, GiftPayload.MAX_RECIPIENT_LENGTH);
        String cleanNote = GiftPayload.sanitize(note, GiftPayload.MAX_NOTE_LENGTH);
        if (!cleanTo.equals(current.recipientName()) || !cleanNote.equals(current.note())) {
            PlayerGiftBoxItem.setPayload(boxStack, GiftPayload.draftLabels(cleanTo, cleanNote));
        }
    }

    /** Seals the gift box on the server with either the packed items or armed hazard. */
    public boolean sealGift(ServerPlayer player, String recipient, String note, boolean armAsHazard) {
        if (sealedAndClosed || !stillValid(player)) return false;
        if (!hasAnyItem()) return false;

        GiftHazardType hazard = armAsHazard ? detectHazardCatalyst() : null;
        GiftPayload sealed;
        if (hazard != null) {
            sealed = GiftPayload.ofHazard(
                    hazard,
                    player.getUUID(),
                    player.getName().getString(),
                    recipient,
                    note
            );
            packContainer.clearContent();
            if (hazard.returnsEmptyBucket()) {
                ItemStack emptyBucket = new ItemStack(Items.BUCKET);
                if (!player.getInventory().add(emptyBucket)) {
                    player.drop(emptyBucket, false);
                }
            }
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.GIFT_TRAP_SET);
        } else {
            List<ItemStack> items = new ArrayList<>();
            boolean hasFruitcake = false;
            boolean hasCursedCoal = false;
            for (int i = 0; i < tier.getItemSlots(); i++) {
                ItemStack s = packContainer.getItem(i);
                if (!s.isEmpty() && GiftCaptureRules.canStoreItem(s)) {
                    if (com.christmassurvival.registry.ModItems.FRUITCAKE != null
                            && s.is(com.christmassurvival.registry.ModItems.FRUITCAKE.get())) {
                        hasFruitcake = true;
                    }
                    if (com.christmassurvival.registry.ModItems.CURSED_COAL != null
                            && s.is(com.christmassurvival.registry.ModItems.CURSED_COAL.get())) {
                        hasCursedCoal = true;
                    }
                    items.add(s.copy());
                }
            }
            if (items.isEmpty()) return false;
            if (hasFruitcake) {
                com.christmassurvival.karma.KarmaManager.recordDeed(player, com.christmassurvival.karma.DeedType.REGIFT_FRUITCAKE);
            }
            if (hasCursedCoal) {
                com.christmassurvival.karma.KarmaManager.recordDeed(player, com.christmassurvival.karma.DeedType.REGIFT_COAL);
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.REGIFT_COAL);
            }
            sealed = GiftPayload.ofItems(
                    items,
                    player.getUUID(),
                    player.getName().getString(),
                    recipient,
                    note
            );
            packContainer.clearContent();
        }

        PlayerGiftBoxItem.setPayload(boxStack, sealed);
        this.sealedAndClosed = true;

        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 1.15f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.5f, 1.5f);
        player.displayClientMessage(Component.translatable("message.christmassurvival.gift_sealed").withStyle(ChatFormatting.GREEN), true);
        player.closeContainer();
        return true;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (lockedSlot >= 0) {
            if (slotId >= 0 && slotId < this.slots.size()) {
                Slot slot = this.slots.get(slotId);
                if (slot.container == this.playerInventory && slot.getContainerSlot() == lockedSlot) return;
            }
            if (clickType == ClickType.SWAP && button == lockedSlot) return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        int activeSlots = tier.getItemSlots();
        if (index < MAX_PACK_SLOTS) {
            // Move from packing area to player inventory
            if (!this.moveItemStackTo(stack, MAX_PACK_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Move from player inventory to active packing slots
            if (!GiftCaptureRules.canStoreItem(stack)) {
                return ItemStack.EMPTY;
            }
            if (!this.moveItemStackTo(stack, 0, activeSlots, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        if (boxStack.isEmpty() || !(boxStack.getItem() instanceof PlayerGiftBoxItem)) return false;
        if (PlayerGiftBoxItem.isSealed(boxStack)) return false;
        if (lockedSlot >= 0) {
            return player.getInventory().getItem(lockedSlot) == boxStack;
        }
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // If player closed without sealing, return all items cleanly!
        if (!sealedAndClosed && !player.level().isClientSide()) {
            this.clearContainer(player, packContainer);
        }
    }

    private static final class PackingSlot extends Slot {
        private final boolean active;

        PackingSlot(Container container, int slot, int x, int y, boolean active) {
            super(container, slot, x, y);
            this.active = active;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return active && GiftCaptureRules.canStoreItem(stack);
        }
    }
}

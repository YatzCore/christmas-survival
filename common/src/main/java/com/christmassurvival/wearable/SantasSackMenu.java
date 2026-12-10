package com.christmassurvival.wearable;

import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Santa's Sack: a plain 9x3 chest screen (vanilla GENERIC_9x3, so no screen to register). Container slots
 * refuse sacks and shulker boxes; when opened from the hand, that hotbar slot is locked so the sack itself
 * cannot be moved, dropped or swapped while open. Contents are written back to the sack on every change.
 */
public class SantasSackMenu extends ChestMenu {
    private final ItemStack sack;
    private final int lockedSlot;
    private final Inventory inventory;

    public SantasSackMenu(int id, Inventory inventory, ItemStack sack, int lockedSlot) {
        super(MenuType.GENERIC_9x3, id, inventory, new SackContainer(sack), 3);
        this.sack = sack;
        this.lockedSlot = lockedSlot;
        this.inventory = inventory;
    }

    @Override
    protected Slot addSlot(Slot slot) {
        if (slot.container instanceof SackContainer) {
            return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return SantasSack.canStore(stack);
                }
            });
        }
        return super.addSlot(slot);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (lockedSlot >= 0) {
            if (slotId >= 0 && slotId < this.slots.size()) {
                Slot slot = this.slots.get(slotId);
                if (slot.container == this.inventory && slot.getContainerSlot() == lockedSlot) return;
            }
            if (clickType == ClickType.SWAP && button == lockedSlot) return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean stillValid(Player player) {
        if (sack.isEmpty() || !(sack.getItem() instanceof SantasSackItem)) return false;
        if (lockedSlot >= 0) return player.getInventory().getItem(lockedSlot) == sack;
        return WearableQuery.find(player, ModWearables.SANTAS_SACK) == sack;
    }

    /** A 27-slot container backed by the sack's CONTAINER component. */
    static final class SackContainer extends SimpleContainer {
        private final ItemStack sack;

        SackContainer(ItemStack sack) {
            super(SantasSackItem.SIZE);
            this.sack = sack;
            NonNullList<ItemStack> items = SantasSack.contents(sack);
            for (int i = 0; i < items.size(); i++) this.setItem(i, items.get(i));
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return SantasSack.canStore(stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (sack == null) return; // during construction
            NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
            for (int i = 0; i < items.size(); i++) items.set(i, getItem(i));
            SantasSack.store(sack, items);
        }
    }
}

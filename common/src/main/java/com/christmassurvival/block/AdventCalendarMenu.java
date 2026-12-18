package com.christmassurvival.block;

import com.christmassurvival.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 24-slot owner packing container for customizing multiplayer Advent Calendar doors. */
public class AdventCalendarMenu extends AbstractContainerMenu {
    public static final int DOORS = AdventCalendarBlockEntity.DOOR_COUNT;
    private final Container container;

    public AdventCalendarMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(DOORS), BlockPos.ZERO);
    }

    public AdventCalendarMenu(int containerId, Inventory playerInventory, Container container, BlockPos pos) {
        super(ModMenus.ADVENT_CALENDAR.get(), containerId);
        this.container = container;
        container.startOpen(playerInventory.player);

        // 4 rows × 6 columns = 24 doors
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 6; col++) {
                this.addSlot(new Slot(container, row * 6 + col, 35 + col * 18, 17 + row * 18));
            }
        }
        int invY = 104;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, invY + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack out = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack cur = slot.getItem();
            out = cur.copy();
            if (index < DOORS) {
                if (!this.moveItemStackTo(cur, DOORS, this.slots.size(), true)) return ItemStack.EMPTY;
            } else if (!this.moveItemStackTo(cur, 0, DOORS, false)) {
                return ItemStack.EMPTY;
            }
            if (cur.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return out;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}

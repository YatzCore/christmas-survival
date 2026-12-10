package com.christmassurvival.fishing;

import com.christmassurvival.registry.ModMenus;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The rod's tackle box: a lure slot and a bait slot over the player's inventory. Whatever is put in is written onto
 * the rod at once. The rod being edited cannot be picked up, swapped or moved while the screen is open.
 *
 * <p>The rod is found the same way on both sides: the main hand if it holds an ice fishing rod, else the offhand.
 */
public class RodTackleMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176, HEIGHT = 148;
    public static final int LURE_X = 62, LURE_Y = 30;
    public static final int BAIT_X = 98, BAIT_Y = 30;
    public static final int PLAYER_INV_Y = 66;
    private static final int OFFHAND = 40;

    private final Inventory inv;
    private final SimpleContainer tackle = new SimpleContainer(RodTackle.SLOTS);
    /** The inventory slot holding the rod: the selected hotbar slot, or 40 for the offhand. */
    private final int rodSlot;
    private final ItemStack rod;
    private boolean loading;

    public RodTackleMenu(int id, Inventory inv) {
        super(ModMenus.ROD_TACKLE.get(), id);
        this.inv = inv;
        Player player = inv.player;
        if (player.getMainHandItem().getItem() instanceof IceFishingRodItem) {
            this.rodSlot = inv.selected;
            this.rod = player.getMainHandItem();
        } else {
            this.rodSlot = OFFHAND;
            this.rod = player.getOffhandItem();
        }

        loading = true;
        NonNullList<ItemStack> fitted = RodTackle.read(rod);
        for (int i = 0; i < RodTackle.SLOTS; i++) tackle.setItem(i, fitted.get(i));
        loading = false;
        tackle.addListener(c -> save());

        addSlot(new TackleSlot(tackle, RodTackle.LURE, LURE_X, LURE_Y));
        addSlot(new TackleSlot(tackle, RodTackle.BAIT, BAIT_X, BAIT_Y));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            int index = col;
            addSlot(index == rodSlot ? new LockedSlot(inv, index, 8 + col * 18, PLAYER_INV_Y + 58)
                    : new Slot(inv, index, 8 + col * 18, PLAYER_INV_Y + 58));
        }
    }

    private void save() {
        if (loading || inv.player.level().isClientSide()) return;
        NonNullList<ItemStack> items = NonNullList.withSize(RodTackle.SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < RodTackle.SLOTS; i++) items.set(i, tackle.getItem(i).copy());
        RodTackle.write(rod, items);
    }

    public ItemStack rod() {
        return rod;
    }

    private static final class TackleSlot extends Slot {
        TackleSlot(SimpleContainer c, int i, int x, int y) {
            super(c, i, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() == RodTackle.LURE ? RodTackle.acceptsLure(stack) : RodTackle.acceptsBait(stack);
        }

        @Override
        public int getMaxStackSize() {
            return getContainerSlot() == RodTackle.LURE ? 1 : super.getMaxStackSize();
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return getContainerSlot() == RodTackle.LURE ? 1 : super.getMaxStackSize(stack);
        }
    }

    /** The rod's own slot: shown, but not to be touched while its tackle is open. */
    private static final class LockedSlot extends Slot {
        LockedSlot(Inventory inv, int i, int x, int y) {
            super(inv, i, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (type == ClickType.SWAP && (button == rodSlot || button == OFFHAND)) return;
        if (slotId >= 0 && slotId < slots.size() && slots.get(slotId) instanceof LockedSlot) return;
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || slot instanceof LockedSlot) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int invStart = RodTackle.SLOTS, invEnd = slots.size();
        if (index < invStart) {
            if (!moveItemStackTo(stack, invStart, invEnd, true)) return ItemStack.EMPTY;
        } else if (RodTackle.acceptsLure(stack)) {
            if (!moveItemStackTo(stack, RodTackle.LURE, RodTackle.LURE + 1, false)) return ItemStack.EMPTY;
        } else if (RodTackle.acceptsBait(stack)) {
            if (!moveItemStackTo(stack, RodTackle.BAIT, RodTackle.BAIT + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack now = rodSlot == OFFHAND ? player.getOffhandItem() : inv.getItem(rodSlot);
        return now == rod && !rod.isEmpty();
    }
}

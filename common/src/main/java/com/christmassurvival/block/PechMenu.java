package com.christmassurvival.block;

import com.christmassurvival.registry.ModMenus;
import com.christmassurvival.wearable.WetClothes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The stove's interface: four pots in the mouth, the firewood below it and the two drying niches on its sides, with
 * the fire, the masonry's warmth, the draught and the house temperature synced as data.
 */
public class PechMenu extends AbstractContainerMenu {
    /** Slot positions (top-left of the 16 px item), in the order of the stove's slots. The GUI art uses the same table. */
    public static final int[][] SLOT_XY = {{53, 31}, {71, 31}, {89, 31}, {107, 31}, {80, 70}, {17, 39}, {143, 39}};
    public static final int PLAYER_INV_Y = 110;
    public static final int WIDTH = 176, HEIGHT = 192;
    private static final int STOVE = PechBlockEntity.SLOTS, INV_END = STOVE + 36;

    private final Container stove;
    private final ContainerData data;
    private final Level level;

    /** Client constructor. */
    public PechMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(PechBlockEntity.SLOTS), new SimpleContainerData(PechBlockEntity.DATA));
    }

    public PechMenu(int id, Inventory inv, Container stove, ContainerData data) {
        super(ModMenus.PECH.get(), id);
        checkContainerSize(stove, PechBlockEntity.SLOTS);
        checkContainerDataCount(data, PechBlockEntity.DATA);
        this.stove = stove;
        this.data = data;
        this.level = inv.player.level();
        for (int i = 0; i < PechBlockEntity.SLOTS; i++) {
            addSlot(new StoveSlot(stove, i, SLOT_XY[i][0], SLOT_XY[i][1], level));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, PLAYER_INV_Y + 58));
        addDataSlots(data);
    }

    /** What goes into a stove slot: something that cooks (one per pot), firewood, or something to dry. */
    public static boolean accepts(Level level, int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot < PechBlockEntity.OVEN) return PechBlockEntity.cookable(level, stack);
        if (slot == PechBlockEntity.FUEL) return PechBlock.fuelTicksFor(stack) > 0;
        return PechBlockEntity.dryable(stack);
    }

    private static final class StoveSlot extends Slot {
        private final Level level;

        StoveSlot(Container c, int i, int x, int y, Level level) {
            super(c, i, x, y);
            this.level = level;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return accepts(level, getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            int i = getContainerSlot();
            if (i < PechBlockEntity.OVEN) return 1;
            if (i >= PechBlockEntity.NICHE && WetClothes.isWet(stack)) return 1;
            return super.getMaxStackSize(stack);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            if (getContainerSlot() < PechBlockEntity.OVEN
                    && com.christmassurvival.registry.ModItems.BORSCHT != null
                    && stack.is(com.christmassurvival.registry.ModItems.BORSCHT.get())) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.PECH_BAKE_BORSCHT);
            } else if (getContainerSlot() >= PechBlockEntity.NICHE && !stack.isEmpty() && !WetClothes.isWet(stack)) {
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.DRY_CLOTHES);
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < STOVE) {
            if (!moveItemStackTo(stack, STOVE, INV_END, true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (accepts(level, PechBlockEntity.FUEL, stack)) moved = moveItemStackTo(stack, PechBlockEntity.FUEL, PechBlockEntity.FUEL + 1, false);
            if (!moved && accepts(level, 0, stack)) moved = moveItemStackTo(stack, 0, PechBlockEntity.OVEN, false);
            if (!moved && accepts(level, PechBlockEntity.NICHE, stack)) {
                moved = moveItemStackTo(stack, PechBlockEntity.NICHE, PechBlockEntity.NICHE + PechBlockEntity.NICHES, false);
            }
            if (!moved) {
                if (index < STOVE + 27) {
                    if (!moveItemStackTo(stack, STOVE + 27, INV_END, false)) return ItemStack.EMPTY;
                } else if (!moveItemStackTo(stack, STOVE, STOVE + 27, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stove.stillValid(player);
    }

    // ---- synced values ------------------------------------------------------------------------------------

    public int fuelTicks() {
        return data.get(0);
    }

    public int heat() {
        return data.get(1);
    }

    public com.christmassurvival.thermal.ChimneyTrace.Draught draught() {
        var all = com.christmassurvival.thermal.ChimneyTrace.Draught.values();
        int i = data.get(2);
        return all[Math.max(0, Math.min(all.length - 1, i))];
    }

    public int draughtLength() {
        return data.get(3);
    }

    /** The house temperature, or NaN before the first scan. */
    public float roomC() {
        int c = data.get(4);
        return c == -999 ? Float.NaN : c;
    }

    public com.christmassurvival.thermal.RoomScan.Seal seal() {
        var all = com.christmassurvival.thermal.RoomScan.Seal.values();
        int i = data.get(5);
        return all[Math.max(0, Math.min(all.length - 1, i))];
    }

    /** 0..1 of this slot's job (cooking, drying). */
    public float progress(int slot) {
        int total = Math.max(1, data.get(6 + PechBlockEntity.SLOTS + slot));
        return Math.min(1f, data.get(6 + slot) / (2f * total));
    }

    public boolean done(int slot) {
        return (data.get(6 + 2 * PechBlockEntity.SLOTS) & (1 << slot)) != 0;
    }

    public ItemStack stack(int slot) {
        return stove.getItem(slot);
    }
}

package com.christmassurvival.sculpt;

import com.christmassurvival.item.CarvingChiselItem;
import com.christmassurvival.registry.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Simple Mode Winter Sculpting Menu: insert Ice or Snow blocks, pick a preset sculpture motif,
 * and take the crafted statue or Carved Ice Lantern.
 */
public class SculptingMenu extends AbstractContainerMenu {
    public static final int WIDTH = 282, HEIGHT = 228;
    public static final int INPUT_X = 193, INPUT_Y = 149;
    public static final int OUTPUT_X = 244, OUTPUT_Y = 149;
    public static final int PLAYER_INV_X = 12, PLAYER_INV_Y = 145;
    private static final int OFFHAND = 40;

    private final Inventory inv;
    private final SculptingRecipes.Material material;
    private final int chiselSlot;
    private final ItemStack chiselStack;
    private long lastSound = Long.MIN_VALUE;
    private final SimpleContainer io = new SimpleContainer(2);
    private final ContainerData data = new SimpleContainerData(1); // [selectedIndex]
    private final List<SculptingRecipes.Entry> recipes;

    public SculptingMenu(int id, Inventory inv) {
        super(ModMenus.SCULPTING.get(), id);
        this.inv = inv;
        Player p = inv.player;
        if (p.getMainHandItem().getItem() instanceof CarvingChiselItem c) {
            this.chiselSlot = inv.selected;
            this.chiselStack = p.getMainHandItem();
            this.material = c.material();
        } else if (p.getOffhandItem().getItem() instanceof CarvingChiselItem c) {
            this.chiselSlot = OFFHAND;
            this.chiselStack = p.getOffhandItem();
            this.material = c.material();
        } else {
            this.chiselSlot = -1;
            this.chiselStack = ItemStack.EMPTY;
            this.material = SculptingRecipes.Material.ICE;
        }
        this.recipes = SculptingRecipes.forMaterial(this.material);
        this.data.set(0, 0);

        this.addSlot(new Slot(io, 0, INPUT_X, INPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SculptingRecipes.acceptsMaterial(material, stack);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                refreshResult();
            }
        });
        this.addSlot(new Slot(io, 1, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return stillValid(player) && available() > 0 && !getItem().isEmpty();
            }

            @Override
            public void onTake(Player player, ItemStack taken) {
                SculptingRecipes.Entry e = activeRecipe();
                if (e != null) {
                    io.getItem(0).shrink(e.cost());
                    if (!player.level().isClientSide()) {
                        if (lastSound != player.level().getGameTime()) {
                            lastSound = player.level().getGameTime();
                            player.level().playSound(null, player.blockPosition(),
                                    material == SculptingRecipes.Material.ICE ? SoundEvents.GLASS_HIT : SoundEvents.SNOW_PLACE,
                                    SoundSource.PLAYERS, 0.7f, 1.3f);
                        }
                        if (player instanceof ServerPlayer sp && !chiselStack.isEmpty()) {
                            chiselStack.hurtAndBreak(1, sp, chiselSlot == OFFHAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
                        }
                    }
                }
                refreshResult();
                super.onTake(player, taken);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, PLAYER_INV_X + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            int idx = col;
            addSlot(new Slot(inv, idx, PLAYER_INV_X + idx * 18, PLAYER_INV_Y + 58) {
                @Override
                public boolean mayPickup(Player player) {
                    return idx != chiselSlot;
                }
            });
        }
        addDataSlots(data);
        refreshResult();
    }

    public SculptingRecipes.Material material() {
        return material;
    }

    public List<SculptingRecipes.Entry> recipes() {
        return recipes;
    }

    public int selectedIndex() {
        return data.get(0);
    }

    public int indexFor(int pattern, SculptingRecipes.Size size) {
        for (int i = 0; i < recipes.size(); i++) {
            var recipe = recipes.get(i);
            if (recipe.pattern() == pattern && (recipe.lantern() || recipe.size() == size)) return i;
        }
        return -1;
    }

    public SculptingRecipes.Entry activeRecipe() {
        int i = data.get(0);
        if (i < 0 || i >= recipes.size()) return null;
        return recipes.get(i);
    }

    public void selectRecipe(int index) {
        if (index >= 0 && index < recipes.size()) {
            data.set(0, index);
            refreshResult();
            broadcastChanges();
        }
    }

    /** One output per take, including each iteration of vanilla shift-click. */
    public int available() {
        var recipe = activeRecipe();
        var input = io.getItem(0);
        if (recipe == null || !SculptingRecipes.acceptsMaterial(material, input) || chiselSlot < 0) return 0;
        var tool = inv.getItem(chiselSlot);
        if (tool.isEmpty() || !tool.is(chiselStack.getItem())) return 0;
        int crafts = input.getCount() / recipe.cost();
        if (inv.player.getAbilities().instabuild || !tool.isDamageableItem()) return crafts;
        return Math.min(crafts, Math.max(0, tool.getMaxDamage() - tool.getDamageValue()));
    }

    private void refreshResult() {
        io.setItem(1, available() > 0 ? activeRecipe().result().get() : ItemStack.EMPTY);
    }

    @Override
    public boolean stillValid(Player player) {
        return chiselSlot >= 0 && !chiselStack.isEmpty() && player == inv.player
                && (chiselSlot == OFFHAND || inv.selected == chiselSlot)
                && (player.level().isClientSide() || inv.getItem(chiselSlot) == chiselStack);
    }

    @Override
    public void clicked(int index, int button, ClickType type, Player player) {
        if (type == ClickType.SWAP && button == chiselSlot) return;
        super.clicked(index, button, type, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot != getSlot(1) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 1) {
            if (!moveItemStackTo(stack, 2, 38, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, copy);
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.SCULPTURE_CARVED);
        } else if (index == 0) {
            if (!moveItemStackTo(stack, 2, 38, false)) return ItemStack.EMPTY;
        } else if (SculptingRecipes.acceptsMaterial(material, stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Slot 1 is a derived preview, never an owned item.
        io.removeItemNoUpdate(1);
        if (!player.level().isClientSide()) clearContainer(player, io);
    }
}

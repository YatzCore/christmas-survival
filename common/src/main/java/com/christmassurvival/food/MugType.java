package com.christmassurvival.food;

import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Placeable mug variants supported inside a {@link com.christmassurvival.block.MugClusterBlock}.
 */
public enum MugType {
    EMPTY("empty"),
    HOT_COCOA("hot_cocoa"),
    MARSHMALLOW_COCOA("marshmallow_cocoa"),
    MULLED_CIDER("mulled_cider"),
    PEPPERMINT_TEA("peppermint_tea"),
    EGGNOG("eggnog"),
    SAMOVAR_TEA("samovar_tea");

    private final String id;

    MugType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean isDrinkable() {
        return this != EMPTY;
    }

    public boolean isSteaming() {
        return this != EMPTY;
    }

    public static MugType byId(String id) {
        if (id == null) return EMPTY;
        for (MugType t : values()) {
            if (t.id.equals(id)) return t;
        }
        return EMPTY;
    }

    @Nullable
    public static MugType fromItem(Item item) {
        if (item == null) return null;
        if (ModItems.CERAMIC_MUG != null && item == ModItems.CERAMIC_MUG.get()) return EMPTY;
        if (ModItems.HOT_COCOA != null && item == ModItems.HOT_COCOA.get()) return HOT_COCOA;
        if (ModItems.MARSHMALLOW_COCOA != null && item == ModItems.MARSHMALLOW_COCOA.get()) return MARSHMALLOW_COCOA;
        if (ModItems.MULLED_CIDER != null && item == ModItems.MULLED_CIDER.get()) return MULLED_CIDER;
        if (ModItems.PEPPERMINT_TEA != null && item == ModItems.PEPPERMINT_TEA.get()) return PEPPERMINT_TEA;
        if (ModItems.EGGNOG != null && item == ModItems.EGGNOG.get()) return EGGNOG;
        if (ModItems.SAMOVAR_TEA != null && item == ModItems.SAMOVAR_TEA.get()) return SAMOVAR_TEA;
        return null;
    }

    public Item toItem() {
        return switch (this) {
            case EMPTY -> ModItems.CERAMIC_MUG.get();
            case HOT_COCOA -> ModItems.HOT_COCOA.get();
            case MARSHMALLOW_COCOA -> ModItems.MARSHMALLOW_COCOA.get();
            case MULLED_CIDER -> ModItems.MULLED_CIDER.get();
            case PEPPERMINT_TEA -> ModItems.PEPPERMINT_TEA.get();
            case EGGNOG -> ModItems.EGGNOG.get();
            case SAMOVAR_TEA -> ModItems.SAMOVAR_TEA.get();
        };
    }

    public ItemStack toItemStack() {
        return new ItemStack(toItem());
    }

    /**
     * Drinks this mug off a table, applying its exact FoodProperties (nutrition, saturation, potion effects)
     * plus WarmDrinkItem / SamovarTeaItem warmth, sound, spiked-eggnog, banya, and pryanik-bonus logic.
     */
    public void drink(ServerPlayer player, Level level, BlockPos pos) {
        if (!isDrinkable()) return;
        Item item = toItem();
        FoodProperties food = item.components().get(DataComponents.FOOD);
        if (food != null) {
            player.getFoodData().eat(food);
            for (FoodProperties.PossibleEffect pe : food.effects()) {
                if (level.random.nextFloat() < pe.probability()) {
                    player.addEffect(pe.effect());
                }
            }
        }
        if (item instanceof WarmDrinkItem warmDrink) {
            warmDrink.applyDrinkEffects(level, player);
        }
    }
}

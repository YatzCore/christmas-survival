package com.christmassurvival.garland;

import com.christmassurvival.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** The three holiday strand types that can drape freely point-to-point across open air. */
public enum StrandKind {
    LIGHTS("lights", () -> ModItems.CHRISTMAS_LIGHTS.get(), 0.0f, SoundEvents.GLASS_PLACE, SoundEvents.GLASS_BREAK),
    GARLAND("garland", () -> ModItems.CHRISTMAS_GARLAND.get(), -0.045f, SoundEvents.GRASS_PLACE, SoundEvents.GRASS_BREAK),
    TINSEL("tinsel", () -> ModItems.CHRISTMAS_TINSEL.get(), 0.045f, SoundEvents.WOOL_PLACE, SoundEvents.WOOL_BREAK);

    private final String id;
    private final Supplier<Item> itemSupplier;
    private final float layerYOffset;
    private final SoundEvent placeSound;
    private final SoundEvent breakSound;

    StrandKind(String id, Supplier<Item> itemSupplier, float layerYOffset, SoundEvent placeSound, SoundEvent breakSound) {
        this.id = id;
        this.itemSupplier = itemSupplier;
        this.layerYOffset = layerYOffset;
        this.placeSound = placeSound;
        this.breakSound = breakSound;
    }

    public String id() {
        return id;
    }

    public Item item() {
        return itemSupplier.get();
    }

    /** Small vertical separation so Lights + Garland + Tinsel layered on the same posts never z-fight. */
    public float layerYOffset() {
        return layerYOffset;
    }

    public SoundEvent placeSound() {
        return placeSound;
    }

    public SoundEvent breakSound() {
        return breakSound;
    }

    @Nullable
    public static StrandKind fromItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (StrandKind kind : values()) {
            if (stack.is(kind.item())) return kind;
        }
        return null;
    }

    public static StrandKind byId(String id) {
        for (StrandKind kind : values()) {
            if (kind.id.equals(id)) return kind;
        }
        return GARLAND;
    }
}

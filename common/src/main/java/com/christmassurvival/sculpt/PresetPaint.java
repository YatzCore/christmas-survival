package com.christmassurvival.sculpt;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.BitSet;

/** Immutable, in sorted surface-cell order. A large sculpture has one shared design, even in its dropped item. */
public final class PresetPaint {
    public static final PresetPaint EMPTY = new PresetPaint(null);
    private static final String KEY = "PresetPaint";
    private final byte[] colors;

    private PresetPaint(byte[] colors) { this.colors = colors; }

    public Pigment at(int slot) {
        return colors == null ? Pigment.CLEAR : Pigment.read(colors[slot]);
    }

    public PresetPaint apply(PresetSurface model, BitSet mask, Pigment pigment) {
        byte[] result = null;
        for (int i = mask.nextSetBit(0); i >= 0; i = mask.nextSetBit(i+1)) {
            int slot = model.slot(i);
            if (at(slot) == pigment) continue;
            if (result == null) result = colors == null ? new byte[model.count()] : colors.clone();
            result[slot] = (byte) pigment.ordinal();
        }
        if (result == null) return this;
        for (byte value : result) if (value != 0) return new PresetPaint(result);
        return EMPTY;
    }

    public void save(CompoundTag tag) {
        if (colors == null) tag.remove(KEY);
        else tag.putByteArray(KEY, colors.clone());
    }

    public ItemStack attach(ItemStack stack) {
        if (colors != null) CustomData.update(DataComponents.CUSTOM_DATA, stack, this::save);
        return stack;
    }

    public static PresetPaint read(CompoundTag tag, SculptingRecipes.Motif motif) {
        byte[] data = tag.getByteArray(KEY);
        if (data.length == 0 || data.length != PresetSurface.of(motif).count()) return EMPTY;
        for (byte value : data) if (Pigment.read(value).ordinal() != value) return EMPTY;
        return new PresetPaint(data.clone());
    }
}

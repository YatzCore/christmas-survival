package com.christmassurvival.gift;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Decorative wrapping paper style applied to a sealed gift box.
 * When non-NONE, completely disguises the box's material tier visually, in name/tooltip, and when shaken.
 */
public enum GiftWrapStyle implements StringRepresentable {
    NONE("none", 0),
    RED("red", 1),
    GREEN("green", 2),
    BLUE("blue", 3),
    GOLD("gold", 4);

    public static final Codec<GiftWrapStyle> CODEC = StringRepresentable.fromEnum(GiftWrapStyle::values);

    private final String id;
    private final int index;

    GiftWrapStyle(String id, int index) {
        this.id = id;
        this.index = index;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getId() {
        return id;
    }

    public int getIndex() {
        return index;
    }

    public boolean isWrapped() {
        return this != NONE;
    }

    public static GiftWrapStyle byId(String id) {
        if (id == null) return NONE;
        String lower = id.toLowerCase(Locale.ROOT);
        for (GiftWrapStyle style : values()) {
            if (style.id.equals(lower)) {
                return style;
            }
        }
        return NONE;
    }

    public static GiftWrapStyle byIndex(int index) {
        for (GiftWrapStyle style : values()) {
            if (style.index == index) {
                return style;
            }
        }
        return NONE;
    }
}

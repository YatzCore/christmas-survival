package com.christmassurvival.lights;

import net.minecraft.util.StringRepresentable;

/** Garland controller modes, like a real fairy-light controller's mode button. */
public enum LightMode implements StringRepresentable {
    STEADY("steady"),
    TWINKLE("twinkle"),
    CHASE("chase"),
    FADE("fade"),
    WAVES("waves"),
    FLASH("flash"),
    CYCLE("cycle"),
    COMBO("combo");

    private final String id;

    LightMode(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String translationKey() {
        return "gui.christmassurvival.controller.mode." + id;
    }

    public static LightMode byId(String id) {
        for (LightMode m : values()) {
            if (m.id.equals(id)) return m;
        }
        return STEADY;
    }
}

package com.christmassurvival.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** How much real (vanilla) light a controlled garland or tree casts. Unlinked lights stay FULL. */
public enum LightPower implements StringRepresentable {
    OFF("off"),
    DIM("dim"),
    FULL("full");

    /** Block state property on wall lights, the tree and its parts. Defaults to FULL. */
    public static final EnumProperty<LightPower> PROPERTY = EnumProperty.create("power", LightPower.class);

    private final String id;

    LightPower(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}

package com.christmassurvival.wearable;

/** Four-piece armor sets with a set bonus. */
public enum WearableSet {
    NONE,
    SANTA,
    KRAMPUS;

    public String tooltipKey() {
        return "tooltip.christmassurvival.set." + name().toLowerCase(java.util.Locale.ROOT);
    }
}

package com.christmassurvival.thermal;

import net.minecraft.nbt.CompoundTag;

/**
 * Per-entity thermal state for the custom Frost Creep &amp; Hearth Glow system.
 * Ranges: frost [0..100], hearthGlow [0..100], soaked [0..100].
 */
public final class ThermalState {
    public float frost;
    public float hearthGlow;
    public float soaked;
    public boolean crystallized;
    public int thawGraceTicks;

    public ThermalState() {}

    public ThermalState(float frost, float hearthGlow, float soaked, boolean crystallized, int thawGraceTicks) {
        this.frost = clamp0100(frost);
        this.hearthGlow = clamp0100(hearthGlow);
        this.soaked = clamp0100(soaked);
        this.crystallized = crystallized;
        this.thawGraceTicks = Math.max(0, thawGraceTicks);
    }

    public FrostStage stage() {
        return FrostStage.fromFrost(frost);
    }

    public boolean isZero() {
        return frost <= 0.001f && hearthGlow <= 0.001f && soaked <= 0.001f && !crystallized && thawGraceTicks <= 0;
    }

    public ThermalState copy() {
        return new ThermalState(frost, hearthGlow, soaked, crystallized, thawGraceTicks);
    }

    public void clamp() {
        frost = clamp0100(frost);
        hearthGlow = clamp0100(hearthGlow);
        soaked = clamp0100(soaked);
        if (thawGraceTicks < 0) thawGraceTicks = 0;
    }

    public static float clamp0100(float value) {
        if (Float.isNaN(value) || value <= 0f) return 0f;
        if (value >= 100f) return 100f;
        return value;
    }

    public void saveToTag(CompoundTag tag) {
        tag.putFloat("Frost", frost);
        tag.putFloat("HearthGlow", hearthGlow);
        tag.putFloat("Soaked", soaked);
        tag.putBoolean("Crystallized", crystallized);
        tag.putInt("ThawGrace", thawGraceTicks);
    }

    public void loadFromTag(CompoundTag tag) {
        frost = clamp0100(tag.getFloat("Frost"));
        hearthGlow = clamp0100(tag.getFloat("HearthGlow"));
        soaked = clamp0100(tag.getFloat("Soaked"));
        crystallized = tag.getBoolean("Crystallized");
        thawGraceTicks = Math.max(0, tag.getInt("ThawGrace"));
    }

    public enum FrostStage {
        NONE(0f),
        CHILLED(25f),
        RIMED(60f),
        FROSTBOUND(95f);

        private final float minFrost;

        FrostStage(float minFrost) {
            this.minFrost = minFrost;
        }

        public float getMinFrost() {
            return minFrost;
        }

        public static FrostStage fromFrost(float frost) {
            if (frost >= FROSTBOUND.minFrost) return FROSTBOUND;
            if (frost >= RIMED.minFrost) return RIMED;
            if (frost >= CHILLED.minFrost) return CHILLED;
            return NONE;
        }
    }
}

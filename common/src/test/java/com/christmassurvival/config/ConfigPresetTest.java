package com.christmassurvival.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfigPresetTest {
    @Test
    void defaultsAreBalancedWinter() {
        assertEquals(ConfigPreset.BALANCED_WINTER, ConfigPreset.matching(new ModConfig()));
    }

    @Test
    void eachPresetMatchesItselfAfterApplying() {
        for (ConfigPreset p : ConfigPreset.values()) {
            ModConfig c = new ModConfig();
            p.applyTo(c);
            assertEquals(p, ConfigPreset.matching(c), p.name());
            assertEquals(p.name(), c.preset);
        }
    }

    @Test
    void presetsKeepUnrelatedSettings() {
        ModConfig c = new ModConfig();
        c.treeSearchRadius = 30;
        c.showThermalHud = false;
        ConfigPreset.HARSH_SURVIVAL.applyTo(c);
        assertEquals(30, c.treeSearchRadius);
        assertFalse(c.showThermalHud);
        ConfigPreset.BALANCED_WINTER.applyTo(c);
        assertEquals(1.0f, c.frostBuildupMultiplier);
    }

    @Test
    void cozyAndDecorativeTurnTheDangerOff() {
        ModConfig c = new ModConfig();
        ConfigPreset.COZY_BUILDER.applyTo(c);
        assertFalse(c.frostDamageEnabled);
        assertFalse(c.enableEvilSnowmanRaids);
        assertFalse(c.blizzardsEnabled);
        ConfigPreset.PURELY_DECORATIVE.applyTo(c);
        assertFalse(c.thermalSystemEnabled);
        assertFalse(c.karmaSystemEnabled);
    }

    @Test
    void copyIsIndependent() {
        ModConfig c = new ModConfig();
        ModConfig d = c.copy();
        d.maxSnowLayers = 3;
        assertEquals(15, c.maxSnowLayers);
    }
}

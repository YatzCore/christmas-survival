package com.christmassurvival.config;

import java.util.function.Consumer;

/**
 * One-click playstyles. Each starts from the defaults (Balanced Winter) and changes only what makes it what it
 * is; client-only comfort settings (HUDs, sound, fog) are left as the player set them, except where a preset is
 * about them (Cozy's gentle snow thins the whiteout).
 */
public enum ConfigPreset {
    /** The mod with a lighter touch: winter is there, but slower to bite and blizzards come less often. */
    NORMAL(c -> {
        c.frostBuildupMultiplier = 0.75f;
        c.blizzardIntervalDays = 6;
        c.maxSnowLayers = 10;
        c.snowDepthMultiplier = 0.85f;
        c.fishingBiteSpeedMultiplier = 1.2f;
    }),
    /** Build in peace: the cold is only cosy, nothing raids or blows up your build, snow stays gentle. */
    COZY_BUILDER(c -> {
        c.frostDamageEnabled = false;
        c.frostBuildupMultiplier = 0.4f;
        c.coldWaterFreezingEnabled = false;
        c.enableEvilSnowmanRaids = false;
        c.enableKrampusRaid = false;
        c.cursedCoalBreaksBlocks = false;
        c.blizzardsEnabled = false;
        c.maxSnowLayers = 3;
        c.snowDepthMultiplier = 0.6f;
        c.blizzardFogIntensity = 0.5f;
        c.morozBlizzardChance = 0f;
        c.fishingBiteSpeedMultiplier = 2.0f;
        c.fishingTugDifficultyMultiplier = 0.6f;
        c.iceHoleRefreezeEnabled = false;
        c.trophyFishChanceMultiplier = 1.5f;
        c.karmaLossMultiplier = 0.5f;
    }),
    /** The default: the winter as the mod was made. */
    BALANCED_WINTER(c -> {}),
    /** A winter that wants you dead: frostbite fast, snow deep, blizzards often, trophy fish fight hard. */
    HARSH_SURVIVAL(c -> {
        c.frostBuildupMultiplier = 1.6f;
        c.blizzardIntervalDays = 2;
        c.maxSnowLayers = 15;
        c.snowDepthMultiplier = 1.4f;
        c.morozBlizzardChance = 0.08f;
        c.fishingBiteSpeedMultiplier = 0.8f;
        c.fishingTugDifficultyMultiplier = 1.5f;
        c.trophyFishChanceMultiplier = 0.75f;
        c.karmaLossMultiplier = 1.25f;
        c.giftLootScale = 0.8f;
    }),
    /** Just the festive things: trees, lights, food, wearables and sleds. Every survival mechanic is off. */
    PURELY_DECORATIVE(c -> {
        c.thermalSystemEnabled = false;
        c.frostDamageEnabled = false;
        c.coldWaterFreezingEnabled = false;
        c.mobCrystalFreezingEnabled = false;
        c.karmaSystemEnabled = false;
        c.enableEvilSnowmanRaids = false;
        c.enableKrampusRaid = false;
        c.cursedCoalBreaksBlocks = false;
        c.blizzardsEnabled = false;
        c.morozBlizzardChance = 0f;
        c.realisticSnowPhysics = false;
        c.realisticIcePhysics = false;
        c.maxSnowLayers = 2;
        c.blizzardFogIntensity = 0.4f;
        c.iceHoleRefreezeEnabled = false;
        c.santaImpostorPenalty = false;
    });

    public static final String CUSTOM = "CUSTOM";

    /** Every setting a preset may change (the rest, like delivery radii and the season mode, is kept). */
    private static final String[] PRESET_FIELDS = {
            "frostBuildupMultiplier", "frostDamageEnabled", "coldWaterFreezingEnabled", "mobCrystalFreezingEnabled",
            "thermalSystemEnabled", "karmaSystemEnabled", "enableEvilSnowmanRaids", "enableKrampusRaid",
            "cursedCoalBreaksBlocks", "blizzardsEnabled", "blizzardIntervalDays", "morozBlizzardChance",
            "realisticSnowPhysics", "realisticIcePhysics", "maxSnowLayers", "snowDepthMultiplier", "fishingBiteSpeedMultiplier",
            "fishingTugDifficultyMultiplier", "iceHoleRefreezeEnabled", "trophyFishChanceMultiplier",
            "karmaGainMultiplier", "karmaLossMultiplier", "giftLootScale", "santaImpostorPenalty",
    };

    private final Consumer<ModConfig> changes;

    ConfigPreset(Consumer<ModConfig> changes) {
        this.changes = changes;
    }

    /** Sets every preset-governed value on {@code target} to this preset's; the rest stays as it was. */
    public void applyTo(ModConfig target) {
        ModConfig values = new ModConfig();
        changes.accept(values);
        try {
            for (String name : PRESET_FIELDS) {
                var f = ModConfig.class.getField(name);
                f.set(target, f.get(values));
            }
            // Fog is a comfort setting: only the presets about gentle weather touch it
            if (this == COZY_BUILDER || this == PURELY_DECORATIVE) {
                target.blizzardFogIntensity = values.blizzardFogIntensity;
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        target.preset = name();
    }

    /** True if every preset-governed value on {@code c} matches this preset. */
    public boolean matches(ModConfig c) {
        ModConfig values = new ModConfig();
        changes.accept(values);
        try {
            for (String name : PRESET_FIELDS) {
                var f = ModConfig.class.getField(name);
                if (!java.util.Objects.equals(f.get(c), f.get(values))) return false;
            }
        } catch (ReflectiveOperationException e) {
            return false;
        }
        return true;
    }

    public String translationKey() {
        return "config.christmassurvival.preset." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** The preset a config currently matches, or null (custom). */
    public static ConfigPreset matching(ModConfig c) {
        for (ConfigPreset p : values()) if (p.matches(c)) return p;
        return null;
    }
}

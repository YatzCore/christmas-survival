package com.christmassurvival.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.platform.Services;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig INSTANCE = new ModConfig();

    /** The playstyle preset last applied ({@link ConfigPreset} name), or CUSTOM once anything was changed by hand. */
    public String preset = ConfigPreset.BALANCED_WINTER.name();

    public int deliveryIntervalDays = 4;
    public int stockingSearchRadius = 12;
    public int treeSearchRadius = 16;
    public boolean sniperGlintEnabled = true;
    public float cursedCoalExplosionPower = 2.8f;
    public boolean cursedCoalBreaksBlocks = true;
    public boolean enableKrampusRaid = true;

    // Karma & Raids
    /** Master switch: off, no deed counts, no one turns naughty, and everyone gets a nice gift at delivery. */
    public boolean karmaSystemEnabled = true;
    public boolean enableEvilSnowmanRaids = true;
    public float karmaGainMultiplier = 1.0f;
    public float karmaLossMultiplier = 1.0f;
    /** Scales how much is in Santa's gifts (every stack grows or shrinks; small gifts may lose items). */
    public float giftLootScale = 1.0f;

    // Christmas Season & Winter Weather
    public String seasonMode = "ALWAYS_ON"; // ALWAYS_ON, DECEMBER_ONLY, OFF
    public boolean seasonalSnowAndIce = true;
    public boolean seasonalAuroraAndSleigh = true;
    public boolean seasonalPerksEnabled = true;
    public int blizzardIntervalDays = 4;
    public boolean blizzardsEnabled = true;
    /** Deepest snow anywhere, in layers (8 is one full block, up to 15 for drifts). */
    public int maxSnowLayers = 15;
    /** How deep snow piles up overall (drifts and blanket alike), before the cap above. */
    public float snowDepthMultiplier = 1.0f;
    /** Client: how thick the blizzard whiteout is (0 none .. 1 full), for visibility. */
    public float blizzardFogIntensity = 1.0f;
    /** In a new world the first snow comes after this many days of late autumn (0: winter from the start). */
    public int winterPreludeDays = 3;
    /** A new world never starts you in a hot biome (desert, savanna, badlands, jungle). */
    public boolean avoidHotSpawnBiomes = true;
    /** The mod's items turn up in chests around the world, themed by place (villages, igloos, dungeons...). */
    public boolean modChestLoot = true;
    /** Newly generated villages are decorated: a lit fir tree by the bell, wreaths and lights over the doors. */
    public boolean festiveVillages = true;
    /** Villagers wear cozy winter hats & scarves during the winter season. */
    public boolean villagerWinterWardrobe = true;
    /** Winter Peddlers (Korobeinik) visit in calm weather and run cozy cottages in select villages. */
    public boolean winterPeddlerEnabled = true;

    // Realistic Snow & Ice Physics
    public boolean realisticSnowPhysics = true;
    public boolean realisticIcePhysics = true;
    public boolean hangingIciclesEnabled = true;
    public boolean snowyLeavesEnabled = true;
    /** Whether snowfall accumulates on frozen lake ice outside active hockey/curling rinks. */
    public boolean snowOnLakeIce = true;
    /** Give new players one illustrated Winter Almanac on first world join. */
    public boolean giveAlmanacOnFirstJoin = true;

    // Festive Wearables
    public boolean wearableEffectsEnabled = true;
    public boolean wearableSetBonusesEnabled = true;
    public float beanieKarmaScale = 0.5f;
    public float badgeKarmaScale = 1.25f;
    public boolean santaImpostorPenalty = true;

    // Thermal & Ice Crystal System
    public boolean thermalSystemEnabled = true;
    public boolean mobCrystalFreezingEnabled = true;
    /** Off: frost still builds and slows you, but never does damage. */
    public boolean frostDamageEnabled = true;
    /** How fast the cold gets into you (frost buildup). */
    public float frostBuildupMultiplier = 1.0f;
    /** Open water under a winter sky soaks and chills a swimmer. */
    public boolean coldWaterFreezingEnabled = true;

    // Winter Fishing
    public float fishingBiteSpeedMultiplier = 1.0f;
    public float fishingTugDifficultyMultiplier = 1.0f;
    public boolean iceHoleRefreezeEnabled = true;
    public float trophyFishChanceMultiplier = 1.0f;

    // Client HUD & sound
    public boolean showThermalHud = true;
    public boolean showBanyaHud = true;
    /** Client: volume of the snow and wind ambience (0..1). */
    public float winterSoundVolume = 1.0f;
    /** Client: garlands and the lit tree cast coloured light under Complementary-family shader packs. */
    public boolean shaderColoredLights = true;
    /** Client: shader packs whose coloured-light options were already switched on once (never again). */
    public java.util.List<String> shaderPacksSetUp = new java.util.ArrayList<>();

    // Ded Moroz
    public float morozBlizzardChance = 0.04f;
    public int morozSummonCooldownDays = 3;

    public static ModConfig get() {
        return INSTANCE;
    }

    public static void load() {
        Path configFile;
        try {
            configFile = Services.PLATFORM.getConfigDir().resolve(ChristmasSurvival.MOD_ID + ".json");
        } catch (Throwable t) {
            // Allow unit tests outside Minecraft runtime to use defaults
            INSTANCE = new ModConfig();
            return;
        }

        if (Files.exists(configFile)) {
            try (Reader reader = Files.newBufferedReader(configFile)) {
                ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    INSTANCE = loaded;
                }
            } catch (Exception e) {
                ChristmasSurvival.LOGGER.warn("Failed to read config {}, using defaults: {}", configFile, e.getMessage());
                INSTANCE = new ModConfig();
            }
        } else {
            INSTANCE = new ModConfig();
        }
        save(configFile);
    }

    private void sanitize() {
        if (deliveryIntervalDays < 1) deliveryIntervalDays = 1;
        if (stockingSearchRadius < 4) stockingSearchRadius = 4;
        if (treeSearchRadius < 4) treeSearchRadius = 4;
        if (cursedCoalExplosionPower < 0.5f) cursedCoalExplosionPower = 0.5f;
        if (cursedCoalExplosionPower > 8.0f) cursedCoalExplosionPower = 8.0f;
        if (seasonMode == null || seasonMode.isBlank()) seasonMode = "ALWAYS_ON";
        if (blizzardIntervalDays < 1) blizzardIntervalDays = 1;
        if (blizzardIntervalDays > 30) blizzardIntervalDays = 30;
        if (!(beanieKarmaScale >= 0.0f && beanieKarmaScale <= 1.0f)) beanieKarmaScale = 0.5f;
        if (!(badgeKarmaScale >= 1.0f && badgeKarmaScale <= 3.0f)) badgeKarmaScale = 1.25f;
        if (!(morozBlizzardChance >= 0.0f && morozBlizzardChance <= 1.0f)) morozBlizzardChance = 0.04f;
        if (morozSummonCooldownDays < 0) morozSummonCooldownDays = 0;
        if (morozSummonCooldownDays > 30) morozSummonCooldownDays = 30;
        karmaGainMultiplier = clamp(karmaGainMultiplier, 0f, 5f, 1f);
        karmaLossMultiplier = clamp(karmaLossMultiplier, 0f, 5f, 1f);
        giftLootScale = clamp(giftLootScale, 0.1f, 5f, 1f);
        frostBuildupMultiplier = clamp(frostBuildupMultiplier, 0f, 5f, 1f);
        blizzardFogIntensity = clamp(blizzardFogIntensity, 0f, 1f, 1f);
        fishingBiteSpeedMultiplier = clamp(fishingBiteSpeedMultiplier, 0.25f, 5f, 1f);
        fishingTugDifficultyMultiplier = clamp(fishingTugDifficultyMultiplier, 0.25f, 5f, 1f);
        trophyFishChanceMultiplier = clamp(trophyFishChanceMultiplier, 0f, 10f, 1f);
        winterSoundVolume = clamp(winterSoundVolume, 0f, 1f, 1f);
        snowDepthMultiplier = clamp(snowDepthMultiplier, 0.25f, 3f, 1f);
        if (maxSnowLayers < 1) maxSnowLayers = 1;
        if (maxSnowLayers > 15) maxSnowLayers = 15;
        if (winterPreludeDays < 0) winterPreludeDays = 0;
        if (winterPreludeDays > 30) winterPreludeDays = 30;
        if (preset == null || preset.isBlank()) preset = ConfigPreset.CUSTOM;
        if (shaderPacksSetUp == null) shaderPacksSetUp = new java.util.ArrayList<>();
    }

    private static float clamp(float v, float min, float max, float fallback) {
        if (Float.isNaN(v)) return fallback;
        return Math.max(min, Math.min(max, v));
    }

    /** A copy with every value, for presets and the config screen (Gson round trip keeps it in step with the fields). */
    public ModConfig copy() {
        return GSON.fromJson(GSON.toJson(this), ModConfig.class);
    }

    /** Replaces the live config (after the config screen's Done) and writes it out. */
    public static void replace(ModConfig next) {
        next.sanitize();
        INSTANCE = next;
        saveCurrent();
    }

    public static void saveCurrent() {
        try {
            Path configFile = Services.PLATFORM.getConfigDir().resolve(ChristmasSurvival.MOD_ID + ".json");
            save(configFile);
        } catch (Throwable ignored) {
        }
    }

    private static void save(Path configFile) {
        try {
            Files.createDirectories(configFile.getParent());
            try (Writer writer = Files.newBufferedWriter(configFile)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            ChristmasSurvival.LOGGER.warn("Failed to write config {}: {}", configFile, e.getMessage());
        }
    }
}

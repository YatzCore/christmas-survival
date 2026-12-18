package com.christmassurvival.client.config;

import com.christmassurvival.config.ConfigPreset;
import com.christmassurvival.config.ModConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * The mod's settings in game: one-click playstyle presets at the top, then every option by topic. Changes are
 * made on a copy and only take effect on Done (Cancel throws them away). On someone else's server the world
 * options are theirs, so only the client ones (HUDs, fog, sound) can be changed.
 */
public class ModConfigScreen extends OptionsSubScreen {
    private static final String KEY = "config.christmassurvival.";

    private final ModConfig working;
    private final boolean remote;
    private StringWidget presetLabel;

    public ModConfigScreen(Screen parent) {
        this(parent, ModConfig.get().copy());
    }

    private ModConfigScreen(Screen parent, ModConfig working) {
        super(parent, Minecraft.getInstance().options, Component.translatable(KEY + "title"));
        this.working = working;
        Minecraft mc = Minecraft.getInstance();
        this.remote = mc.level != null && !mc.hasSingleplayerServer();
    }

    @Override
    protected void addOptions() {
        if (list == null) return;
        // ---- presets
        header("presets");
        presetLabel = new StringWidget(310, 12, presetText(), font).alignCenter();
        list.addSmall(presetLabel, null);
        List<AbstractWidget> presets = new ArrayList<>();
        for (ConfigPreset p : ConfigPreset.values()) {
            Button b = Button.builder(Component.translatable(p.translationKey()), btn -> {
                        p.applyTo(working);
                        // A fresh screen shows every value the preset just set
                        minecraft.setScreen(new ModConfigScreen(lastScreen, working));
                    })
                    .tooltip(Tooltip.create(Component.translatable(p.translationKey() + ".tooltip")))
                    .width(150).build();
            b.active = !remote;
            presets.add(b);
        }
        list.addSmall(presets);
        if (remote) {
            list.addSmall(new StringWidget(310, 12, Component.translatable(KEY + "remote")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), font).alignCenter(), null);
        }

        // ---- karma & raids
        header("karma");
        add(bool("karmaSystemEnabled", true), bool("enableEvilSnowmanRaids", true));
        add(bool("enableKrampusRaid", true), bool("cursedCoalBreaksBlocks", true));
        add(percent("karmaGainMultiplier", 0, 300, 5, true), percent("karmaLossMultiplier", 0, 300, 5, true));
        add(percent("giftLootScale", 10, 300, 5, true), integer("deliveryIntervalDays", 1, 14, true));

        // ---- cold
        header("thermal");
        add(bool("thermalSystemEnabled", true), bool("frostDamageEnabled", true));
        add(percent("frostBuildupMultiplier", 0, 300, 5, true), bool("coldWaterFreezingEnabled", true));
        add(bool("mobCrystalFreezingEnabled", true), null);

        // ---- weather & snow
        header("weather");
        add(bool("blizzardsEnabled", true), integer("blizzardIntervalDays", 1, 14, true));
        add(integer("maxSnowLayers", 1, 15, true), integer("winterPreludeDays", 0, 10, true));
        add(bool("realisticSnowPhysics", true), bool("realisticIcePhysics", true));
        add(percent("snowDepthMultiplier", 25, 200, 5, true), bool("hangingIciclesEnabled", true));
        add(bool("snowOnLakeIce", true), bool("giveAlmanacOnFirstJoin", true));

        // ---- fishing
        header("fishing");
        add(percent("fishingBiteSpeedMultiplier", 25, 300, 5, true), percent("fishingTugDifficultyMultiplier", 25, 300, 5, true));
        add(percent("trophyFishChanceMultiplier", 0, 500, 25, true), bool("iceHoleRefreezeEnabled", true));

        // ---- world
        header("world");
        add(bool("festiveVillages", true), bool("modChestLoot", true));
        add(bool("avoidHotSpawnBiomes", true), bool("winterPeddlerEnabled", true));

        // ---- client
        header("client");
        add(bool("showThermalHud", false), bool("showBanyaHud", false));
        add(percent("blizzardFogIntensity", 0, 100, 5, false), percent("winterSoundVolume", 0, 100, 5, false));
        add(bool("snowyLeavesEnabled", false), bool("shaderColoredLights", false));
        add(bool("villagerWinterWardrobe", false), null);
    }

    @Override
    protected void addFooter() {
        LinearLayout row = layout.addToFooter(LinearLayout.horizontal().spacing(8));
        row.addChild(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).width(150).build());
        row.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> minecraft.setScreen(lastScreen)).width(150).build());
    }

    @Override
    public void onClose() {
        if (list != null) list.applyUnsavedChanges();
        ModConfig.replace(working);
        minecraft.setScreen(lastScreen);
    }

    // ---- helpers

    private void header(String id) {
        list.addSmall(new StringWidget(310, 20, Component.translatable(KEY + "section." + id)
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), font).alignCenter(), null);
    }

    private record Opt(OptionInstance<?> option, boolean server) {}

    private void add(Opt a, Opt b) {
        AbstractWidget wa = a.option().createButton(options);
        AbstractWidget wb = b == null ? null : b.option().createButton(options);
        if (remote && a.server()) wa.active = false;
        if (wb != null && remote && b.server()) wb.active = false;
        list.addSmall(wa, wb);
    }

    private Component presetText() {
        ConfigPreset p = ConfigPreset.matching(working);
        Component name = p != null ? Component.translatable(p.translationKey()).withStyle(ChatFormatting.GREEN)
                : Component.translatable(KEY + "preset.custom").withStyle(ChatFormatting.YELLOW);
        return Component.translatable(KEY + "preset.current", name);
    }

    private void changed() {
        ConfigPreset p = ConfigPreset.matching(working);
        working.preset = p != null ? p.name() : ConfigPreset.CUSTOM;
        if (presetLabel != null) presetLabel.setMessage(presetText());
    }

    private static Field field(String name) {
        try {
            return ModConfig.class.getField(name);
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException(name, e);
        }
    }

    private OptionInstance.TooltipSupplier<Object> tip(String name) {
        Component t = Component.translatable(KEY + "option." + name + ".tooltip");
        return v -> Tooltip.create(t);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Opt bool(String name, boolean server) {
        Field f = field(name);
        boolean initial;
        try {
            initial = f.getBoolean(working);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        OptionInstance<Boolean> o = OptionInstance.createBoolean(KEY + "option." + name, (OptionInstance.TooltipSupplier) tip(name),
                initial, v -> {
                    try {
                        f.setBoolean(working, v);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                    changed();
                });
        return new Opt(o, server);
    }

    /** A float setting shown as a percentage slider (100% = 1.0). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Opt percent(String name, int minPct, int maxPct, int stepPct, boolean server) {
        Field f = field(name);
        float initial;
        try {
            initial = f.getFloat(working);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        int steps = (maxPct - minPct) / stepPct;
        int start = Math.max(0, Math.min(steps, Math.round((initial * 100f - minPct) / stepPct)));
        OptionInstance<Integer> o = new OptionInstance<>(KEY + "option." + name, (OptionInstance.TooltipSupplier) tip(name),
                (caption, i) -> Options.genericValueLabel(caption, Component.literal((minPct + i * stepPct) + "%")),
                new OptionInstance.IntRange(0, steps), start, i -> {
                    try {
                        f.setFloat(working, (minPct + i * stepPct) / 100f);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                    changed();
                });
        return new Opt(o, server);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Opt integer(String name, int min, int max, boolean server) {
        Field f = field(name);
        int initial;
        try {
            initial = f.getInt(working);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        OptionInstance<Integer> o = new OptionInstance<>(KEY + "option." + name, (OptionInstance.TooltipSupplier) tip(name),
                (caption, v) -> Options.genericValueLabel(caption, v), new OptionInstance.IntRange(min, max),
                Math.max(min, Math.min(max, initial)), v -> {
                    try {
                        f.setInt(working, v);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                    changed();
                });
        return new Opt(o, server);
    }
}

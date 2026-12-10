package com.christmassurvival.client.wearable;

import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** HUD widget of the worn Snow Globe Pendant: the current weather phase and how far along it is. */
public final class WearableHud {
    private WearableHud() {}

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        if (!WearableQuery.wears(mc.player, ModWearables.SNOW_GLOBE_PENDANT)) return;
        WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
        if (phase == null) return;
        int percent = Math.round(Math.max(0f, Math.min(1f, ChristmasSeason.getClientPhaseProgress())) * 100f);
        Component text = Component.translatable("hud.christmassurvival.snow_globe",
                Component.translatable(phase.getTranslationKey()), percent);
        int x = 4, y = 4;
        graphics.renderItem(new ItemStack(ModWearables.SNOW_GLOBE_PENDANT.get()), x, y);
        graphics.drawString(mc.font, text, x + 20, y + 4, phase.isStormy() ? 0xFFB0D8FF : 0xFFFFFFFF, true);
    }
}

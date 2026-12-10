package com.christmassurvival.client.thermal;

import com.christmassurvival.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Diegetic HUD feedback for Frost Creep, Hearth Glow, and Soaked state:
 * - Frosted cyan or warm golden-amber rims around the player's health hearts (no generic thermometer bar!)
 * - Tiny water droplet pip next to the heart bar when Soaked
 * - Subtle outer corner frost tint only at Rimed / Frostbound stages
 */
public final class ThermalHudRenderer {
    private ThermalHudRenderer() {}

    public static void render(GuiGraphics graphics) {
        ThermometerHud.render(graphics);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isCreative() || mc.player.isSpectator()) return;
        if (!ModConfig.get().thermalSystemEnabled || !ModConfig.get().showThermalHud) return;

        float frost = ClientThermalState.frost();
        float glow = ClientThermalState.hearthGlow();
        float soaked = ClientThermalState.soaked();

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        // 1. Subtle outer screen-corner frost rim at Rimed (>=60) & Frostbound (>=95)
        if (frost >= 60f) {
            float t = Mth.clamp((frost - 60f) / 40f, 0f, 1f);
            int alpha = Math.round(t * 46f);
            int edgeColor = (alpha << 24) | 0xA8DCFF;
            int band = 14;
            graphics.fillGradient(0, 0, w, band, edgeColor, 0x00A8DCFF);
            graphics.fillGradient(0, h - band, w, h, 0x00A8DCFF, edgeColor);
        }

        // 2. Diegetic heart rims
        int hearts = Math.min(20, Mth.ceil(mc.player.getMaxHealth() / 2.0f));
        if (hearts <= 0) return;

        int rows = Mth.ceil(hearts / 10.0f);
        int rowStep = Math.max(10 - (rows - 2), 3);
        int baseLeft = w / 2 - 91;
        int baseTop = h - 39;

        int rimColor = 0;
        if (frost >= 25f) {
            float t = Mth.clamp((frost - 25f) / 75f, 0f, 1f);
            int a = Math.round(90f + 130f * t);
            rimColor = (a << 24) | 0x8CE8FF;
        } else if (glow >= 15f) {
            float t = Mth.clamp((glow - 15f) / 85f, 0f, 1f);
            int a = Math.round(80f + 125f * t);
            rimColor = (a << 24) | 0xFFC857;
        }

        if (rimColor != 0) {
            for (int i = 0; i < hearts; i++) {
                int hx = baseLeft + (i % 10) * 8;
                int hy = baseTop - (i / 10) * rowStep;
                drawHeartRim(graphics, hx, hy, rimColor);
            }
        }

        // 3. Crisp tiny Soaked droplet indicator next to the heart bar
        if (soaked >= 5f) {
            float t = Mth.clamp(soaked / 50f, 0.35f, 1f);
            int dropAlpha = Math.round(210f * t);
            int dropColor = (dropAlpha << 24) | 0x45B6FF;
            int hiColor = (dropAlpha << 24) | 0xBCEBFF;
            int dx = baseLeft - 8;
            int dy = baseTop + 1;
            graphics.fill(dx + 2, dy, dx + 3, dy + 1, dropColor);
            graphics.fill(dx + 1, dy + 1, dx + 4, dy + 3, dropColor);
            graphics.fill(dx, dy + 3, dx + 5, dy + 5, dropColor);
            graphics.fill(dx + 1, dy + 5, dx + 4, dy + 6, dropColor);
            graphics.fill(dx + 1, dy + 3, dx + 2, dy + 4, hiColor);
        }
    }

    /**
     * Draws a crisp 1px halo tracing the vanilla 9x9 heart silhouette without covering the interior fill.
     */
    private static void drawHeartRim(GuiGraphics g, int x, int y, int color) {
        // Top lobes
        g.fill(x + 1, y - 1, x + 3, y, color);
        g.fill(x + 5, y - 1, x + 7, y, color);
        g.fill(x + 3, y, x + 5, y + 1, color);
        // Side cheeks
        g.fill(x - 1, y + 1, x, y + 4, color);
        g.fill(x + 8, y + 1, x + 9, y + 4, color);
        // Lower taper
        g.fill(x, y + 4, x + 1, y + 5, color);
        g.fill(x + 7, y + 4, x + 8, y + 5, color);
        g.fill(x + 1, y + 5, x + 2, y + 6, color);
        g.fill(x + 6, y + 5, x + 7, y + 6, color);
        g.fill(x + 2, y + 6, x + 3, y + 7, color);
        g.fill(x + 5, y + 6, x + 6, y + 7, color);
        g.fill(x + 3, y + 7, x + 5, y + 8, color);
    }
}

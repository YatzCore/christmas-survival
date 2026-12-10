package com.christmassurvival.client.thermal;

import com.mojang.blaze3d.systems.RenderSystem;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.network.SyncBanyaPayload;
import com.christmassurvival.thermal.BanyaRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The banya HUD: a linden-wood plaque beside the hotbar with a glass thermometer (its column shades from cool blue
 * to angry red), the stage name, three birch-leaf round pips and small status icons; plus screen effects: soft
 * steam at the screen edges, a hot red pulse when scalding, sweat sliding down the edges, and a cold blue flash
 * after a douse or plunge. Fades in when you enter the steam and out once you have cooled down.
 */
public final class BanyaHud {
    private BanyaHud() {}

    private static final ResourceLocation SHEET = ChristmasSurvival.id("textures/gui/banya_hud.png");
    private static final ResourceLocation VIGNETTE = ChristmasSurvival.id("textures/gui/banya_vignette.png");
    private static final int SHEET_W = 128, SHEET_H = 64;
    private static final int PANEL_H = 38;
    private static final int TUBE_TOP = 5, TUBE_LEN = 24;

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (!com.christmassurvival.config.ModConfig.get().showBanyaHud) return;
        float vis = ClientBanyaState.visibility();
        if (vis <= 0.01f) return;
        SyncBanyaPayload s = ClientBanyaState.current();
        float heat = ClientBanyaState.shownHeat();
        BanyaRules.Stage stage = BanyaRules.Stage.of(heat);
        int w = g.guiWidth(), h = g.guiHeight();
        long t = ClientBanyaState.ticks();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        screenEffects(g, w, h, stage, heat, t);
        sweat(g, w, vis);
        panel(g, mc.font, s, heat, stage, w, h, vis, t);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    // ---- screen effects ------------------------------------------------------------------------------------

    private static void screenEffects(GuiGraphics g, int w, int h, BanyaRules.Stage stage, float heat, long t) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        float steam = ClientBanyaState.steamAmount();
        if (steam > 0.01f) {
            float breathe = 0.9f + 0.1f * Mth.sin(t * 0.05f);
            vignette(g, w, h, 1f, 1f, 1f, 0.6f * steam * breathe);
        }
        if (stage.ordinal() >= BanyaRules.Stage.SCALDING.ordinal()) {
            float k = Mth.clamp((heat - BanyaRules.SCALDING) / (BanyaRules.MAX_HEAT - BanyaRules.SCALDING), 0f, 1f);
            float pulse = stage == BanyaRules.Stage.BURNING ? heartbeat(t) : 0.5f + 0.5f * Mth.sin(t * 0.12f);
            vignette(g, w, h, 1f, 0.32f, 0.12f, (0.14f + 0.22f * k) * (0.6f + 0.4f * pulse) * ClientBanyaState.visibility());
        } else if (stage == BanyaRules.Stage.HOT) {
            vignette(g, w, h, 1f, 0.6f, 0.25f, 0.12f * ClientBanyaState.visibility());
        }
        float cold = ClientBanyaState.coldFlash();
        if (cold > 0f) vignette(g, w, h, 0.55f, 0.85f, 1f, 0.7f * cold * cold);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /** Two quick beats then a rest, 0..1. */
    private static float heartbeat(long t) {
        int p = (int) (t % 24L);
        return p < 3 ? 1f : p < 6 ? 0.3f : p < 9 ? 0.8f : 0.1f;
    }

    private static void vignette(GuiGraphics g, int w, int h, float r, float gr, float b, float a) {
        if (a <= 0.005f) return;
        g.setColor(r, gr, b, Math.min(1f, a));
        g.blit(VIGNETTE, 0, 0, w, h, 0f, 0f, 256, 256, 256, 256);
        g.setColor(1f, 1f, 1f, 1f);
    }

    private static void sweat(GuiGraphics g, int w, float vis) {
        for (ClientBanyaState.Drop d : ClientBanyaState.drops()) {
            int dw = Math.max(3, Math.round(5 * d.size)), dh = Math.max(5, Math.round(8 * d.size));
            int x = Math.round(d.x * w), y = Math.round(d.y);
            // A faint wet trail above the drop
            int trail = (int) Math.min(18, d.speed * 6);
            if (trail > 1) g.fillGradient(x + dw / 2 - 1, y - trail, x + dw / 2, y + 1, 0x00FFFFFF, argb(0.25f * d.alpha * vis, 0xDDEEFF));
            g.setColor(1f, 1f, 1f, d.alpha * vis);
            g.blit(SHEET, x, y, dw, dh, 80f, 40f, 5, 8, SHEET_W, SHEET_H);
            g.setColor(1f, 1f, 1f, 1f);
        }
    }

    // ---- the plaque ----------------------------------------------------------------------------------------

    private static void panel(GuiGraphics g, Font font, SyncBanyaPayload s, float heat, BanyaRules.Stage stage,
                              int w, int h, float vis, long t) {
        Component label = Component.translatable("hud.christmassurvival.banya.stage." + stage.name().toLowerCase(java.util.Locale.ROOT));
        int icons = iconCount(s);
        String temp = s.roomC() > 0 ? s.roomC() + "°C" : null;
        int pips = 3 * 11 + (temp != null ? 3 + font.width(temp) : 0);
        int content = Math.max(Math.max(font.width(label), pips), icons * 10 + (s.steam() > 0 ? 2 : 0));
        int pw = 19 + content + 5;
        int px = w / 2 - 91 - 29 - 6 - pw;
        int py = h - PANEL_H - 2;
        if (px < 2) {
            px = 2;
            py = h - 22 - PANEL_H - 14;
        }
        boolean burning = stage == BanyaRules.Stage.BURNING;

        // Linden-wood plaque: dark rim, warm boards with grain lines, a light top edge
        int rim = burning ? lerpColor(0x3A2414, 0xB01818, heartbeat(t)) : 0x3A2414;
        g.fill(px, py, px + pw, py + PANEL_H, argb(0.82f * vis, rim));
        g.fill(px + 1, py + 1, px + pw - 1, py + PANEL_H - 1, argb(0.78f * vis, 0xB98A55));
        for (int y = py + 1; y < py + PANEL_H - 1; y += 6) {
            g.fill(px + 1, y, px + pw - 1, y + 1, argb(0.5f * vis, 0xA2744A));
        }
        g.fill(px + 1, py + 1, px + pw - 1, py + 2, argb(0.7f * vis, 0xD8B07A));
        g.fill(px + 16, py + 3, px + 17, py + PANEL_H - 3, argb(0.6f * vis, 0x8A6038));

        thermometer(g, px + 4, py, heat, vis, t);

        int cx = px + 19;
        // Stage name, flashing white when it climbs
        int colour = stageColour(stage);
        float flash = ClientBanyaState.stageFlash();
        if (flash > 0f && (t / 3L) % 2L == 0L) colour = lerpColor(colour, 0xFFFFFF, flash);
        // (text with alpha under 4 would be drawn opaque, so skip it while fading)
        if (vis > 0.05f) g.drawString(font, label, cx, py + 4, argb(vis, colour), true);

        // Round pips: birch leaves
        float rf = ClientBanyaState.roundFlash();
        for (int i = 0; i < BanyaRules.MAX_ROUNDS; i++) {
            boolean done = i < s.rounds();
            int x = cx + i * 11, y = py + 15;
            g.setColor(1f, 1f, 1f, vis);
            g.blit(SHEET, x, y, done ? 0f : 10f, 40f, 9, 9, SHEET_W, SHEET_H);
            if (done && i == s.rounds() - 1 && rf > 0f) {
                g.setColor(1f, 1f, 1f, vis * rf);
                g.blit(SHEET, x - 1, y - 1, 11, 11, 20f, 40f, 9, 9, SHEET_W, SHEET_H);
            }
        }

        // The room's air temperature beside the pips; blinks cold blue while the heat is escaping
        boolean leaky = s.has(SyncBanyaPayload.LEAKY);
        if (temp != null && vis > 0.05f) {
            int tc = roomColour(s.roomC());
            if (leaky && (t / 8L) % 2L == 0L) tc = lerpColor(tc, 0x9EE2FF, 0.8f);
            g.drawString(font, temp, cx + 3 * 11 + 2, py + 16, argb(vis, tc), true);
        }

        // Status icons
        int x = cx, y = py + 27;
        for (int i = 0; i < s.steam(); i++) {
            float bob = Mth.sin((t + i * 7) * 0.15f);
            g.setColor(1f, 1f, 1f, vis * (0.75f + 0.25f * bob));
            g.blit(SHEET, x + i * 6, y, s.has(SyncBanyaPayload.HONEY) ? 10f : 0f, 50f, 9, 9, SHEET_W, SHEET_H);
        }
        if (s.steam() > 0) x += (s.steam() - 1) * 6 + 12;
        g.setColor(1f, 1f, 1f, vis);
        if (s.has(SyncBanyaPayload.TOWEL)) x = icon(g, x, y, 20);
        if (s.has(SyncBanyaPayload.SEATED) || s.has(SyncBanyaPayload.RESTED)) x = icon(g, x, y, 30);
        if (s.has(SyncBanyaPayload.UPPER_SHELF)) x = icon(g, x, y, 60);
        if (s.has(SyncBanyaPayload.CONTRAST)) x = icon(g, x, y, 40);
        if (s.has(SyncBanyaPayload.TEA)) x = icon(g, x, y, 50);
        if (leaky) {
            g.setColor(1f, 1f, 1f, vis * (0.55f + 0.45f * Mth.sin(t * 0.3f)));
            icon(g, x, y, 70);
        }
        g.setColor(1f, 1f, 1f, 1f);
    }

    private static int iconCount(SyncBanyaPayload s) {
        int n = 0;
        if (s.has(SyncBanyaPayload.TOWEL)) n++;
        if (s.has(SyncBanyaPayload.SEATED) || s.has(SyncBanyaPayload.RESTED)) n++;
        if (s.has(SyncBanyaPayload.UPPER_SHELF)) n++;
        if (s.has(SyncBanyaPayload.CONTRAST)) n++;
        if (s.has(SyncBanyaPayload.TEA)) n++;
        if (s.has(SyncBanyaPayload.LEAKY)) n++;
        return n + (s.steam() > 0 ? 1 : 0) + Math.max(0, s.steam() - 1) * 6 / 10;
    }

    private static int icon(GuiGraphics g, int x, int y, int u) {
        g.blit(SHEET, x, y, u, 50f, 9, 9, SHEET_W, SHEET_H);
        return x + 10;
    }

    /** Glass tube with a colour-graded column and bulb, plus marks at the hot and scalding lines. */
    private static void thermometer(GuiGraphics g, int x, int py, float heat, float vis, long t) {
        int top = py + TUBE_TOP, bottom = top + TUBE_LEN;
        int fill = Math.round(TUBE_LEN * Mth.clamp(heat / BanyaRules.MAX_HEAT, 0f, 1f));
        // Interior shadow, then the column row by row (each row coloured by the heat it stands for)
        g.fill(x + 2, top, x + 5, bottom + 2, argb(0.55f * vis, 0x2A1E18));
        for (int i = 0; i < fill; i++) {
            float rowHeat = BanyaRules.MAX_HEAT * (i + 0.5f) / TUBE_LEN;
            g.fill(x + 2, bottom - i - 1, x + 5, bottom - i, argb(vis, heatColour(rowHeat)));
        }
        if (fill > 0) {
            g.fill(x + 2, bottom - fill, x + 3, bottom, argb(0.45f * vis, 0xFFFFFF));   // glint
            g.fill(x + 2, bottom, x + 5, bottom + 2, argb(vis, heatColour(heat)));
        }
        // Marks at HOT and SCALDING
        mark(g, x + 6, bottom - Math.round(TUBE_LEN * BanyaRules.HOT / BanyaRules.MAX_HEAT), vis, 0xFFA640);
        mark(g, x + 6, bottom - Math.round(TUBE_LEN * BanyaRules.SCALDING / BanyaRules.MAX_HEAT), vis, 0xFF4A2A);
        // Glass over the top
        g.setColor(1f, 1f, 1f, vis);
        g.blit(SHEET, x, top - 2, 80f, 0f, 7, 27, SHEET_W, SHEET_H);
        // Bulb: tinted mask, then the glass
        int c = heatColour(heat);
        float glow = heat >= BanyaRules.BURNING ? 0.85f + 0.15f * Mth.sin(t * 0.5f) : 1f;
        g.setColor(((c >> 16) & 0xFF) / 255f * glow, ((c >> 8) & 0xFF) / 255f * glow, (c & 0xFF) / 255f * glow, vis);
        g.blit(SHEET, x - 2, bottom - 1, 100f, 0f, 11, 11, SHEET_W, SHEET_H);
        g.setColor(1f, 1f, 1f, vis);
        g.blit(SHEET, x - 2, bottom - 1, 88f, 0f, 11, 11, SHEET_W, SHEET_H);
        g.setColor(1f, 1f, 1f, 1f);
    }

    private static void mark(GuiGraphics g, int x, int y, float vis, int colour) {
        g.fill(x, y, x + 3, y + 1, argb(0.9f * vis, colour));
    }

    // ---- colours -------------------------------------------------------------------------------------------

    private static final float[] STOPS = {0f, 25f, BanyaRules.HOT, BanyaRules.SCALDING, BanyaRules.MAX_HEAT};
    private static final int[] COLOURS = {0x5EC8FF, 0xFFE07A, 0xFFA640, 0xFF4A2A, 0xB01010};

    static int heatColour(float heat) {
        if (heat <= STOPS[0]) return COLOURS[0];
        for (int i = 1; i < STOPS.length; i++) {
            if (heat <= STOPS[i]) {
                return lerpColor(COLOURS[i - 1], COLOURS[i], (heat - STOPS[i - 1]) / (STOPS[i] - STOPS[i - 1]));
            }
        }
        return COLOURS[COLOURS.length - 1];
    }

    /** Air temperature colour: cool blue, warm yellow, hot orange, a proper banya red. */
    private static int roomColour(int c) {
        if (c < BanyaRules.WARM_ROOM_C) return 0x9EE2FF;
        if (c < 65) return 0xFFE89A;
        if (c < 80) return 0xFFB45A;
        return 0xFF6A4A;
    }

    private static int stageColour(BanyaRules.Stage stage) {
        return switch (stage) {
            case COOL -> 0x9EE2FF;
            case WARM -> 0xFFE89A;
            case HOT -> 0xFFB45A;
            case SCALDING -> 0xFF6A4A;
            case BURNING -> 0xFF3030;
        };
    }

    private static int lerpColor(int a, int b, float t) {
        t = Mth.clamp(t, 0f, 1f);
        int r = Math.round(Mth.lerp(t, (a >> 16) & 0xFF, (b >> 16) & 0xFF));
        int gr = Math.round(Mth.lerp(t, (a >> 8) & 0xFF, (b >> 8) & 0xFF));
        int bl = Math.round(Mth.lerp(t, a & 0xFF, b & 0xFF));
        return (r << 16) | (gr << 8) | bl;
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.round(Mth.clamp(alpha, 0f, 1f) * 255f);
        return (Math.max(a, 0) << 24) | (rgb & 0xFFFFFF);
    }
}

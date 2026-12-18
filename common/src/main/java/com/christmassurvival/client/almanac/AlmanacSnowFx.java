package com.christmassurvival.client.almanac;

import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

/**
 * Live-weather crystal snowfall, aurora wash, cover frost glints, and subtle animated
 * micro-accents over shaded plates for the Winter Almanac v2 grimoire.
 */
public final class AlmanacSnowFx {

    private static final class Flake {
        float x, y, vx, vy, phase;
        int spriteIdx; // 0 = 5x5, 1 = 7x7, 2 = 9x9
        float alpha;
        boolean foreground;
    }

    private final Flake[] flakes = new Flake[72];
    private final Random rng = new Random(2026L);
    private float animTicks = 0f;
    private int lastW = 0, lastH = 0;

    public float getAnimTicks() {
        return animTicks;
    }

    public void init(int width, int height) {
        if (width <= 0 || height <= 0) return;
        this.lastW = width;
        this.lastH = height;
        for (int i = 0; i < flakes.length; i++) {
            flakes[i] = spawnFlake(true);
            flakes[i].foreground = i >= 54;
        }
    }

    private Flake spawnFlake(boolean randomY) {
        Flake f = new Flake();
        f.x = rng.nextFloat() * Math.max(1, lastW);
        f.y = randomY ? rng.nextFloat() * Math.max(1, lastH) : -10f - rng.nextFloat() * 18f;
        float r = rng.nextFloat();
        f.spriteIdx = r < 0.55f ? 0 : (r < 0.85f ? 1 : 2);
        f.vy = 0.35f + f.spriteIdx * 0.24f + rng.nextFloat() * 0.25f;
        f.vx = 0.10f + rng.nextFloat() * 0.18f;
        f.phase = rng.nextFloat() * 6.283f;
        f.alpha = 0.45f + rng.nextFloat() * 0.45f;
        return f;
    }

    public void tick(float deltaTicks) {
        animTicks += deltaTicks;
        if (lastW <= 0 || lastH <= 0) return;

        WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
        float windMult = switch (phase) {
            case BLIZZARD -> 4.2f;
            case BLIZZARD_EASING -> 2.6f;
            case HEAVY_SNOW -> 1.8f;
            case LIGHT_SNOW -> 1.0f;
            case CLEAR, AFTER_BLIZZARD_CALM -> 0.55f;
        };
        float fallMult = switch (phase) {
            case BLIZZARD -> 2.1f;
            case BLIZZARD_EASING -> 1.5f;
            case HEAVY_SNOW -> 1.35f;
            case LIGHT_SNOW -> 1.0f;
            case CLEAR, AFTER_BLIZZARD_CALM -> 0.72f;
        };

        float gust = (float) Math.sin(animTicks * 0.035f) * 0.35f * windMult;
        for (int i = 0; i < flakes.length; i++) {
            Flake f = flakes[i];
            if (f == null) continue;
            float sway = (float) Math.sin(animTicks * 0.07f + f.phase) * 0.28f;
            f.x += (f.vx * windMult + gust + sway) * deltaTicks;
            f.y += f.vy * fallMult * deltaTicks;
            if (f.y > lastH + 10) {
                boolean fg = f.foreground;
                flakes[i] = spawnFlake(false);
                flakes[i].foreground = fg;
            } else if (f.x > lastW + 10) {
                f.x = -8f;
            } else if (f.x < -10) {
                f.x = lastW + 8f;
            }
        }
    }

    /** Northern lights wash + drifting crystal snowflakes behind the open grimoire. */
    public void renderBackdrop(GuiGraphics g, int width, int height) {
        if (width != lastW || height != lastH) init(width, height);

        WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
        int bandH = Math.max(32, height / 3);
        int baseAlpha = (phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM || phase == WinterWeatherPhase.CLEAR) ? 30 : 14;
        int pulse = (int) (baseAlpha + 12 * Math.sin(animTicks * 0.04f));
        int auroraRgb = (phase == WinterWeatherPhase.BLIZZARD) ? 0x4A7898 : 0x2CE6B8;
        g.fillGradient(0, 0, width, bandH, (pulse << 24) | auroraRgb, 0x00102230);

        int maxCount = switch (phase) {
            case BLIZZARD, HEAVY_SNOW -> 54;
            case BLIZZARD_EASING, LIGHT_SNOW -> 40;
            case CLEAR, AFTER_BLIZZARD_CALM -> 26;
        };

        RenderSystem.enableBlend();
        for (int i = 0; i < maxCount && i < flakes.length; i++) {
            Flake f = flakes[i];
            if (f == null || f.foreground) continue;
            drawCrystalFlake(g, f);
        }
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    /** Crisp foreground snowflakes framing the book + gilded corner frost glints. */
    public void renderForeground(GuiGraphics g, int bookLeft, int bookTop, int bookW, int bookH) {
        RenderSystem.enableBlend();
        for (Flake f : flakes) {
            if (f == null || !f.foreground) continue;
            boolean insidePages = f.x > bookLeft + 14 && f.x < bookLeft + bookW - 14
                    && f.y > bookTop + 14 && f.y < bookTop + bookH - 14;
            if (!insidePages) {
                drawCrystalFlake(g, f);
            }
        }
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();

        // Subtle animated frost glints on the four brass corners
        for (int c = 0; c < 4; c++) {
            float glow = 0.5f + 0.5f * (float) Math.sin(animTicks * 0.08f + c * 1.57f);
            int a = (int) (70 + glow * 140);
            int gx = (c % 2 == 0) ? bookLeft + 6 : bookLeft + bookW - 8;
            int gy = (c < 2) ? bookTop + 6 : bookTop + bookH - 8;
            g.fill(gx, gy, gx + 2, gy + 2, (a << 24) | 0xE2F6FF);
        }
    }

    /** Subtle animated micro-accents layered on top of the 156x72 shaded plates. */
    public void renderDiagramFx(GuiGraphics g, int dx, int dy, int dw, int dh, String fxKind) {
        if (fxKind == null || fxKind.isEmpty()) return;
        switch (fxKind) {
            case "weather" -> {
                // Drifting cold sparkles across the sky of plate_weather (156x72)
                for (int i = 0; i < 4; i++) {
                    int sx = dx + 10 + ((int) (animTicks * (0.45f + i * 0.15f) + i * 37) % Math.max(1, dw - 20));
                    int sy = dy + 8 + (i * 9) % 28;
                    g.fill(sx, sy, sx + 2, sy + 2, 0xBBF0FAFF);
                }
            }
            case "fishing" -> {
                // Bobbing silver lure glint in the deep underwater zone
                int by = dy + 42 + (int) Math.round(Math.sin(animTicks * 0.11f) * 2.5);
                g.fill(dx + dw / 2 - 1, by, dx + dw / 2 + 2, by + 2, 0xDDE0FAFF);
            }
            case "sports" -> {
                // Gliding hockey puck between the two red goal creases on center ice
                int px = dx + 30 + (int) ((Math.sin(animTicks * 0.08f) * 0.5 + 0.5) * (dw - 64));
                g.fill(px, dy + 41, px + 4, dy + 43, 0xFF181C24);
                g.fill(px + 1, dy + 41, px + 3, dy + 42, 0x885A687A);
            }
            case "karma" -> {
                // Alternating gentle gleam on Krampus ember (left) and Saint star (right)
                float pulse = 0.5f + 0.5f * (float) Math.sin(animTicks * 0.10f);
                int aGold = (int) (80 + pulse * 130);
                int aRed = (int) (80 + (1f - pulse) * 130);
                g.fill(dx + 22, dy + 16, dx + 26, dy + 20, (aRed << 24) | 0xFF5538);
                g.fill(dx + dw - 28, dy + 16, dx + dw - 24, dy + 20, (aGold << 24) | 0xFFE878);
            }
            default -> {}
        }
    }

    private static void drawCrystalFlake(GuiGraphics g, Flake f) {
        int u, sz;
        if (f.spriteIdx == 0) {
            u = 0;
            sz = 5;
        } else if (f.spriteIdx == 1) {
            u = 8;
            sz = 7;
        } else {
            u = 18;
            sz = 9;
        }
        RenderSystem.setShaderColor(0.92f, 0.97f, 1.0f, f.alpha);
        g.blit(
                AlmanacRecipeWidget.WIDGETS_TEX,
                Math.round(f.x), Math.round(f.y),
                u, 32, sz, sz,
                AlmanacRecipeWidget.WIDGETS_W, AlmanacRecipeWidget.WIDGETS_H
        );
    }
}

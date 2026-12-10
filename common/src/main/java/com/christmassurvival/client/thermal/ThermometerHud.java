package com.christmassurvival.client.thermal;

import com.christmassurvival.block.ThermometerBlockEntity;
import com.christmassurvival.network.SyncAirTempPayload;
import com.christmassurvival.thermal.AirTemperature;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The thermometer readout beside the hotbar: a little glass thermometer whose red column rises and falls, the
 * temperature, and where it was read (outside, under a roof, in the house, in the banya, by the fire). The line
 * under it says when you are freezing (the cyan rim on the hearts) or warming up (the golden rim).
 * Shown while you wear or hold a thermometer, or look at a placed one.
 */
public final class ThermometerHud {
    private ThermometerHud() {}

    private static float personalC = Float.NaN;
    private static float personalAir = Float.NaN;
    private static float lastC = Float.NaN, lastAir = Float.NaN;
    private static int lastSource;
    private static boolean lastPlaced;
    private static float visible;
    private static long lastFrame;
    private static int personalSource;
    private static long personalAt = Long.MIN_VALUE / 2;
    private static float shownC = Float.NaN;

    public static void apply(SyncAirTempPayload p) {
        personalC = p.c();
        personalAir = p.air();
        personalSource = p.source();
        Minecraft mc = Minecraft.getInstance();
        personalAt = mc.level != null ? mc.level.getGameTime() : 0L;
    }

    public static void clear() {
        personalC = Float.NaN;
        shownC = Float.NaN;
    }

    /** -30 °C .. +40 °C as 0..1 up the column. */
    public static float column(float c) {
        return Mth.clamp((c + 30f) / 70f, 0f, 1f);
    }

    public static int colour(float c) {
        if (c < -15f) return 0xFF7FB2FF;
        if (c < 0f) return 0xFFA8E4FF;
        if (c < 15f) return 0xFFF2F2F2;
        if (c < 30f) return 0xFFFFC066;
        return 0xFFFF6A4A;
    }

    public static String text(float c) {
        int r = Math.round(c);
        return (r > 0 ? "+" : "") + r + "°C";
    }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0f : Math.min(0.25f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        if (mc.player == null || mc.level == null || ModWearables.THERMOMETER == null) {
            visible = 0f;
            return;
        }
        float c = Float.NaN, air = Float.NaN;
        int source = 0;
        boolean placed = false, want = false;
        // A placed thermometer you look at
        HitResult hit = mc.hitResult;
        if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK
                && mc.level.getBlockEntity(bh.getBlockPos()) instanceof ThermometerBlockEntity be && !Float.isNaN(be.c())) {
            c = be.c();
            air = be.air();
            source = be.source().ordinal();
            placed = true;
            want = true;
        } else {
            var item = ModWearables.THERMOMETER.get();
            want = mc.player.getMainHandItem().is(item) || mc.player.getOffhandItem().is(item)
                    || WearableQuery.wears(mc.player, item);
            long age = mc.level.getGameTime() - personalAt;
            if (want && age >= 0L && age < 60L) {
                c = personalC;
                air = personalAir;
                source = personalSource;
            }
        }

        // slide in when taken out, slide away when put away (drawing the last reading on the way out)
        visible = Mth.clamp(visible + (want ? dt : -dt) / 0.2f, 0f, 1f);
        if (visible <= 0f) {
            shownC = Float.NaN;
            return;
        }
        if (want && !Float.isNaN(c)) {
            lastC = c;
            lastAir = air;
            lastSource = source;
            lastPlaced = placed;
        } else if (want) {
            lastC = Float.NaN;
        }
        if (mc.options.hideGui) return;
        c = lastC;
        // the figures and the column run smoothly to the reading, the same at any frame rate
        if (!Float.isNaN(c)) {
            shownC = Float.isNaN(shownC) ? c : shownC + (c - shownC) * (1f - (float) Math.exp(-dt / 0.6f));
        }
        float frost = ClientThermalState.frost();

        Font font = mc.font;
        float ease = 1f - (1f - visible) * (1f - visible);
        int alpha = Math.max(8, Math.round(255 * ease));
        Component line1 = Component.literal(Float.isNaN(shownC) ? "…" : text(shownC));
        int trend = Float.isNaN(lastAir) || Float.isNaN(c) || Math.abs(lastAir - c) < 0.75f ? 0 : lastAir > c ? 1 : -1;
        Component line2 = status(c, lastSource, lastPlaced, frost);
        int w = g.guiWidth(), h = g.guiHeight();
        int arrowW = trend != 0 ? font.width("↑") + 2 : 0;
        int textW = Math.max(font.width(line1) + arrowW, font.width(line2));
        int pw = 16 + textW + 6, ph = 24;
        int x = w / 2 + 91 + 6;
        if (mc.options.mainHand().get() == HumanoidArm.LEFT && !mc.player.getOffhandItem().isEmpty()) x += 29;
        x = Math.min(x, w - pw - 2);
        int y = h - ph - 1 + Math.round((1f - ease) * 10f);

        g.fill(x, y, x + pw, y + ph, withAlpha(0x90101418, alpha));
        g.fill(x, y, x + pw, y + 1, withAlpha(0x40FFFFFF, alpha));
        drawThermometer(g, x + 4, y + 3, shownC, alpha);
        int textColour = Float.isNaN(shownC) ? 0xFFAAAAAA : colour(shownC);
        g.drawString(font, line1, x + 14, y + 3, withAlpha(textColour, alpha), true);
        if (trend != 0) {
            // the arrow says where the column is heading, and pulses while it is still on its way
            float pulse = 0.6f + 0.4f * (float) Math.sin(now / 1e9 * Math.PI * 2 * 0.8);
            int col = trend > 0 ? 0xFFFFB050 : 0xFF7FC8FF;
            g.drawString(font, trend > 0 ? "↑" : "↓", x + 14 + font.width(line1) + 2, y + 3,
                    withAlpha(col, Math.round(alpha * pulse)), true);
        }
        g.drawString(font, line2, x + 14, y + 13, withAlpha(0xFFFFFFFF, alpha), true);
    }

    private static int withAlpha(int argb, int alpha) {
        int a = (argb >>> 24) * Mth.clamp(alpha, 0, 255) / 255;
        return Math.max(a, 4) << 24 | (argb & 0xFFFFFF);
    }

    private static Component status(float c, int source, boolean placed, float frost) {
        if (!placed && frost >= 1f && ClientThermalState.frostDirection() > 0) {
            return Component.translatable("gui.christmassurvival.thermometer.freezing", Math.round(frost)).withStyle(ChatFormatting.AQUA);
        }
        if (!placed && frost >= 1f) {
            return Component.translatable("gui.christmassurvival.thermometer.thawing", Math.round(frost)).withStyle(ChatFormatting.GOLD);
        }
        var all = AirTemperature.Source.values();
        String key = all[Mth.clamp(source, 0, all.length - 1)].name().toLowerCase(java.util.Locale.ROOT);
        return Component.translatable("gui.christmassurvival.thermometer.source." + key).withStyle(ChatFormatting.GRAY);
    }

    /** A 7 x 18 glass thermometer: bulb at the bottom, the red column up the tube. */
    private static void drawThermometer(GuiGraphics g, int x, int y, float c, int alpha) {
        int tubeTop = y, tubeBottom = y + 12;
        int glassEdge = withAlpha(0xFF3A4048, alpha), glass = withAlpha(0xFFDDE6EE, alpha), red = withAlpha(0xFFD8262A, alpha);
        g.fill(x + 2, tubeTop, x + 5, tubeBottom + 1, glassEdge);
        g.fill(x + 3, tubeTop + 1, x + 4, tubeBottom + 1, glass);
        for (int k = 0; k <= 4; k++) g.fill(x + 5, tubeTop + 1 + k * 3, x + 6, tubeTop + 2 + k * 3, withAlpha(0xFF9AA4AE, alpha));
        g.fill(x + 1, tubeBottom, x + 6, tubeBottom + 5, glassEdge);
        g.fill(x, tubeBottom + 1, x + 7, tubeBottom + 4, glassEdge);
        g.fill(x + 1, tubeBottom + 1, x + 6, tubeBottom + 4, red);
        g.fill(x + 2, tubeBottom, x + 5, tubeBottom + 5, red);
        g.fill(x + 2, tubeBottom + 1, x + 3, tubeBottom + 2, withAlpha(0xFFFF9A8A, alpha));
        if (Float.isNaN(c)) return;
        // the column's top moves by sub-pixels: the last pixel fades in as it fills
        float len = column(c) * 11f;
        int full = (int) len;
        if (full > 0) g.fill(x + 3, tubeBottom + 1 - full, x + 4, tubeBottom + 1, red);
        float part = len - full;
        if (part > 0.05f && full < 11) {
            g.fill(x + 3, tubeBottom - full, x + 4, tubeBottom + 1 - full, withAlpha(0xFFD8262A, Math.round(alpha * part)));
        }
    }
}

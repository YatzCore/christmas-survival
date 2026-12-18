package com.christmassurvival.client.sports;

import com.christmassurvival.item.CurlingStoneItem;
import com.christmassurvival.item.HockeyPuckItem;
import com.christmassurvival.item.HockeyStickItem;
import com.christmassurvival.item.RefereeWhistleItem;
import com.christmassurvival.network.SyncSportsMatchPayload;
import com.christmassurvival.sports.IceSportsTeam;
import com.christmassurvival.sports.SportsMatchManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Broadcast-style Winter Ice Sports HUD (fully localized EN / RU):
 * - Top-center frosted scoreboard pill: [RED score] | [P1 02:45 / END 1] | [score BLUE]
 * - Animated GOAL!! / CURLING END broadcast banner below the scoreboard
 * - Slapshot and curling delivery charge meters
 */
public final class SportsHudOverlay {
    private SportsHudOverlay() {}

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;

        SyncSportsMatchPayload st = ClientSportsState.get();
        boolean holdingSportsItem = isSportsItem(player.getMainHandItem()) || isSportsItem(player.getOffhandItem());
        boolean wearingTeamGear = IceSportsTeam.hasAnySportsGear(player);
        boolean showScoreboard = ClientSportsState.hasActiveMatchOrScore() || holdingSportsItem || wearingTeamGear;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;

        int belowScore = showScoreboard ? renderScoreboardPill(g, font, sw, st, player) : 6;

        // Charge power meter when winding up a Hockey Slapshot or Curling Stone delivery
        if (player.isUsingItem()) {
            ItemStack use = player.getUseItem();
            if (use.getItem() instanceof HockeyStickItem) {
                int held = use.getUseDuration(player) - player.getUseItemRemainingTicks();
                float pct = Mth.clamp(held / (float) HockeyStickItem.maxChargeTicks(player), 0f, 1f);
                String label = Component.translatable(pct >= 0.85f
                        ? "hud.christmassurvival.sports.slapshot_max"
                        : "hud.christmassurvival.sports.slapshot_power").getString();
                int barCol = pct >= 0.85f ? 0xFFFF5242 : (pct >= 0.45f ? 0xFFFFC848 : 0xFF6CD4FF);
                // Keep the charge readout clear of the two moving hands and the taped blade.
                int meterY = mc.options.getCameraType().isFirstPerson() ? belowScore + 12 : sh - 54;
                renderChargeBar(g, font, sw, meterY, pct, label, barCol);
            } else if (use.getItem() instanceof CurlingStoneItem) {
                int held = use.getUseDuration(player) - player.getUseItemRemainingTicks();
                float pct = Mth.clamp(held / 20.0f, 0f, 1f);
                String label = Component.translatable(player.isShiftKeyDown()
                        ? "hud.christmassurvival.sports.curling_left"
                        : "hud.christmassurvival.sports.curling_right").getString();
                renderChargeBar(g, font, sw, sh - 54, pct, label, 0xFF66D8FF);
            }
        }
    }

    private static int renderScoreboardPill(GuiGraphics g, Font font, int sw, SyncSportsMatchPayload st, LocalPlayer player) {
        int pillW = 216;
        int pillH = 22;
        int x0 = (sw - pillW) / 2;
        int y0 = 6;

        // Frosted dark navy-ice glass frame
        g.fill(x0 - 1, y0 - 1, x0 + pillW + 1, y0 + pillH + 1, 0xCC9AD2FF);
        g.fill(x0, y0, x0 + pillW, y0 + pillH, 0xCC111928);

        String redLabel = Component.translatable("hud.christmassurvival.sports.red").getString();
        String blueLabel = Component.translatable("hud.christmassurvival.sports.blue").getString();

        // Red Team side block
        g.fill(x0 + 2, y0 + 2, x0 + 66, y0 + pillH - 2, 0xD8B82528);
        g.drawString(font, redLabel, x0 + 7, y0 + 7, 0xFFFFFFFF, true);
        String redStr = String.valueOf(st.redScore());
        g.drawString(font, redStr, x0 + 60 - font.width(redStr), y0 + 7, 0xFFFFF2B8, true);

        // Blue Team side block
        g.fill(x0 + pillW - 66, y0 + 2, x0 + pillW - 2, y0 + pillH - 2, 0xD81E5AB8);
        String blueStr = String.valueOf(st.blueScore());
        g.drawString(font, blueStr, x0 + pillW - 60, y0 + 7, 0xFFFFF2B8, true);
        g.drawString(font, blueLabel, x0 + pillW - 6 - font.width(blueLabel), y0 + 7, 0xFFFFFFFF, true);

        // Center clock / period / mode indicator
        String centerTop = st.mode() == SportsMatchManager.MODE_CURLING
                ? Component.translatable("hud.christmassurvival.sports.end", st.period()).getString()
                : Component.translatable("hud.christmassurvival.sports.period_clock",
                        st.period(), ClientSportsState.formatClock(st.timerTicks())).getString();
        int cw = font.width(centerTop);
        g.drawString(font, centerTop, x0 + (pillW - cw) / 2, y0 + 7, st.running() ? 0xFF8CFFAD : 0xFFDCEBFF, true);

        // Small local team indicator badge right under the pill
        int localTeam = st.localTeam();
        if (localTeam < 0) {
            IceSportsTeam gearTeam = IceSportsTeam.detectFromGear(player);
            if (gearTeam != null) localTeam = gearTeam.ordinal();
        }
        int nextY = y0 + pillH + 3;
        if (localTeam == 0 || localTeam == 1) {
            String tag = Component.translatable(localTeam == 0
                    ? "hud.christmassurvival.sports.your_red"
                    : "hud.christmassurvival.sports.your_blue").getString();
            int tw = font.width(tag) + 10;
            int tx = (sw - tw) / 2;
            int bg = localTeam == 0 ? 0xB8981E20 : 0xB8184B98;
            g.fill(tx, nextY, tx + tw, nextY + 11, bg);
            g.drawString(font, tag, tx + 5, nextY + 2, 0xFFFFFFFF, false);
            nextY += 14;
        }

        // Dramatic animated broadcast banner (GOAL!! / FACEOFF / END SCORE)
        if (st.bannerTicks() > 0 && st.bannerText() != null && !st.bannerText().isEmpty()) {
            String text = st.bannerText();
            int bw = Math.max(120, font.width(text) + 18);
            int bx = (sw - bw) / 2;
            g.fill(bx - 1, nextY - 1, bx + bw + 1, nextY + 15, st.bannerColorArgb());
            g.fill(bx, nextY, bx + bw, nextY + 14, 0xDD101624);
            g.drawString(font, text, bx + (bw - font.width(text)) / 2, nextY + 3, 0xFFFFFFFF, true);
            nextY += 17;
        }
        return nextY;
    }

    private static void renderChargeBar(GuiGraphics g, Font font, int sw, int y0, float pct, String label, int color) {
        int barW = 124;
        int barH = 6;
        int x0 = (sw - barW) / 2;
        g.fill(x0 - 1, y0 - 1, x0 + barW + 1, y0 + barH + 1, 0xCC9AD2FF);
        g.fill(x0, y0, x0 + barW, y0 + barH, 0xCC111928);
        int fillW = (int) (barW * pct);
        if (fillW > 0) {
            g.fill(x0, y0, x0 + fillW, y0 + barH, color);
        }
        int lw = font.width(label);
        g.drawString(font, label, (sw - lw) / 2, y0 - 10, 0xFFEAF6FF, true);
    }

    private static boolean isSportsItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var item = stack.getItem();
        return item instanceof HockeyStickItem
                || item instanceof HockeyPuckItem
                || item instanceof CurlingStoneItem
                || item instanceof RefereeWhistleItem
                || IceSportsTeam.teamOfStack(stack) != null;
    }
}

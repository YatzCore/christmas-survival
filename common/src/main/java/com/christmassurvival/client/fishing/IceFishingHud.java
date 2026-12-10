package com.christmassurvival.client.fishing;

import com.christmassurvival.fishing.FishingBait;
import com.christmassurvival.fishing.FishingLure;
import com.christmassurvival.fishing.IceFishingRules;
import com.christmassurvival.fishing.IceHoleBlock;
import com.christmassurvival.fishing.WinterFishSpecies;
import com.christmassurvival.network.SyncIceFishingPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Compact, frost-framed HUD overlay shown only while actively ice fishing or battling a Trophy fish.
 */
public final class IceFishingHud {
    private IceFishingHud() {}

    public static void render(GuiGraphics g) {
        SyncIceFishingPayload state = ClientIceFishingState.get();
        if (!state.active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        int cx = g.guiWidth() / 2;
        int baseY = g.guiHeight() - 78;

        if (state.phase() == SyncIceFishingPayload.PHASE_WAITING) {
            Component text = Component.translatable("hud.christmassurvival.ice_fishing.waiting");
            FishingBait bait = FishingBait.byId(state.baitId());
            Component depthTier = Component.translatable(IceHoleBlock.depthTierKey(state.waterDepth()));
            Component baitLabel = Component.translatable("hud.christmassurvival.bait." + bait.id());
            Component lureLabel = Component.translatable("hud.christmassurvival.lure." + FishingLure.byId(state.lureId()).id());
            Component sub = Component.translatable("hud.christmassurvival.ice_fishing.info",
                    state.waterDepth(), depthTier, lureLabel, baitLabel);
            int tw1 = mc.font.width(text);
            int tw2 = mc.font.width(sub);
            int boxHalf = Math.max(tw1, tw2) / 2 + 6;
            g.fill(cx - boxHalf, baseY - 3, cx + boxHalf, baseY + 21, 0x99101C28);
            g.drawString(mc.font, text, cx - tw1 / 2, baseY, 0xBEE8FF, true);
            g.drawString(mc.font, sub, cx - tw2 / 2, baseY + 10, 0x9AD2EE, false);
            return;
        }

        if (state.phase() == SyncIceFishingPayload.PHASE_BITE) {
            boolean flash = (mc.level != null && (mc.level.getGameTime() / 3) % 2 == 0);
            Component text = Component.translatable("hud.christmassurvival.ice_fishing.bite");
            int tw = mc.font.width(text);
            int bg = flash ? 0xCC5A3808 : 0xCC1C2C3C;
            int col = flash ? 0xFFE36B : 0xFFFFFF;
            g.fill(cx - tw / 2 - 6, baseY - 3, cx + tw / 2 + 6, baseY + 12, bg);
            g.drawString(mc.font, text, cx - tw / 2, baseY, col, true);
            return;
        }

        if (state.phase() == SyncIceFishingPayload.PHASE_TUG) {
            int barW = 128;
            int x0 = cx - barW / 2;
            int y0 = baseY - 14;
            boolean danger = state.tension() >= 0.85f;
            boolean dangerPulse = danger && mc.level != null && ((mc.level.getGameTime() / 2) % 2 == 0);
            int outlineCol = danger
                    ? (dangerPulse ? 0xFFFF2222 : 0xFFFFAA33)
                    : (state.surging() ? 0xFFFF6644 : 0xFF7EC8F0);

            // Frost-framed panel
            g.fill(x0 - 6, y0 - 14, x0 + barW + 6, y0 + 28, 0xCC0D1824);
            g.renderOutline(x0 - 6, y0 - 14, barW + 12, 42, outlineCol);

            WinterFishSpecies sp = WinterFishSpecies.byId(state.speciesId());
            Component title = state.surging()
                    ? Component.translatable("hud.christmassurvival.ice_fishing.surging")
                    : (sp != null ? Component.translatable("hud.christmassurvival.ice_fishing.tug", Component.translatable(sp.translationKey()))
                    : Component.translatable("hud.christmassurvival.ice_fishing.tug_generic"));
            g.drawString(mc.font, title, cx - mc.font.width(title) / 2, y0 - 11,
                    danger ? 0xFFFF5555 : (state.surging() ? 0xFFFF8866 : 0xFFFFD86B), true);

            // Tension bar with highlighted green/gold sweet spot (0.28..0.78)
            int ty = y0 + 2;
            g.fill(x0, ty, x0 + barW, ty + 8, 0xFF1A2633);
            int sweetX0 = x0 + Math.round(barW * IceFishingRules.SWEET_MIN);
            int sweetX1 = x0 + Math.round(barW * IceFishingRules.SWEET_MAX);
            g.fill(sweetX0, ty, sweetX1, ty + 8, 0xFF2E7D4F);
            int redX0 = x0 + Math.round(barW * 0.85f);
            g.fill(redX0, ty, x0 + barW, ty + 8, danger ? 0xFFD62B2B : 0xFF8C2626);

            // Tension needle
            int needleX = x0 + Math.round(barW * Mth.clamp(state.tension(), 0f, 1f));
            g.fill(needleX - 1, ty - 2, needleX + 2, ty + 10, danger ? 0xFFFF4444 : 0xFFFFFFFF);

            // Catch progress bar underneath
            int py = y0 + 14;
            g.fill(x0, py, x0 + barW, py + 5, 0xFF1A2633);
            int fillW = Math.round(barW * Mth.clamp(state.progress(), 0f, 1f));
            g.fill(x0, py, x0 + fillW, py + 5, 0xFF63D4FF);

            Component hint = Component.translatable("hud.christmassurvival.ice_fishing.hint");
            g.drawString(mc.font, hint, cx - mc.font.width(hint) / 2, py + 7, 0xA8C4D8, false);
        }
    }
}

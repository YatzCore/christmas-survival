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

        if (mc.screen != null) return;
        if (state.phase() != SyncIceFishingPayload.PHASE_BITE && state.phase() != SyncIceFishingPayload.PHASE_TUG) {
            String status = switch (state.phase()) {
                case SyncIceFishingPayload.PHASE_JIG_READY -> "jig_ready";
                case SyncIceFishingPayload.PHASE_APPROACH -> "approach";
                case SyncIceFishingPayload.PHASE_DRIFT -> "drift";
                default -> "settling";
            };
            String prefix = "hud.christmassurvival.ice_fishing.";
            var title = Component.translatable(prefix + status);
            var depth = Component.translatable(prefix + "depth", state.waterDepth(),
                    Component.translatable(IceHoleBlock.depthTierKey(state.waterDepth())));
            var tackle = Component.translatable("hud.christmassurvival.lure." + FishingLure.byId(state.lureId()).id())
                    .append(" \u00b7 ").append(Component.translatable("hud.christmassurvival.bait." + FishingBait.byId(state.baitId()).id()));
            var cancel = Component.translatable(prefix + "cancel");
            int accent = switch (state.phase()) {
                case SyncIceFishingPayload.PHASE_APPROACH -> 0xFFFFCF61;
                case SyncIceFishingPayload.PHASE_JIG_READY -> 0xFF70FFCF;
                default -> 0xFF92D9FF;
            };
            var lines = new Component[]{title, depth, tackle, cancel};
            int width = 0;
            for (var line : lines) width = Math.max(width,mc.font.width(line));
            panel(g, mc, width, accent);
            for (int i=0; i<lines.length; i++) {
                g.drawString(mc.font,lines[i],8,4+10*i,i==0 ? accent : i==3 ? 0xFF9EBAD1 : 0xFFE0F4FF,false);
            }
            g.pose().popPose();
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
            boolean danger = state.tension() >= 0.85f;
            boolean dangerPulse = danger && mc.level != null && ((mc.level.getGameTime() / 2) % 2 == 0);
            int outlineCol = danger
                    ? (dangerPulse ? 0xFFFF2222 : 0xFFFFAA33)
                    : (state.surging() ? 0xFFFF6644 : 0xFF7EC8F0);

            WinterFishSpecies sp = WinterFishSpecies.byId(state.speciesId());
            Component title = state.surging()
                    ? Component.translatable("hud.christmassurvival.ice_fishing.surging")
                    : (sp != null ? Component.translatable("hud.christmassurvival.ice_fishing.tug", Component.translatable(sp.translationKey()))
                    : Component.translatable("hud.christmassurvival.ice_fishing.tug_generic"));
            Component hint = Component.translatable("hud.christmassurvival.ice_fishing.hint");
            int barW = Math.max(144, Math.max(mc.font.width(title), mc.font.width(hint)));
            panel(g,mc,barW,outlineCol);
            int x0 = 8;
            g.drawString(mc.font,title,x0,4, danger ? 0xFFFF7777 : 0xFFFFD86B,false);

            // Tension bar with highlighted green/gold sweet spot (0.28..0.78)
            int ty = 15;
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
            int py = 26;
            g.fill(x0, py, x0 + barW, py + 5, 0xFF1A2633);
            int fillW = Math.round(barW * Mth.clamp(state.progress(), 0f, 1f));
            g.fill(x0, py, x0 + fillW, py + 5, 0xFF63D4FF);

            g.drawString(mc.font,hint,x0,34,0xFFE0F4FF,false);
            g.pose().popPose();
        }
    }

    private static void panel(GuiGraphics g, Minecraft mc, int width, int accent) {
        boolean main = mc.player.getMainHandItem().getItem() instanceof com.christmassurvival.fishing.IceFishingRodItem;
        boolean right = main == (mc.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
        float scale = Math.min(1, (g.guiWidth()/2f - 12) / (width + 14));
        g.pose().pushPose();
        g.pose().translate(right ? 6 : g.guiWidth() - 6 - (width + 14)*scale, g.guiHeight()-54-46*scale,0);
        g.pose().scale(scale,scale,1);
        g.fill(0,0,width+14,46,0xCC0D2235);
        g.fill(0,0,2,46,accent);
    }
}

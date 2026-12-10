package com.christmassurvival.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.block.PechMenu;
import com.christmassurvival.thermal.ChimneyTrace;
import com.christmassurvival.thermal.PechRules;
import com.christmassurvival.thermal.RoomScan;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * The stove's interface. Animated: the fire on the hearth flickers and grows with the firewood (embers glow once it
 * has burnt down while the masonry is still hot), the firebox flame burns down like a furnace's, steam rises from the
 * niches while something dries, smoke rolls out over the mouth when the stove has no draught, finished dishes glint,
 * and the house warms up on its thermometer.
 */
public class PechScreen extends AbstractContainerScreen<PechMenu> {
    private static final ResourceLocation TEX = ChristmasSurvival.id("textures/gui/pech.png");
    private static final int FUEL_SCALE = 2400;   // a full firebox flame is two minutes of fire (a piece of coal)

    // sprite sheet (to the right of / below the 176 x 192 background); kept in step with tools/eastern/pech_gui.py
    private static final int FLAME_U = 176, FLAME_V = 0, FLAME_W = 80, FLAME_H = 8, FLAME_FRAMES = 4;
    private static final int EMBER_V = 32;
    private static final int FIRE_ICON_U = 176, FIRE_ICON_V = 40, FIRE_ICON = 14;
    private static final int STEAM_U = 176, STEAM_V = 56, STEAM_W = 8, STEAM_H = 10;
    private static final int SMOKE_U = 176, SMOKE_V = 68, SMOKE_W = 10, SMOKE_H = 8;
    private static final int DRAUGHT_U = 176, DRAUGHT_V = 80, DRAUGHT_W = 16, DRAUGHT_H = 12;
    private static final int HOUSE_U = 176, HOUSE_V = 96, HOUSE_W = 10, HOUSE_H = 9;
    private static final int BAR_U = 176, BAR_V = 108;
    private static final int HEAT_U = 176, HEAT_V = 120, HEAT_W = 76, HEAT_H = 4;
    private static final int GHOST_U = 176, GHOST_V = 128;

    /** Where things are drawn (GUI px); the art draws the frames for these. */
    public static final int HEARTH_X = 48, HEARTH_Y = 50;
    public static final int FIRE_ICON_X = 61, FIRE_ICON_Y = 71;
    public static final int HEAT_X = 50, HEAT_Y = 92;
    public static final int HOUSE_X = 8, HOUSE_Y = 87;
    public static final int DRAUGHT_X = 152, DRAUGHT_Y = 84;
    public static final int MOUTH_TOP = 18;

    public PechScreen(PechMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = PechMenu.WIDTH;
        this.imageHeight = PechMenu.HEIGHT;
        this.inventoryLabelY = PechMenu.PLAYER_INV_Y - 11;
        this.titleLabelY = 5;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (imageWidth - font.width(title)) / 2;
    }

    private float time(float partialTick) {
        return (minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() : 0) + partialTick;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        float t = time(partialTick);
        RenderSystem.enableBlend();
        g.blit(TEX, x, y, 0, 0, imageWidth, imageHeight);

        int fuel = menu.fuelTicks();
        int heat = menu.heat();
        boolean lit = fuel > 0;

        // the glow of the fire on the sooty mouth: pulses gently
        if (lit || heat > 0) {
            float glow = lit ? 0.35f + 0.1f * Mth.sin(t * 0.21f) + 0.05f * Mth.sin(t * 0.67f) : 0.25f * heat / 100f;
            int a = (int) (Mth.clamp(glow, 0f, 1f) * 255f);
            g.fillGradient(x + 46, y + MOUTH_TOP + 4, x + 130, y + HEARTH_Y + FLAME_H, (a / 3) << 24 | 0xFF7020, a << 24 | 0xFF9A30);
        }

        // the fire on the hearth: flickering frames, as high as the firewood allows; embers once burnt down
        if (lit) {
            int frame = (int) (t / 3f) % FLAME_FRAMES;
            float size = Mth.clamp(0.45f + fuel / (float) FUEL_SCALE * 0.55f, 0.45f, 1f);
            int h = Math.max(3, Math.round(FLAME_H * size));
            g.blit(TEX, x + HEARTH_X, y + HEARTH_Y + FLAME_H - h, FLAME_U, FLAME_V + frame * FLAME_H + FLAME_H - h, FLAME_W, h);
        } else if (heat > 0) {
            float pulse = 0.4f + 0.6f * (heat / 100f) * (0.75f + 0.25f * Mth.sin(t * 0.08f));
            g.setColor(1f, 1f, 1f, Mth.clamp(pulse, 0f, 1f));
            g.blit(TEX, x + HEARTH_X, y + HEARTH_Y, FLAME_U, EMBER_V, FLAME_W, FLAME_H);
            g.setColor(1f, 1f, 1f, 1f);
        }

        // the firebox flame: burns down like a furnace's
        if (lit) {
            int h = Mth.clamp(Math.round(FIRE_ICON * Math.min(1f, fuel / (float) FUEL_SCALE)), 1, FIRE_ICON);
            g.blit(TEX, x + FIRE_ICON_X, y + FIRE_ICON_Y + FIRE_ICON - h, FIRE_ICON_U, FIRE_ICON_V + FIRE_ICON - h, FIRE_ICON, h);
        }

        // pots: progress bars, a glint on what is ready
        for (int i = 0; i < PechBlockEntity.OVEN; i++) {
            int sx = x + PechMenu.SLOT_XY[i][0], sy = y + PechMenu.SLOT_XY[i][1];
            if (menu.stack(i).isEmpty()) continue;
            bar(g, sx, sy + 17, menu.done(i) ? 1f : menu.progress(i), menu.done(i) ? 1 : 0);
            if (menu.done(i)) {
                float a = 0.25f + 0.2f * Mth.sin(t * 0.25f + i);
                g.fill(sx, sy, sx + 16, sy + 16, ((int) (a * 255f)) << 24 | 0xFFE080);
            }
        }

        // the firebox and the niches: faint ghosts of what goes there
        ghost(g, PechBlockEntity.FUEL, 0);
        for (int n = 0; n < PechBlockEntity.NICHES; n++) {
            int slot = PechBlockEntity.NICHE + n;
            ghost(g, slot, 1);
            if (menu.stack(slot).isEmpty()) continue;
            int sx = x + PechMenu.SLOT_XY[slot][0], sy = y + PechMenu.SLOT_XY[slot][1];
            bar(g, sx, sy + 17, menu.done(slot) ? 1f : menu.progress(slot), 2);
            if (!menu.done(slot) && heat >= PechBlockEntity.NICHE_MIN_HEAT) steam(g, sx + 4, sy - 2, t, n);
        }

        // the masonry's warmth
        int w = Math.round(HEAT_W * heat / 100f);
        if (w > 0) g.blit(TEX, x + HEAT_X, y + HEAT_Y, HEAT_U, HEAT_V, w, HEAT_H);

        // the house: a cold house, or a warm one
        float room = menu.roomC();
        boolean warm = !Float.isNaN(room) && PechRules.warm(room);
        g.blit(TEX, x + HOUSE_X, y + HOUSE_Y, HOUSE_U + (warm ? HOUSE_W : 0), HOUSE_V, HOUSE_W, HOUSE_H);

        // the draught: smoke up the chimney, or into the room
        ChimneyTrace.Draught d = menu.draught();
        g.blit(TEX, x + DRAUGHT_X, y + DRAUGHT_Y, DRAUGHT_U + d.ordinal() * DRAUGHT_W, DRAUGHT_V, DRAUGHT_W, DRAUGHT_H);
        if (lit && d.good) {
            // a wisp rising from the chimney icon
            float k = (t % 30f) / 30f;
            g.setColor(1f, 1f, 1f, 0.7f * (1f - k));
            g.blit(TEX, x + DRAUGHT_X + 5, y + DRAUGHT_Y - 6 - Math.round(k * 6f), SMOKE_U + 2 * SMOKE_W, SMOKE_V, 6, 6);
            g.setColor(1f, 1f, 1f, 1f);
        }
        RenderSystem.disableBlend();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        // smoke rolls out of the mouth over everything when the stove smokes into the house
        if (menu.fuelTicks() > 0 && !menu.draught().good) smoke(g, time(partialTick));
        renderTooltip(g, mouseX, mouseY);
        List<Component> tip = tooltipAt(mouseX - leftPos, mouseY - topPos);
        if (!tip.isEmpty() && hoveredSlot == null) g.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    private void bar(GuiGraphics g, int x, int y, float k, int kind) {
        g.fill(x, y, x + 16, y + 2, 0xFF1A1210);
        int w = Math.round(16 * Mth.clamp(k, 0f, 1f));
        if (w > 0) g.blit(TEX, x, y, BAR_U, BAR_V + kind * 4, w, 2);
    }

    private void ghost(GuiGraphics g, int slot, int kind) {
        if (!menu.stack(slot).isEmpty()) return;
        int sx = leftPos + PechMenu.SLOT_XY[slot][0], sy = topPos + PechMenu.SLOT_XY[slot][1];
        g.setColor(1f, 1f, 1f, 0.35f);
        g.blit(TEX, sx, sy, GHOST_U + kind * 16, GHOST_V, 16, 16);
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** Three wisps of steam rising and fading over a niche. */
    private void steam(GuiGraphics g, int x, int y, float t, int seed) {
        for (int k = 0; k < 3; k++) {
            float p = ((t + k * 13f + seed * 7f) % 40f) / 40f;
            int frame = (int) (p * 3f) % 3;
            int dx = Math.round(Mth.sin(p * 6.3f + k * 2f) * 2f) + (k - 1) * 3;
            int dy = Math.round(p * 14f);
            g.setColor(1f, 1f, 1f, 0.75f * (1f - p));
            g.blit(TEX, x + dx, y - dy - STEAM_H, STEAM_U + frame * STEAM_W, STEAM_V, STEAM_W, STEAM_H);
        }
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** Grey puffs curling out from under the lintel and up over the stove face. */
    private void smoke(GuiGraphics g, float t) {
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        for (int k = 0; k < 7; k++) {
            float p = ((t * 0.6f + k * 11f) % 60f) / 60f;
            int frame = (k + (int) (t / 10f)) % 2;
            float sway = Mth.sin(p * 5f + k) * 6f;
            int px = leftPos + 52 + (k * 13) % 72 + Math.round(sway);
            int py = topPos + MOUTH_TOP + 2 - Math.round(p * 22f);
            g.setColor(1f, 1f, 1f, 0.55f * (1f - p) * Math.min(1f, p * 5f));
            g.blit(TEX, px, py, SMOKE_U + frame * SMOKE_W, SMOKE_V, SMOKE_W, SMOKE_H);
        }
        g.setColor(1f, 1f, 1f, 1f);
        g.pose().popPose();
        RenderSystem.disableBlend();
    }

    // ---- tooltips ------------------------------------------------------------------------------------------

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<Component> tooltipAt(int mx, int my) {
        List<Component> out = new ArrayList<>();
        if (in(mx, my, FIRE_ICON_X, FIRE_ICON_Y, FIRE_ICON, FIRE_ICON) || in(mx, my, HEARTH_X, HEARTH_Y, 80, FLAME_H)) {
            out.add(PechBlockEntity.fuelText(menu.fuelTicks()));
            if (!menu.draught().good && menu.fuelTicks() > 0) {
                out.add(Component.translatable("gui.christmassurvival.pech.half_speed").withStyle(ChatFormatting.RED));
            }
        } else if (in(mx, my, HEAT_X - 2, HEAT_Y - 2, HEAT_W + 4, HEAT_H + 4)) {
            out.add(Component.translatable("gui.christmassurvival.pech.heat", menu.heat()).withStyle(ChatFormatting.GOLD));
            out.add(Component.translatable("gui.christmassurvival.pech.heat_hint", PechBlockEntity.NICHE_MIN_HEAT).withStyle(ChatFormatting.GRAY));
        } else if (in(mx, my, HOUSE_X, HOUSE_Y - 2, 38, HOUSE_H + 4)) {
            float c = menu.roomC();
            if (Float.isNaN(c)) {
                out.add(Component.translatable("gui.christmassurvival.pech.room_unknown"));
            } else {
                boolean warm = PechRules.warm(c);
                out.add(Component.translatable("gui.christmassurvival.pech.room", Math.round(c))
                        .withStyle(warm ? ChatFormatting.GOLD : ChatFormatting.AQUA));
                String seal = menu.seal().name().toLowerCase(java.util.Locale.ROOT);
                out.add(Component.translatable("gui.christmassurvival.pech.seal." + seal).withStyle(ChatFormatting.GRAY));
                if (warm) {
                    out.add(Component.translatable("gui.christmassurvival.pech.warm_zone").withStyle(ChatFormatting.GREEN));
                } else if (menu.seal() == RoomScan.Seal.SEALED) {
                    out.add(Component.translatable("gui.christmassurvival.pech.warming").withStyle(ChatFormatting.GRAY));
                }
            }
        } else if (in(mx, my, DRAUGHT_X, DRAUGHT_Y, DRAUGHT_W, DRAUGHT_H)) {
            out.add(PechBlockEntity.draughtText(menu.draught(), menu.draughtLength()));
        } else {
            for (int i = 0; i < PechBlockEntity.SLOTS; i++) {
                if (i == PechBlockEntity.FUEL) continue;
                int sx = PechMenu.SLOT_XY[i][0], sy = PechMenu.SLOT_XY[i][1];
                if (!in(mx, my, sx, sy + 16, 16, 4) || menu.stack(i).isEmpty()) continue;
                boolean niche = i >= PechBlockEntity.NICHE;
                if (menu.done(i)) {
                    out.add(Component.translatable(niche ? "gui.christmassurvival.pech.dry" : "gui.christmassurvival.pech.ready").withStyle(ChatFormatting.GREEN));
                } else {
                    int pct = Math.round(menu.progress(i) * 100f);
                    out.add(Component.translatable(niche ? "gui.christmassurvival.pech.drying" : "gui.christmassurvival.pech.cooking", pct));
                    if (niche && menu.heat() < PechBlockEntity.NICHE_MIN_HEAT) {
                        out.add(Component.translatable("gui.christmassurvival.pech.niche_cold").withStyle(ChatFormatting.GRAY));
                    }
                }
            }
        }
        return out;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFF3A2418, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF404040, false);
        float c = menu.roomC();
        String text = Float.isNaN(c) ? "--" : Math.round(c) + "°";
        int color = Float.isNaN(c) ? 0xFF6A5A50 : PechRules.warm(c) ? 0xFFB0400A : 0xFF2A5A8A;
        g.drawString(font, text, HOUSE_X + HOUSE_W + 3, HOUSE_Y + 1, color, false);
        if (menu.seal() == RoomScan.Seal.LEAKING && !Float.isNaN(c) && HOUSE_X + HOUSE_W + 4 + font.width(text) + 6 < HEAT_X - 6) {
            g.drawString(font, "↓", HOUSE_X + HOUSE_W + 4 + font.width(text), HOUSE_Y + 1, 0xFF2A5A8A, false);
        }
    }
}

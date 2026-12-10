package com.christmassurvival.client.fishing;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.fishing.FishingBait;
import com.christmassurvival.fishing.FishingLure;
import com.christmassurvival.fishing.RodTackle;
import com.christmassurvival.fishing.RodTackleMenu;
import com.christmassurvival.fishing.WinterFishSpecies;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The rod's tackle: a lure slot and a bait slot on a strip of lake ice. Beside them it shows what the fitted tackle
 * does: the fish the lure brings (to the right) and how much sooner the bait makes them bite (to the left).
 * Kept in step with tools/eastern/tackle_gui.py.
 */
public class RodTackleScreen extends AbstractContainerScreen<RodTackleMenu> {
    private static final ResourceLocation TEX = ChristmasSurvival.id("textures/gui/rod_tackle.png");
    private static final int GHOST_U = 176, GHOST_V = 0;

    public RodTackleScreen(RodTackleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = RodTackleMenu.WIDTH;
        this.imageHeight = RodTackleMenu.HEIGHT;
        this.inventoryLabelY = RodTackleMenu.PLAYER_INV_Y - 11;
        this.titleLabelY = 5;
    }

    private ItemStack lureStack() {
        return menu.getSlot(RodTackle.LURE).getItem();
    }

    private ItemStack baitStack() {
        return menu.getSlot(RodTackle.BAIT).getItem();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.blit(TEX, x, y, 0, 0, imageWidth, imageHeight, 256, 256);
        if (lureStack().isEmpty()) {
            g.blit(TEX, x + RodTackleMenu.LURE_X, y + RodTackleMenu.LURE_Y, GHOST_U, GHOST_V, 16, 16, 256, 256);
        }
        if (baitStack().isEmpty()) {
            g.blit(TEX, x + RodTackleMenu.BAIT_X, y + RodTackleMenu.BAIT_Y, GHOST_U + 16, GHOST_V, 16, 16, 256, 256);
        }

        // Left: how much sooner they bite with this bait.
        FishingBait bait = FishingBait.fromStack(baitStack());
        int pct = Math.round((1f - bait.waitMultiplier()) * 100f);
        if (pct > 0) {
            Component speed = Component.translatable("gui.christmassurvival.rod_tackle.faster", pct);
            int sx = x + RodTackleMenu.LURE_X - 8 - font.width(speed);
            g.drawString(font, speed, Math.max(x + 7, sx), y + RodTackleMenu.LURE_Y + 4, 0x1F5F86, false);
        }

        // Right: the fish this lure brings.
        List<WinterFishSpecies> drawn = favoured(FishingLure.fromStack(lureStack()));
        int fx = x + RodTackleMenu.BAIT_X + 24;
        for (WinterFishSpecies sp : drawn) {
            g.renderItem(new ItemStack(sp.toItem()), fx, y + RodTackleMenu.BAIT_Y);
            fx += 17;
        }
    }

    /** The species this lure tempts more than a bare hook does, best first (two at most). */
    static List<WinterFishSpecies> favoured(FishingLure lure) {
        if (lure == FishingLure.NONE) return List.of();
        List<WinterFishSpecies> list = new ArrayList<>(Arrays.stream(WinterFishSpecies.values())
                .filter(sp -> lure.weight(sp) > 1.0f)
                .sorted(Comparator.comparingDouble(sp -> -lure.weight(sp)))
                .toList());
        return list.size() > 2 ? list.subList(0, 2) : list;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        Slot hovered = hoveredSlot;
        if (hovered != null && !hovered.hasItem() && hovered.index < RodTackle.SLOTS && menu.getCarried().isEmpty()) {
            String key = hovered.index == RodTackle.LURE ? "lure" : "bait";
            g.renderComponentTooltip(font, List.of(
                    Component.translatable("gui.christmassurvival.rod_tackle." + key),
                    Component.translatable("gui.christmassurvival.rod_tackle." + key + ".hint").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }
        // Hovering a fish icon names it.
        List<WinterFishSpecies> drawn = favoured(FishingLure.fromStack(lureStack()));
        int fx = leftPos + RodTackleMenu.BAIT_X + 24, fy = topPos + RodTackleMenu.BAIT_Y;
        for (WinterFishSpecies sp : drawn) {
            if (mouseX >= fx && mouseX < fx + 16 && mouseY >= fy && mouseY < fy + 16) {
                g.renderTooltip(font, Component.translatable("gui.christmassurvival.rod_tackle.brings",
                        Component.translatable(sp.translationKey())), mouseX, mouseY);
            }
            fx += 17;
        }
    }
}

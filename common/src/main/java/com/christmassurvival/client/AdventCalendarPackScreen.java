package com.christmassurvival.client;

import com.christmassurvival.block.AdventCalendarMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Clean 6×4 custom-gift packing screen for the Advent Calendar. */
public class AdventCalendarPackScreen extends AbstractContainerScreen<AdventCalendarMenu> {
    public AdventCalendarPackScreen(AdventCalendarMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = 93;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xEE2B241E);
        g.renderOutline(x, y, this.imageWidth, this.imageHeight, 0xFFD4AF37);
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 6; c++) {
                int sx = x + 34 + c * 18;
                int sy = y + 16 + r * 18;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF191512);
                g.renderOutline(sx, sy, 18, 18, 0xFF7A6648);
            }
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int sx = x + 7 + c * 18;
                int sy = y + 103 + r * 18;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF191512);
                g.renderOutline(sx, sy, 18, 18, 0xFF555555);
            }
        }
        for (int c = 0; c < 9; c++) {
            int sx = x + 7 + c * 18;
            int sy = y + 161;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF191512);
            g.renderOutline(sx, sy, 18, 18, 0xFF555555);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}

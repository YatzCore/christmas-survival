package com.christmassurvival.client;

import com.christmassurvival.delivery.WishlistMailRules;
import com.christmassurvival.network.AdventCalendarActionPayload;
import com.christmassurvival.network.SyncAdventCalendarPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Interactive 24-Door Advent Calendar UI synced from server calendar state. */
public class AdventCalendarScreen extends Screen {
    private SyncAdventCalendarPayload state;

    public AdventCalendarScreen(SyncAdventCalendarPayload state) {
        super(Component.translatable("block.christmassurvival.advent_calendar"));
        this.state = state;
    }

    public void applyUpdate(SyncAdventCalendarPayload next) {
        if (next.pos().equals(this.state.pos())) {
            this.state = next;
            this.rebuildWidgets();
        }
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = Math.max(24, (this.height - 176) / 2);

        for (int i = 0; i < 24; i++) {
            int col = i % 6;
            int row = i / 6;
            int bx = cx - 99 + col * 34;
            int by = top + 30 + row * 28;
            int doorIndex = i;
            boolean opened = WishlistMailRules.isDoorOpen(state.openedMask(), doorIndex);
            boolean unlocked = WishlistMailRules.isDoorUnlocked(state.currentDay(), state.startDay(), doorIndex);
            boolean hasCustom = WishlistMailRules.isDoorOpen(state.packedMask(), doorIndex);

            String label = opened ? "✓" : (unlocked ? (hasCustom ? "★" + (i + 1) : String.valueOf(i + 1)) : "·" + (i + 1) + "·");
            Button btn = Button.builder(Component.literal(label), b ->
                    Services.PLATFORM.sendToServer(new AdventCalendarActionPayload(state.pos(), doorIndex)))
                    .bounds(bx, by, 30, 24).build();
            btn.active = !opened && unlocked;
            this.addRenderableWidget(btn);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int top = Math.max(24, (this.height - 176) / 2);
        g.fill(cx - 112, top - 8, cx + 112, top + 162, 0xCC243022);
        g.renderOutline(cx - 112, top - 8, 224, 170, 0xFFD4AF37);
        super.render(g, mouseX, mouseY, partialTick);

        g.drawCenteredString(this.font, this.title, cx, top + 2, 0xFFE8B0);
        long dayNum = Math.min(24L, Math.max(1L, state.currentDay() - state.startDay() + 1L));
        Component sub = state.packerName() != null && !state.packerName().isEmpty() && state.packedMask() != 0
                ? Component.translatable("gui.christmassurvival.advent.packed_by", state.packerName(), dayNum)
                : Component.translatable("gui.christmassurvival.advent.day", dayNum);
        g.drawCenteredString(this.font, sub, cx, top + 14, 0xA8E0B4);
        g.drawCenteredString(this.font,
                Component.translatable("gui.christmassurvival.advent.pack_hint"), cx, top + 146, 0xBBBBBB);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

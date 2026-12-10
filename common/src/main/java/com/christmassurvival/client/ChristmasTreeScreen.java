package com.christmassurvival.client;

import com.christmassurvival.network.RemoveTreeDecorationPayload;
import com.christmassurvival.network.SyncTreeGuiPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ChristmasTreeScreen extends Screen {
    private static final int PANEL_WIDTH = 316;
    private static final int PANEL_HEIGHT = 238;

    private final SyncTreeGuiPayload data;

    public ChristmasTreeScreen(SyncTreeGuiPayload data) {
        super(Component.translatable("screen.christmassurvival.tree.title"));
        this.data = data;
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        TreeDecorationSlot[] slots = TreeDecorationSlot.values();
        int rowTop = top + 66;
        for (int i = 0; i < slots.length; i++) {
            TreeDecorationSlot slot = slots[i];
            ItemStack stack = i < data.slotItems().size() ? data.slotItems().get(i) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                Button removeBtn = Button.builder(Component.translatable("screen.christmassurvival.tree.remove"), btn ->
                        Services.PLATFORM.sendToServer(new RemoveTreeDecorationPayload(data.treePos(), slot.getId())))
                        .bounds(left + PANEL_WIDTH - 64, rowTop + i * 20 + 1, 52, 16)
                        .build();
                this.addRenderableWidget(removeBtn);
            }
        }

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
                .bounds(left + (PANEL_WIDTH - 90) / 2, top + PANEL_HEIGHT - 25, 90, 20)
                .build());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Festive pine-green & gold frame with warm parchment interior
        graphics.fill(left - 3, top - 3, left + PANEL_WIDTH + 3, top + PANEL_HEIGHT + 3, 0xFF194A2A);
        graphics.fill(left - 1, top - 1, left + PANEL_WIDTH + 1, top + PANEL_HEIGHT + 1, 0xFFD4AF37);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFFF4E8C8);

        // Banner
        graphics.fill(left, top, left + PANEL_WIDTH, top + 24, 0xFF1F5E34);
        graphics.drawCenteredString(this.font, this.title, left + PANEL_WIDTH / 2, top + 8, 0xFFFFE7A0);

        TreeStage stage = data.getStage();
        Component stageInfo = Component.translatable("screen.christmassurvival.tree.stage",
                Component.translatable(stage.getTranslationKey()),
                data.effectiveRadius());
        graphics.drawString(this.font, stageInfo, left + 12, top + 30, 0xFF2B1B12, false);

        String pctText = data.decorationPercent() + "%";
        graphics.drawString(this.font, pctText, left + PANEL_WIDTH - 12 - this.font.width(pctText), top + 30, 0xFF1F6F3D, false);

        // Decoration score progress bar
        int barLeft = left + 12;
        int barTop = top + 43;
        int barWidth = PANEL_WIDTH - 24;
        graphics.fill(barLeft - 1, barTop - 1, barLeft + barWidth + 1, barTop + 8, 0xFF4A3728);
        graphics.fill(barLeft, barTop, barLeft + barWidth, barTop + 7, 0xFFD9C79E);
        int fillWidth = Math.round(barWidth * (data.decorationPercent() / 100.0f));
        graphics.fill(barLeft, barTop, barLeft + fillWidth, barTop + 7, data.decorationPercent() >= 100 ? 0xFFD4AF37 : 0xFF2E8B57);

        // Required star hint
        Component starHint = Component.translatable("screen.christmassurvival.tree.required_star",
                Component.translatable(stage.getRequiredStarTier().getTranslationKey()));
        graphics.drawString(this.font, starHint, left + 12, top + 54, 0xFF6B4F1D, false);

        // 7 Decoration slots list
        TreeDecorationSlot[] slots = TreeDecorationSlot.values();
        int rowTop = top + 66;
        for (int i = 0; i < slots.length; i++) {
            int y = rowTop + i * 20;
            TreeDecorationSlot slot = slots[i];
            ItemStack stack = i < data.slotItems().size() ? data.slotItems().get(i) : ItemStack.EMPTY;
            boolean filled = !stack.isEmpty();

            graphics.fill(left + 10, y, left + PANEL_WIDTH - 10, y + 18, filled ? 0xFFE6D5A9 : 0xFFECDFC0);
            if (filled) {
                graphics.renderItem(stack, left + 13, y + 1);
            } else {
                graphics.fill(left + 14, y + 2, left + 28, y + 16, 0xFFCBB88E);
            }

            Component label = Component.translatable(slot.getNameKey());
            graphics.drawString(this.font, label, left + 34, y + 2, filled ? 0xFF1A5E2B : 0xFF7A6855, false);

            Component bonus = Component.translatable(slot.getBonusKey());
            graphics.drawString(this.font, bonus, left + 34, y + 10, filled ? 0xFF4B3724 : 0xFF998772, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

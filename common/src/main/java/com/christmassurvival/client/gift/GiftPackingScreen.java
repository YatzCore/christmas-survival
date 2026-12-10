package com.christmassurvival.client.gift;

import com.christmassurvival.gift.GiftBoxTier;
import com.christmassurvival.gift.GiftHazardType;
import com.christmassurvival.gift.GiftPackingMenu;
import com.christmassurvival.gift.GiftPayload;
import com.christmassurvival.network.SaveGiftDraftPayload;
import com.christmassurvival.network.SealGiftPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Festive Packing UI for PlayerGiftBoxItem.
 * Supports 1-slot (Paper) or 3x3 (Wooden/Iron/Reinforced) packing, optional To/Note labels,
 * a dynamic Trap Mode toggle for hazard catalysts on Iron/Reinforced boxes, and a Seal button.
 */
public class GiftPackingScreen extends AbstractContainerScreen<GiftPackingMenu> {
    private EditBox toBox;
    private EditBox noteBox;
    private Button trapToggleBtn;
    private Button sealBtn;
    private boolean armAsHazard = false;
    private boolean sealedClicked = false;

    public GiftPackingScreen(GiftPackingMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 186;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = GiftPackingMenu.PLAYER_INV_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        GiftPayload initial = menu.getInitialPayload();

        this.toBox = new EditBox(this.font, leftPos + 82, topPos + 24, 86, 13,
                Component.translatable("gui.christmassurvival.gift.to"));
        this.toBox.setMaxLength(GiftPayload.MAX_RECIPIENT_LENGTH);
        this.toBox.setValue(initial.recipientName());
        this.addRenderableWidget(this.toBox);

        this.noteBox = new EditBox(this.font, leftPos + 82, topPos + 48, 86, 13,
                Component.translatable("gui.christmassurvival.gift.note"));
        this.noteBox.setMaxLength(GiftPayload.MAX_NOTE_LENGTH);
        this.noteBox.setValue(initial.note());
        this.addRenderableWidget(this.noteBox);

        this.trapToggleBtn = Button.builder(Component.empty(), btn -> {
            this.armAsHazard = !this.armAsHazard;
            refreshButtons();
        }).bounds(leftPos + 82, topPos + 65, 86, 14).build();
        this.addRenderableWidget(this.trapToggleBtn);

        this.sealBtn = Button.builder(Component.translatable("gui.christmassurvival.gift.seal"), btn -> {
            this.sealedClicked = true;
            Services.PLATFORM.sendToServer(new SealGiftPayload(
                    toBox.getValue(),
                    noteBox.getValue(),
                    armAsHazard && menu.detectHazardCatalyst() != null
            ));
        }).bounds(leftPos + 82, topPos + 82, 86, 16).build();
        this.addRenderableWidget(this.sealBtn);

        refreshButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    private void refreshButtons() {
        GiftHazardType detected = menu.detectHazardCatalyst();
        if (detected == null) {
            this.armAsHazard = false;
            this.trapToggleBtn.visible = false;
            this.trapToggleBtn.active = false;
        } else {
            this.trapToggleBtn.visible = true;
            this.trapToggleBtn.active = true;
            Component label = armAsHazard
                    ? Component.translatable("gui.christmassurvival.gift.trap_on").withStyle(ChatFormatting.RED)
                    : Component.translatable("gui.christmassurvival.gift.trap_off").withStyle(ChatFormatting.GRAY);
            this.trapToggleBtn.setMessage(label);
        }
        this.sealBtn.active = menu.hasAnyItem();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.toBox.isFocused() || this.noteBox.isFocused()) {
            // Allow Escape to close screen, otherwise route typing to EditBox (don't trigger inventory 'E')
            if (keyCode == 256) {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
            if (this.toBox.keyPressed(keyCode, scanCode, modifiers) || this.noteBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (!sealedClicked && toBox != null && noteBox != null) {
            Services.PLATFORM.sendToServer(new SaveGiftDraftPayload(toBox.getValue(), noteBox.getValue()));
        }
        super.onClose();
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Festive dark-bordered wooden/paper panel
        gfx.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B1D18);
        gfx.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6B8A6);
        // Festive crimson header strip
        gfx.fill(x + 2, y + 2, x + imageWidth - 2, y + 16, 0xFF8C1D18);
        // Gold trim line
        gfx.fill(x + 2, y + 16, x + imageWidth - 2, y + 17, 0xFFD4AF37);

        // Packing slot backgrounds
        GiftBoxTier tier = menu.getTier();
        if (tier.getItemSlots() == 1) {
            drawSlotFrame(gfx, x + 37, y + 35);
        } else {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    drawSlotFrame(gfx, x + 19 + col * 18, y + 17 + row * 18);
                }
            }
        }

        // Player inventory slot backgrounds
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(gfx, x + 7 + col * 18, y + GiftPackingMenu.PLAYER_INV_Y - 1 + row * 18);
            }
        }
        // Hotbar slot backgrounds
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(gfx, x + 7 + col * 18, y + GiftPackingMenu.PLAYER_INV_Y + 57);
        }
    }

    private void drawSlotFrame(GuiGraphics gfx, int sx, int sy) {
        gfx.fill(sx, sy, sx + 18, sy + 18, 0xFF5A4E44);
        gfx.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B7D6B);
    }

    @Override
    protected void renderLabels(GuiGraphics gfx, int mouseX, int mouseY) {
        gfx.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFDF3D0, false);
        gfx.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF3A2E25, false);
        gfx.drawString(this.font, Component.translatable("gui.christmassurvival.gift.to"), 82, 16, 0xFF3A2E25, false);
        gfx.drawString(this.font, Component.translatable("gui.christmassurvival.gift.note"), 82, 40, 0xFF3A2E25, false);
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        super.render(gfx, mouseX, mouseY, partialTick);
        this.renderTooltip(gfx, mouseX, mouseY);
    }
}

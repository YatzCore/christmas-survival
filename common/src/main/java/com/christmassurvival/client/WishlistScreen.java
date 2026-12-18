package com.christmassurvival.client;

import com.christmassurvival.delivery.WishlistTheme;
import com.christmassurvival.network.SaveWishlistLetterPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

/** Festive parchment UI for picking a gift wishlist category and short personal wish note. */
public class WishlistScreen extends Screen {
    private final InteractionHand hand;
    private WishlistTheme selected = WishlistTheme.COZY_DECOR;
    private EditBox noteBox;
    private final Button[] themeButtons = new Button[WishlistTheme.values().length];

    public WishlistScreen(InteractionHand hand) {
        super(Component.translatable("gui.christmassurvival.wishlist.title"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int top = Math.max(24, (this.height - 200) / 2);

        WishlistTheme[] themes = WishlistTheme.values();
        for (int i = 0; i < themes.length; i++) {
            WishlistTheme theme = themes[i];
            int y = top + 24 + i * 22;
            themeButtons[i] = this.addRenderableWidget(Button.builder(
                    themeLabel(theme, theme == selected),
                    btn -> {
                        this.selected = theme;
                        refreshButtons();
                    }).bounds(cx - 105, y, 210, 20).build());
        }

        this.noteBox = new EditBox(this.font, cx - 105, top + 140, 210, 18,
                Component.translatable("gui.christmassurvival.wishlist.note_hint"));
        this.noteBox.setMaxLength(64);
        this.noteBox.setHint(Component.translatable("gui.christmassurvival.wishlist.note_hint"));
        this.addRenderableWidget(this.noteBox);

        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.christmassurvival.wishlist.sign"),
                btn -> {
                    Services.PLATFORM.sendToServer(new SaveWishlistLetterPayload(
                            hand == InteractionHand.OFF_HAND ? 1 : 0,
                            selected.ordinal(),
                            noteBox.getValue().trim()));
                    onClose();
                }).bounds(cx - 105, top + 166, 210, 20).build());
    }

    private void refreshButtons() {
        WishlistTheme[] themes = WishlistTheme.values();
        for (int i = 0; i < themes.length; i++) {
            themeButtons[i].setMessage(themeLabel(themes[i], themes[i] == selected));
        }
    }

    private static Component themeLabel(WishlistTheme theme, boolean active) {
        return Component.literal(active ? "> " : "  ")
                .append(Component.translatable(theme.translationKey()))
                .append(active ? " <" : "");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        int top = Math.max(24, (this.height - 200) / 2);
        g.fill(cx - 118, top - 8, cx + 118, top + 196, 0xCC2A1A14);
        g.renderOutline(cx - 118, top - 8, 236, 204, 0xFFD4AF37);
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, cx, top + 4, 0xFFE8B0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

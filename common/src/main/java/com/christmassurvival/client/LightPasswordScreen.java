package com.christmassurvival.client;

import com.christmassurvival.lights.LightPassword;
import com.christmassurvival.network.LinkWithPasswordPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.UUID;

/** Asks for the password of someone else's protected lights before linking them. */
public class LightPasswordScreen extends Screen {
    private final BlockPos target;
    private final String groupName;
    @org.jetbrains.annotations.Nullable
    private final UUID spanId;
    private EditBox box;

    public LightPasswordScreen(BlockPos target, String groupName, @org.jetbrains.annotations.Nullable UUID spanId) {
        super(Component.translatable("gui.christmassurvival.password.title"));
        this.target = target;
        this.groupName = groupName;
        this.spanId = spanId;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height / 2;
        box = new EditBox(font, cx - 90, cy - 10, 180, 20, Component.translatable("gui.christmassurvival.controller.password"));
        box.setMaxLength(LightPassword.MAX_LENGTH);
        box.setFormatter((s, start) -> FormattedCharSequence.forward("*".repeat(s.length()), Style.EMPTY));
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.translatable("gui.christmassurvival.password.link"), b -> submit())
                .bounds(cx - 90, cy + 18, 86, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(cx + 4, cy + 18, 86, 20).build());
    }

    private void submit() {
        if (box.getValue().isEmpty()) return;
        Services.PLATFORM.sendToServer(new LinkWithPasswordPayload(target, box.getValue(), spanId));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 44, 0xFFE9C46A);
        g.drawCenteredString(font, Component.translatable("gui.christmassurvival.password.prompt", groupName), width / 2, height / 2 - 28, 0xFFCCCCCC);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

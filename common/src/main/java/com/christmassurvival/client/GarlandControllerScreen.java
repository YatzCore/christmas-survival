package com.christmassurvival.client;

import com.christmassurvival.lights.LightColors.Preset;
import com.christmassurvival.lights.LightColors.Swatch;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightMode;
import com.christmassurvival.lights.LightPassword;
import com.christmassurvival.network.UpdateLightGroupPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;

/** Settings of one garland controller. Edits preview at once and reach the server a few times a second. */
public class GarlandControllerScreen extends Screen {
    private static final int W = 280;
    private static final int H = 222;
    private static final int SEND_EVERY = 5;

    private final UUID groupId;
    private LightGroup edit;
    private boolean dirty;
    private int sinceSend;
    private boolean showPassword;
    private String nameDraft;
    private EditBox nameBox;
    private EditBox passwordBox;
    private final List<SwatchButton> swatches = new ArrayList<>();

    public GarlandControllerScreen(UUID groupId) {
        super(Component.translatable("gui.christmassurvival.controller.title"));
        this.groupId = groupId;
        LightGroup cached = LightGroupsClient.get(groupId);
        this.edit = cached != null ? cached.copy() : new LightGroup(groupId);
        this.nameDraft = edit.name;
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    protected void init() {
        int x = left() + 10;
        int y = top() + 20;
        swatches.clear();

        nameBox = new EditBox(font, x, y, 180, 18, Component.translatable("gui.christmassurvival.controller.name"));
        nameBox.setMaxLength(LightGroup.MAX_NAME);
        nameBox.setValue(nameDraft);
        nameBox.setResponder(s -> {
            nameDraft = s;
            edit.name = s.isBlank() ? "Lights" : s;
            changed();
        });
        addRenderableWidget(nameBox);
        addRenderableWidget(Button.builder(Component.translatable("gui.christmassurvival.controller.power",
                        Component.translatable(edit.power ? "gui.christmassurvival.controller.on" : "gui.christmassurvival.controller.off")
                                .withStyle(edit.power ? ChatFormatting.GREEN : ChatFormatting.RED)),
                b -> { edit.power = !edit.power; changed(); rebuildWidgets(); })
                .bounds(x + 186, y, 74, 18).build());

        // 8 modes, 2 rows of 4
        LightMode[] modes = LightMode.values();
        for (int i = 0; i < modes.length; i++) {
            LightMode m = modes[i];
            Component label = Component.translatable(m.translationKey());
            if (m == edit.mode) label = label.copy().withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE);
            addRenderableWidget(Button.builder(label, b -> { edit.mode = m; changed(); rebuildWidgets(); })
                    .bounds(x + (i % 4) * 66, y + 26 + (i / 4) * 22, 62, 18).build());
        }

        int py = y + 76;
        addRenderableWidget(Button.builder(Component.translatable("gui.christmassurvival.controller.colors",
                        Component.translatable(edit.preset.translationKey())),
                b -> { edit.preset = Preset.values()[(edit.preset.ordinal() + 1) % Preset.values().length]; changed(); rebuildWidgets(); })
                .bounds(x, py, 130, 18).build());
        if (edit.preset == Preset.CUSTOM) {
            for (int i = 0; i < edit.custom.size(); i++) {
                SwatchButton sb = new SwatchButton(x + 136 + i * 22, py, i);
                swatches.add(addRenderableWidget(sb));
            }
            if (edit.custom.size() < LightGroup.MAX_CUSTOM) {
                Button add = Button.builder(Component.literal("+"), b -> {
                    edit.custom.add(Swatch.GOLD);
                    changed();
                    rebuildWidgets();
                }).bounds(x + 136 + edit.custom.size() * 22, py, 18, 18).build();
                add.setTooltip(Tooltip.create(Component.translatable("gui.christmassurvival.controller.add_color")));
                addRenderableWidget(add);
            }
        }

        int sy = py + 26;
        addRenderableWidget(new Slider(x, sy, 127, 18, "gui.christmassurvival.controller.speed", 1, 10, edit.speed,
                v -> { edit.speed = v; changed(); }));
        addRenderableWidget(new Slider(x + 133, sy, 127, 18, "gui.christmassurvival.controller.brightness", 0, 100, edit.brightness,
                v -> { edit.brightness = v; changed(); }));

        int wy = sy + 26;
        addRenderableWidget(Button.builder(Component.translatable("gui.christmassurvival.controller.set_password"),
                b -> { showPassword = !showPassword; rebuildWidgets(); })
                .bounds(x, wy, 127, 18).build());
        Button clear = Button.builder(Component.translatable("gui.christmassurvival.controller.clear_password"), b -> {
            send("", true);
            edit.locked = false;
            edit.passwordHash = null;
            rebuildWidgets();
        }).bounds(x + 133, wy, 127, 18).build();
        clear.active = edit.hasPassword();
        addRenderableWidget(clear);

        if (showPassword) {
            passwordBox = new EditBox(font, x, wy + 24, 180, 18, Component.translatable("gui.christmassurvival.controller.password"));
            passwordBox.setMaxLength(LightPassword.MAX_LENGTH);
            passwordBox.setFormatter((s, start) -> FormattedCharSequence.forward("*".repeat(s.length()), Style.EMPTY));
            passwordBox.setHint(Component.translatable("gui.christmassurvival.controller.password").withStyle(ChatFormatting.DARK_GRAY));
            addRenderableWidget(passwordBox);
            addRenderableWidget(Button.builder(Component.translatable("gui.christmassurvival.controller.save"), b -> {
                String pw = passwordBox.getValue();
                if (!pw.isEmpty()) {
                    send(pw, false);
                    edit.locked = true;
                    showPassword = false;
                    rebuildWidgets();
                }
            }).bounds(x + 186, wy + 24, 74, 18).build());
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left() + W - 90, top() + H - 26, 80, 18).build());
    }

    private void changed() {
        dirty = true;
        LightGroupsClient.preview(edit.copy());
    }

    private void send(String newPassword, boolean clear) {
        Services.PLATFORM.sendToServer(new UpdateLightGroupPayload(groupId, edit.save(false), newPassword, clear));
        dirty = false;
        sinceSend = 0;
    }

    /** The server sent fresh group data: our own echo, the linked count, or someone else's edit. */
    public void onServerSync() {
        LightGroup server = LightGroupsClient.get(groupId);
        if (server == null) return;
        if (dirty) { // our unsent edits win (last write wins); keep their live preview
            edit.memberCount = server.memberCount;
            edit.locked = server.locked;
            LightGroupsClient.preview(edit.copy());
            return;
        }
        boolean sameSettings = settingsOf(server).equals(settingsOf(edit));
        boolean lockChanged = server.hasPassword() != edit.hasPassword();
        edit = server.copy();
        if (!sameSettings || lockChanged) {
            nameDraft = edit.name;
            rebuildWidgets(); // another player changed it: show their settings
        }
    }

    private static net.minecraft.nbt.CompoundTag settingsOf(LightGroup g) {
        net.minecraft.nbt.CompoundTag t = g.save(false);
        t.remove("members");
        t.remove("locked");
        return t;
    }

    @Override
    public void tick() {
        super.tick();
        sinceSend++;
        if (dirty && sinceSend >= SEND_EVERY) send("", false);
    }

    @Override
    public void removed() {
        if (dirty) send("", false);
        super.removed();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1) {
            for (SwatchButton sb : swatches) {
                if (sb.isMouseOver(mouseX, mouseY) && edit.custom.size() > 1) {
                    edit.custom.remove(sb.index);
                    changed();
                    rebuildWidgets();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        g.drawCenteredString(font, title, width / 2, y + 6, 0xFFE9C46A);
        Component linked = Component.translatable("gui.christmassurvival.controller.linked", edit.memberCount);
        g.drawString(font, linked, x + 10, y + H - 21, 0xFFCCCCCC);
        if (edit.hasPassword()) {
            g.drawString(font, Component.translatable("gui.christmassurvival.controller.locked"), x + 10, y + H - 34, 0xFF9AA5B1);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, 0xFF8B6B2E);
        g.fill(x, y, x + W, y + H, 0xF0182420);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private class SwatchButton extends Button {
        final int index;

        SwatchButton(int x, int y, int index) {
            super(x, y, 18, 18, Component.empty(), b -> {
                Swatch cur = edit.custom.get(index);
                edit.custom.set(index, Swatch.values()[(cur.ordinal() + 1) % Swatch.values().length]);
                changed();
            }, DEFAULT_NARRATION);
            this.index = index;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Swatch s = index < edit.custom.size() ? edit.custom.get(index) : Swatch.GOLD;
            int border = isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF000000;
            g.fill(getX(), getY(), getX() + width, getY() + height, border);
            g.fill(getX() + 2, getY() + 2, getX() + width - 2, getY() + height - 2, 0xFF000000 | s.rgb());
            if (isHovered()) {
                setTooltip(Tooltip.create(Component.translatable("gui.christmassurvival.controller.swatch." + s.getSerializedName())
                        .append("\n").append(Component.translatable("gui.christmassurvival.controller.swatch_hint").withStyle(ChatFormatting.GRAY))));
            }
        }
    }

    private static class Slider extends AbstractSliderButton {
        private final String key;
        private final int min;
        private final int max;
        private final IntConsumer onChange;

        Slider(int x, int y, int w, int h, String key, int min, int max, int value, IntConsumer onChange) {
            super(x, y, w, h, Component.empty(), (value - min) / (double) (max - min));
            this.key = key;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        private int intValue() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            if (key != null) setMessage(Component.translatable(key, intValue()));
        }

        @Override
        protected void applyValue() {
            onChange.accept(intValue());
        }
    }
}

package com.christmassurvival.client.sculpt;

import com.christmassurvival.network.SelectSculpturePayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.sculpt.SculptingMenu;
import com.christmassurvival.sculpt.SculptingRecipes;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** A four-column pattern book, draggable turntable and one-click batch transfer. */
public final class SculptingScreen extends AbstractContainerScreen<SculptingMenu> {
    private static final int GRID_X = 10, GRID_Y = 25, CELL = 25;
    private static final int INK = 0xFF153142, GOLD = 0xFFFFD384, WHITE = 0xFFF3FAFF;
    private static final String GUI = "gui.christmassurvival.sculpting.";
    private final List<ItemStack> models;
    private static final Size[] SIZES = {Size.SMALL, Size.MEDIUM, Size.LARGE};
    private final int patterns;
    private Size preference = Size.MEDIUM;
    private Button batch;
    private float yaw = 154, pitch = 19;
    private boolean dragging;

    public SculptingScreen(SculptingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = SculptingMenu.WIDTH;
        imageHeight = SculptingMenu.HEIGHT;
        patterns = (int) menu.recipes().stream().filter(e -> e.size() == Size.MEDIUM).count();
        models = menu.recipes().stream().map(entry -> entry.result().get()).toList();
    }

    @Override
    protected void init() {
        super.init();
        batch = addRenderableWidget(Button.builder(Component.empty(), b -> {
            if (minecraft.gameMode != null && menu.getCarried().isEmpty()) {
                minecraft.gameMode.handleInventoryMouseClick(menu.containerId, 1, 0, ClickType.QUICK_MOVE, minecraft.player);
            }
        }).bounds(leftPos + 186, topPos + 174, 82, 20).build());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // All labels are drawn with their panels, outside the slot hitboxes.
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF102631);
        g.fill(x + 2, y + 2, x + 280, y + 226, 0xFF93BBC4);
        g.fill(x + 3, y + 3, x + 279, y + 225, 0xFFE0EDF1);
        g.fillGradient(x + 3, y + 3, x + 279, y + 20, 0xFF28536B, INK);
        g.drawString(font, title, x + 10, y + 8, WHITE, false);
        g.drawString(font, (menu.activeRecipe().pattern() + 1) + " / " + patterns, x + 231, y + 8, GOLD, false);

        for (int i = 0; i < patterns; i++) {
            int bx = x + GRID_X + i % 4 * CELL;
            int by = y + GRID_Y + i / 4 * CELL;
            boolean selected = i == menu.activeRecipe().pattern();
            boolean hover = isHovering(bx - x, by - y, 23, 23, mouseX, mouseY);
            g.fill(bx, by, bx + 23, by + 23, selected ? 0xFFB16A20 : 0xFF7096A8);
            g.fill(bx + 1, by + 1, bx + 22, by + 22, selected ? GOLD : hover ? WHITE : 0xFFBAD6E2);
            g.fill(bx + 2, by + 2, bx + 21, by + 21, selected ? 0xFF17596C : hover ? 0xFF40758B : 0xFF365469);
            g.renderItem(models.get(i), bx + 4, by + 3);
        }
        g.fillGradient(x + 115, y + 25, x + 272, y + 123, 0xFF132E46, 0xFF42798A);
        g.fill(x + 115, y + 105, x + 272, y + 123, INK);
        for (int i = 0; i < 18; i++) {
            int px = x + 121 + i * 47 % 145, py = y + 30 + i * 29 % 64;
            g.fill(px, py, px + 1, py + 1, 0x88CCF3FF);
        }
        g.fill(x + 164, y + 93, x + 223, y + 96, 0x66102E3F);
        g.fill(x + 170, y + 96, x + 217, y + 98, 0x44102E3F);
        model(g, x, y);
        fit(g, Component.translatable(menu.activeRecipe().labelKey()), x + 194, y + 110, 149, WHITE);
        fit(g, playerInventoryTitle, x + 35, y + 131, 51, INK);
        if (!menu.activeRecipe().lantern()) {
            for (int i = 0; i < SIZES.length; i++) {
                int left = 63 + i * 39;
                boolean selected = menu.activeRecipe().size() == SIZES[i];
                boolean hover = isHovering(left, 126, 38, 15, mouseX, mouseY);
                g.fill(x + left, y + 126, x + left + 38, y + 141, selected ? 0xFF17596C : hover ? WHITE : 0xFFBAD6E2);
                fit(g, Component.translatable(GUI + SIZES[i].id), x + left + 19, y + 130, 35, selected ? GOLD : INK);
            }
        }
        for (var slot : menu.slots) {
            int sx = x + slot.x, sy = y + slot.y;
            boolean result = slot == menu.getSlot(1);
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, result ? 0xFFB58236 : 0xFF57798A);
            g.fill(sx, sy, sx + 17, sy + 17, WHITE);
            g.fill(sx, sy, sx + 16, sy + 16, result ? 0xFFF9DB97 : 0xFFA1BECA);
        }
        int cost = menu.activeRecipe().cost();
        int count = menu.getSlot(0).getItem().getCount();
        fit(g, Component.translatable(GUI + (menu.material() == SculptingRecipes.Material.ICE ? "ice_cost" : "snow_cost"),
                count, cost), x + 227, y + 132, 94, count >= cost ? INK : 0xFF963D27);
        int arrow = count >= cost ? 0xFF197555 : 0xFF7594A4;
        g.fill(x + 215, y + 156, x + 234, y + 159, arrow);
        for (int i = 0; i < 6; i++) g.fill(x + 230 + i, y + 152 + i, x + 231 + i, y + 163 - i, arrow);
        fit(g, Component.translatable(GUI + "single"), x + 227, y + 202, 94, INK);
        fit(g, Component.translatable(GUI + "transfer"), x + 227, y + 213, 94, INK);
    }

    private void model(GuiGraphics g, int x, int y) {
        g.flush();
        g.enableScissor(x + 115, y + 25, x + 272, y + 105);
        var poses = g.pose();
        poses.pushPose();
        poses.translate(x + 194, y + 65, 120);
        float scale = menu.activeRecipe().lantern() ? 56 : switch (menu.activeRecipe().size()) {
            case SMALL -> 30;
            case MEDIUM -> 49;
            case LARGE -> 59;
        };
        poses.scale(scale, -scale, scale);
        poses.mulPose(Axis.XP.rotationDegrees(pitch));
        poses.mulPose(Axis.YP.rotationDegrees(yaw));
        minecraft.getItemRenderer().renderStatic(models.get(menu.selectedIndex()), ItemDisplayContext.NONE,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poses, g.bufferSource(), minecraft.level, 0);
        poses.popPose();
        g.flush();
        g.disableScissor();
    }

    private void fit(GuiGraphics g, Component text, int cx, int y, int width, int color) {
        float scale = Math.min(1f, width / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    private int pattern(double x, double y) {
        for (int i = 0; i < patterns; i++) {
            if (isHovering(GRID_X + i % 4 * CELL, GRID_Y + i / 4 * CELL, 23, 23, x, y)) return i;
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int crafts = menu.available();
        batch.active = crafts > 0 && menu.getCarried().isEmpty();
        batch.setMessage(Component.translatable(GUI + "batch", crafts));
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        int i = pattern(mouseX, mouseY);
        if (i >= 0) {
            var entry = menu.recipes().get(menu.indexFor(i, preference));
            g.renderTooltip(font, Component.translatable(GUI + "entry", Component.translatable(entry.labelKey()),
                    entry.cost()), mouseX, mouseY);
        } else if (sizeAt(mouseX, mouseY) != null) {
            g.renderTooltip(font, Component.translatable(GUI + sizeAt(mouseX, mouseY).id + "_hint"), mouseX, mouseY);
        } else if (isHovering(115, 25, 157, 80, mouseX, mouseY) && !dragging) {
            g.renderTooltip(font, Component.translatable(GUI + "drag"), mouseX, mouseY);
        } else if (hoveredSlot == menu.getSlot(0) && !hoveredSlot.hasItem()) {
            g.renderTooltip(font, Component.translatable(GUI + (menu.material() == SculptingRecipes.Material.ICE
                    ? "ice_input" : "snow_input")), mouseX, mouseY);
        }
    }

    private Size sizeAt(double x, double y) {
        if (!menu.activeRecipe().lantern()) {
            for (int i = 0; i < SIZES.length; i++) {
                if (isHovering(63 + i * 39, 126, 38, 15, x, y)) return SIZES[i];
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int i = pattern(x, y);
        Size size = sizeAt(x, y);
        if (button == 0 && (i >= 0 || size != null)) {
            if (size != null) {
                preference = size;
                i = menu.activeRecipe().pattern();
            }
            int index = menu.indexFor(i, preference);
            menu.selectRecipe(index);
            Services.PLATFORM.sendToServer(new SelectSculpturePayload(menu.containerId, index));
            return true;
        }
        if (button == 0 && isHovering(115, 25, 157, 80, x, y)) {
            dragging = true;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging) return super.mouseDragged(x, y, button, dx, dy);
        yaw += (float) dx * 2;
        pitch = Mth.clamp(pitch + (float) dy, -65, 75);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (!dragging) return super.mouseReleased(x, y, button);
        dragging = false;
        return true;
    }
}

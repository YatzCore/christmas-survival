package com.christmassurvival.client.sculpt;

import com.christmassurvival.block.WinterSculptureBlock;
import com.christmassurvival.sculpt.PresetPaint;
import com.christmassurvival.sculpt.PresetSurface;
import com.christmassurvival.sculpt.SculptingRecipes;
import com.christmassurvival.block.CarvedVoxelBlock;
import com.christmassurvival.block.CarvedVoxelBlockEntity;
import com.christmassurvival.item.AuroraBrushItem;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.sculpt.PaintBrush;
import com.christmassurvival.sculpt.Pigment;
import com.christmassurvival.sculpt.SculpturePaint;
import com.christmassurvival.sculpt.VoxelGrid;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;

/** Hover to try a finish on the carving under the cursor. Only use-on can actually paint it. */
public final class AuroraPaletteScreen extends Screen {
    private static final int W = 290, H = 207;
    private static final int INK = 0xFF12324A, SNOW = 0xFFE8F6FB, GOLD = 0xFFFFCE69;
    private static final String KEY = "paint.christmassurvival.";
    private final InteractionHand hand;
    private final Pigment selected;
    private final ItemStack icon;
    private PaintBrush brush;
    private int left, top;
    private VoxelGrid sample;
    private SculptingRecipes.Motif preset;
    private SculptingRecipes.Size size;
    private boolean ice;
    private ItemStack model;
    private Pigment shown;

    public AuroraPaletteScreen(InteractionHand hand, ItemStack stack) {
        super(Component.translatable("item.christmassurvival.aurora_brush"));
        this.hand = hand;
        selected = AuroraBrushItem.pigment(stack);
        brush = AuroraBrushItem.brush(stack);
        icon = stack.copy();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        if (sample != null || preset != null) return;
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && minecraft.level.getBlockState(hit.getBlockPos()).getBlock() instanceof WinterSculptureBlock sculpture) {
            var state = minecraft.level.getBlockState(hit.getBlockPos());
            preset = state.getValue(WinterSculptureBlock.MOTIF);
            size = state.getValue(WinterSculptureBlock.SIZE).size();
            ice = sculpture.isIce();
            return;
        }
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof CarvedVoxelBlockEntity be) {
            sample = be.grid();
            ice = be.getBlockState().getBlock() instanceof CarvedVoxelBlock block && !block.isSnow();
        } else {
            sample = new VoxelGrid(false);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 16; y++) {
                int r = Math.max(Math.abs(2 * x - 15), Math.abs(2 * z - 15));
                int radius = y < 2 ? 5 : y < 7 ? 19 - 2 * y : y < 11 ? 25 - 2 * y : 31 - 2 * y;
                if (r <= radius && Math.abs(2 * x - 15) + Math.abs(2 * z - 15) <= radius * 1.6 + 1) {
                    sample.set(x, y, z, true);
                }
            }
        }
    }

    static void swatch(GuiGraphics g, Pigment color, int x, int y, int w, int h) {
        if (color == Pigment.CLEAR) {
            g.fill(x, y, x + w, y + h, 0xFFF9FDFF);
            for (int i = 0; i < h; i++) g.fill(x + i * w / h, y + i, x + i * w / h + 2, y + i + 1, 0xFFE84A57);
        } else if (color.ordinal() < Pigment.AURORA.ordinal()) {
            g.fill(x, y, x + w, y + h, 0xFF000000 | color.swatch);
        } else {
            for (int i = 0; i < w; i += 2) for (int k = 0; k < h; k += 2) {
                int rgb = color.rgb(i / 2, 15 - k * 16 / h, 0);
                g.fill(x + i, y + k, x + Math.min(w, i + 2), y + Math.min(h, k + 2), 0xFF000000 | rgb);
            }
        }
        g.fill(x, y, x + w, y + 1, 0x55FFFFFF);
        g.fill(x, y + h - 2, x + w, y + h, 0x330B2142);
    }

    private void preview(GuiGraphics g, Pigment color) {
        if (shown != color) {
            shown = color;
            if (preset != null) {
                var design = PresetSurface.of(preset);
                model = PresetPaint.EMPTY.apply(design, design.all(), color)
                        .attach(SculptingRecipes.sculptureStack(ice, preset, size));
            } else {
                model = new ItemStack(ice ? ModItems.CARVED_ICE.get() : ModItems.CARVED_SNOW.get());
                CustomData.update(DataComponents.CUSTOM_DATA, model, tag -> {
                    tag.putLongArray(CarvedVoxelBlockEntity.TAG_VOXELS, sample.rawCopy());
                    SculpturePaint.EMPTY.apply(sample, color).save(tag);
                });
            }
        }
        g.flush();
        g.enableScissor(left + 191, top + 30, left + 280, top + 106);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(left + 235, top + 68, 100);
        pose.scale(54, -54, 54);
        pose.mulPose(Axis.XP.rotationDegrees(18));
        pose.mulPose(Axis.YP.rotationDegrees(153));
        minecraft.getItemRenderer().renderStatic(model, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, pose, g.bufferSource(), minecraft.level, 0);
        pose.popPose();
        g.flush();
        g.disableScissor();
    }

    private static int tileX(int id) {
        return id <= 16 ? 10 + (id - 1) % 8 * 22 : 10 + (id - 17) * 44;
    }

    private Pigment pigmentAt(int x, int y) {
        if (x >= 191 && x < 280 && y >= 126 && y < 143) return Pigment.CLEAR;
        for (int id = 1; id <= 20; id++) {
            int sx = tileX(id), sy = id <= 16 ? 43 + (id - 1) / 8 * 22 : 103;
            if (x >= sx && x < sx + (id <= 16 ? 20 : 42) && y >= sy && y < sy + 20) return Pigment.read(id);
        }
        return null;
    }

    private PaintBrush brushAt(int x, int y) {
        if (x < 10 || x >= 280 || y < 148 || y >= 169) return null;
        return PaintBrush.values()[(x - 10) / 54];
    }

    private void center(GuiGraphics g, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1f, width / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(left + x, top + y, 0);
        g.pose().scale(scale, scale, 1f);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float tick) {
        super.render(g, mx, my, tick);
        int x = left, y = top;
        var hover = pigmentAt(mx - x, my - y);
        var tool = brushAt(mx - x, my - y);
        var color = hover == null ? selected : hover;
        g.fill(x, y, x + W, y + H, INK);
        g.fill(x + 2, y + 2, x + W - 2, y + H - 2, 0xFFABD1DC);
        g.fill(x + 3, y + 3, x + W - 3, y + H - 3, SNOW);
        g.fillGradient(x + 3, y + 3, x + W - 3, y + 24, 0xFF285676, INK);
        g.renderItem(icon, x + 9, y + 5);
        g.drawString(font, title, x + 30, y + 10, SNOW, false);
        g.drawString(font, "×", x + 271, y + 9, GOLD, false);
        g.drawString(font, Component.translatable(KEY + "solids"), x + 11, y + 31, INK, false);
        g.drawString(font, Component.translatable(KEY + "finishes"), x + 11, y + 91, INK, false);
        for (int id = 1; id <= 20; id++) {
            int sx = x + tileX(id), sy = y + (id <= 16 ? 43 + (id - 1) / 8 * 22 : 103);
            int w = id <= 16 ? 20 : 42;
            var pigment = Pigment.read(id);
            g.fill(sx, sy, sx + w, sy + 20, hover == pigment ? INK : selected == pigment ? 0xFFBA731A : 0xFF94B9C8);
            int pad = selected == pigment || hover == pigment ? 3 : 1;
            if (pad == 3) g.fill(sx + 1, sy + 1, sx + w - 1, sy + 19, selected == pigment ? GOLD : -1);
            swatch(g, pigment, sx + pad, sy + pad, w - 2 * pad, 20 - 2 * pad);
        }
        g.fillGradient(x + 191, y + 30, x + 280, y + 106, 0xFF132E46, 0xFF448498);
        g.fill(x + 191, y + 106, x + 280, y + 123, INK);
        preview(g, color);
        center(g, color.label(), 235, 111, 83, SNOW);
        g.fill(x + 191, y + 126, x + 280, y + 143, color == Pigment.CLEAR ? GOLD : 0xFFC1DEEA);
        swatch(g, Pigment.CLEAR, x + 196, y + 130, 9, 9);
        center(g, Pigment.CLEAR.label(), 242, 131, 68, INK);
        g.drawString(font, Component.translatable(KEY + "tools"), x + 11, y + 135, INK, false);
        for (var mode : PaintBrush.values()) {
            int sx = 10 + mode.ordinal() * 54;
            g.fill(x + sx, y + 148, x + sx + 53, y + 169, mode == brush ? INK : tool == mode ? -1 : 0xFFB8D9E7);
            center(g, mode.label(), sx + 26, 155, 49, mode == brush ? GOLD : INK);
        }
        var hint = tool == null ? brush : tool;
        center(g, Component.translatable(KEY + "hint." + hint.name().toLowerCase(java.util.Locale.ROOT)), 145, 175, 264, INK);
        center(g, Component.translatable(KEY + "choose"), 145, 190, 264, 0xFF34647B);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = (int) mx - left, y = (int) my - top;
        var color = pigmentAt(x, y);
        var mode = brushAt(x, y);
        if (mode != null) {
            brush = mode;
            PaintPreview.choose(hand, selected, mode);
        } else if (color != null) {
            PaintPreview.choose(hand, color, brush);
            onClose();
        } else if (x >= 263 && y >= 3 && x < W && y < 24) {
            onClose();
        } else return false;
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.15f));
        return true;
    }
}

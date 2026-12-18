package com.christmassurvival.client.sculpt;

import com.christmassurvival.block.CarvedVoxelBlockEntity;
import com.christmassurvival.block.PresetSculptureBlockEntity;
import com.christmassurvival.block.WinterSculptureBlock;
import com.christmassurvival.sculpt.PresetPaint;
import com.christmassurvival.sculpt.PresetSurface;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.christmassurvival.item.AuroraBrushItem;
import com.christmassurvival.network.SelectPaintPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.sculpt.CarvedShape;
import com.christmassurvival.sculpt.CarvingBrush;
import com.christmassurvival.sculpt.PaintBrush;
import com.christmassurvival.sculpt.Pigment;
import com.christmassurvival.sculpt.VoxelGrid;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;
import net.minecraft.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Preview uses the real mesh instead of drawing a second translucent surface on top. */
public final class PaintPreview {
    public static final KeyMapping OPEN_PALETTE = new KeyMapping("key.christmassurvival.aurora_palette",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.christmassurvival");

    private record Preview(List<VoxelGrid.FaceQuad> source, VoxelGrid.Hit hit, Pigment color, PaintBrush brush,
                           boolean sampling, VoxelShape outline, List<VoxelGrid.FaceQuad> mesh) {}
    private static Preview last;
    record PresetPreview(BlockPos anchor, BlockPos picked, PresetPaint source, PresetSurface.Hit hit,
                         Pigment color, PaintBrush brush, boolean sample, VoxelShape outline, PresetPaint result) {}
    private static PresetPreview preset;

    static PresetPreview preset() {
        var mc = Minecraft.getInstance();
        var hand = hand(mc);
        if (hand == null || mc.options.hideGui || !(mc.hitResult instanceof BlockHitResult pick)
                || pick.getType() != HitResult.Type.BLOCK || mc.level == null
                || !(mc.level.getBlockEntity(pick.getBlockPos()) instanceof PresetSculptureBlockEntity be)) return null;
        var pos = pick.getBlockPos();
        var state = be.getBlockState();
        var part = state.getValue(WinterSculptureBlock.SIZE);
        var facing = state.getValue(WinterSculptureBlock.FACING);
        var surface = PresetSurface.of(state.getValue(WinterSculptureBlock.MOTIF));
        var hit = surface.hit(part, facing, pick.getLocation().subtract(Vec3.atLowerCornerOf(pos)), pick.getDirection());
        if (hit == null) return null;
        var stack = mc.player.getItemInHand(hand);
        boolean sample = mc.player.isSecondaryUseActive();
        var brush = sample ? PaintBrush.POINT : AuroraBrushItem.brush(stack);
        var color = sample ? be.paint().at(surface.slot(hit.cell())) : AuroraBrushItem.pigment(stack);
        if (preset == null || preset.source != be.paint() || !preset.picked.equals(pos) || !preset.hit.equals(hit)
                || preset.color != color || preset.brush != brush || preset.sample != sample) {
            var mask = surface.mask(hit, brush, be.paint());
            var outline = brush == PaintBrush.ALL ? surface.shape(part,facing) : surface.outline(mask,part,facing);
            preset = new PresetPreview(anchor(be),pos,be.paint(),hit,color,brush,sample,outline,
                    sample ? be.paint() : be.paint().apply(surface,mask,color));
        }
        return preset;
    }

    private static BlockPos anchor(PresetSculptureBlockEntity be) {
        var state = be.getBlockState();
        var part = state.getValue(WinterSculptureBlock.SIZE);
        return part.size() == com.christmassurvival.sculpt.SculptingRecipes.Size.LARGE
                ? be.getBlockPos().subtract(part.offset(state.getValue(WinterSculptureBlock.FACING))) : be.getBlockPos();
    }

    static PresetPaint presetColors(PresetSculptureBlockEntity be) {
        if (Util.getMillis() < revealUntil || hand(Minecraft.getInstance()) == null) return be.paint();
        var preview = preset();
        return preview != null && preview.anchor.equals(anchor(be)) ? preview.result : be.paint();
    }

    private static long revealUntil;
    private static long showToolUntil;

    // Keep the newly restored surface visible even when the cursor stays on the last stroke.
    static void revealUndo() {
        revealUntil = Util.getMillis() + 1500;
    }

    private PaintPreview() {}

    private static InteractionHand hand(Minecraft mc) {
        var hand = ChiselPreviewRenderer.hand(mc);
        return hand != null && mc.player.getItemInHand(hand).getItem() instanceof AuroraBrushItem ? hand : null;
    }

    public static void onClientTick() {
        var mc = Minecraft.getInstance();
        while (OPEN_PALETTE.consumeClick()) {
            var hand = hand(mc);
            if (hand != null) open(hand);
        }
        if (hand(mc) == null) { last = null; preset = null; }
    }

    public static void open(InteractionHand hand) {
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) mc.setScreen(new AuroraPaletteScreen(hand, mc.player.getItemInHand(hand)));
    }

    static void choose(InteractionHand hand, Pigment color, PaintBrush brush) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getItemInHand(hand).getItem() instanceof AuroraBrushItem)) return;
        revealUntil = 0;
        AuroraBrushItem.select(mc.player.getItemInHand(hand), color, brush);
        Services.PLATFORM.sendToServer(new SelectPaintPayload(hand, color, brush));
    }

    static void cycle(InteractionHand hand, int step) {
        var stack = Minecraft.getInstance().player.getItemInHand(hand);
        var color = AuroraBrushItem.pigment(stack);
        var brush = AuroraBrushItem.brush(stack);
        if (Screen.hasShiftDown()) brush = brush.cycle(step);
        else color = Pigment.read(Math.floorMod(color.ordinal() + step, Pigment.values().length));
        showToolUntil = Util.getMillis() + 1100;
        choose(hand, color, brush);
    }

    private static Preview preview(CarvedVoxelBlockEntity be) {
        var mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !be.getBlockPos().equals(hit.getBlockPos())
                || mc.options.hideGui) return null;
        var hand = hand(mc);
        if (hand == null) return null;
        var stack = mc.player.getItemInHand(hand);
        var target = CarvingBrush.hit(hit.getBlockPos(), hit.getLocation(), hit.getDirection());
        boolean sample = mc.player.isSecondaryUseActive();
        var brush = sample ? PaintBrush.POINT : AuroraBrushItem.brush(stack);
        var color = sample ? be.paint().get(target.x(), target.y(), target.z()) : AuroraBrushItem.pigment(stack);
        var source = be.quads();
        if (last == null || last.source != source || !last.hit.equals(target) || last.color != color
                || last.brush != brush || last.sampling != sample) {
            var mask = brush.mask(be.grid(), be.paint(), target);
            var paint = sample ? be.paint() : be.paint().apply(mask, color);
            var outline = brush == PaintBrush.ALL ? be.shape() : CarvedShape.of(mask);
            last = new Preview(source, target, color, brush, sample, outline,
                    paint == be.paint() ? source : be.preview(paint));
        }
        return last;
    }

    static List<VoxelGrid.FaceQuad> mesh(CarvedVoxelBlockEntity be) {
        var preview = preview(be);
        return preview == null || Util.getMillis() < revealUntil ? be.quads() : preview.mesh;
    }

    static VoxelShape outline(CarvedVoxelBlockEntity be) {
        var preview = preview(be);
        return preview == null ? be.shape() : preview.outline;
    }

    public static void hud(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        var hand = hand(mc);
        if (hand == null || mc.options.hideGui || mc.level == null) return;
        var stack = mc.player.getItemInHand(hand);
        var color = AuroraBrushItem.pigment(stack);
        Component mode = AuroraBrushItem.brush(stack).label();
        if (mc.player.isSecondaryUseActive() && Util.getMillis() >= showToolUntil
                && mc.hitResult instanceof BlockHitResult hit
                && mc.level.getBlockEntity(hit.getBlockPos()) instanceof CarvedVoxelBlockEntity be) {
            var preview = preview(be);
            if (preview != null) {
                color = preview.color;
                mode = Component.translatable("paint.christmassurvival.sample");
            }
        }
        if (mc.player.isSecondaryUseActive() && Util.getMillis() >= showToolUntil && preset() != null) {
            color = preset.color;
            mode = Component.translatable("paint.christmassurvival.sample");
        }
        var text = color.label().copy().append("  ·  ").append(mode).append("  ").append(
                Component.literal("[").append(OPEN_PALETTE.getTranslatedKeyMessage()).append("]").withColor(0x8FEEDC));
        int width = mc.font.width(text) + 25;
        int x = (g.guiWidth() - width) / 2, y = g.guiHeight() - 79;
        g.fill(x, y, x + width, y + 16, 0xDB0C2035);
        g.fill(x, y + 15, x + width, y + 16, 0xFF000000 | color.swatch);
        AuroraPaletteScreen.swatch(g, color, x + 4, y + 3, 10, 9);
        g.drawString(mc.font, text, x + 18, y + 4, 0xFFFFFFFF, false);
    }
}

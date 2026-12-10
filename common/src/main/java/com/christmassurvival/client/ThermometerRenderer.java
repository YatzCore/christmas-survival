package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.block.ThermometerBlock;
import com.christmassurvival.block.ThermometerBlockEntity;
import com.christmassurvival.client.thermal.ThermometerHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import org.joml.Matrix4f;

/**
 * Draws a placed thermometer's red column (it rises and falls smoothly) and its reading in small figures at the
 * top of the board.
 */
public class ThermometerRenderer implements BlockEntityRenderer<ThermometerBlockEntity> {
    private final Font font;

    public ThermometerRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(ThermometerBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        float c = be.c();
        if (Float.isNaN(c)) return;
        float shown = be.ease();
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof ThermometerBlock)) return;
        Direction front = ThermometerBlock.front(state);
        boolean wall = state.getValue(ThermometerBlock.FACE) == AttachFace.WALL;

        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-yRot(front)));
        // models face north: the board's front is at z 15 px on a wall (7.5 px standing or hanging), the glass tube
        // half a pixel in front of it
        float board = (wall ? 15f : 7.5f) / 16f - 0.5f;
        float tube = board - 0.5f / 16f;
        ps.pushPose();
        ps.translate(0, 0, tube - 0.003f);

        // the red column: from the bulb (y 3.5 px) up the tube (to y 12.5 px), 1 px wide at x 7.5..8.5
        float k = ThermometerHud.column(shown);
        float bottom = 3.5f / 16f, top = bottom + k * (9f / 16f);
        float x0 = -0.5f / 16f, x1 = 0.5f / 16f;
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = ps.last().pose();
        int r = 216, g = 38, b = 42;
        vc.addVertex(m, x0, bottom, 0).setColor(r, g, b, 255);
        vc.addVertex(m, x0, top, 0).setColor(r, g, b, 255);
        vc.addVertex(m, x1, top, 0).setColor(r, g, b, 255);
        vc.addVertex(m, x1, bottom, 0).setColor(r, g, b, 255);
        ps.popPose();

        // the figures, read from the front
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.distanceToSqr(be.getBlockPos().getCenter()) < 12 * 12) {
            float air = be.air();
            String text = ThermometerHud.text(shown)
                    + (Float.isNaN(air) || Math.abs(air - c) < 0.75f ? "" : air > c ? "↑" : "↓");
            float scale = 1f / 96f;
            ps.pushPose();
            ps.translate(0, 14f / 16f, board - 0.003f);
            // as a sign does it: turned to face the reader, x to their right, y down
            ps.mulPose(Axis.YP.rotationDegrees(180));
            ps.scale(scale, -scale, scale);
            float w = font.width(text);
            font.drawInBatch(text, -w / 2f, -4f, ThermometerHud.colour(shown) == 0xFFF2F2F2 ? 0xFF303030 : darker(ThermometerHud.colour(shown)),
                    false, ps.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            ps.popPose();
        }
        ps.popPose();
    }

    private static int darker(int argb) {
        int r = (argb >> 16 & 0xFF) * 6 / 10, g = (argb >> 8 & 0xFF) * 6 / 10, b = (argb & 0xFF) * 6 / 10;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** The blockstate y-rotation that turns a north-facing model to face {@code d}. */
    private static float yRot(Direction d) {
        return switch (d) {
            case EAST -> 90f;
            case SOUTH -> 180f;
            case WEST -> 270f;
            default -> 0f;
        };
    }
}

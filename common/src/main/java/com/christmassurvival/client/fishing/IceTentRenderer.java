package com.christmassurvival.client.fishing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.fishing.IceTentBlock;
import com.christmassurvival.fishing.IceTentBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Seamless 3D BlockEntityRenderer for the Pop-Up 3x3x3 Dyeable Canvas Ice Fishing Tent (Palatka).
 * Renders tapered stitched canvas walls, snow-weighted cream base skirt, rolled-back doorway flaps,
 * framed frosted windows, birch corner/doorway poles, pitched pyramidal roof with rafters, and brass vent finial.
 */
public class IceTentRenderer implements BlockEntityRenderer<IceTentBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/block/ice_tent_atlas.png");
    private static final float TILE = 1.0f / 4.0f;
    private static final float PAD = 0.006f;

    // 4x4 atlas tiles in ice_tent_atlas.png
    private static final int[] T_CANVAS    = {0, 0}; // Neutral bright woven canvas (dyed cleanly)
    private static final int[] T_TRIM      = {1, 0}; // Warm cream stitched trim & snow skirt
    private static final int[] T_POLE      = {2, 0}; // Birch wood pole & rafter grain
    private static final int[] T_LEATHER   = {3, 0}; // Dark leather corner/eave reinforcement
    private static final int[] T_WINDOW    = {0, 1}; // Frosted icy-blue translucent window pane
    private static final int[] T_WIN_FRAME = {1, 1}; // Dark walnut window trim / mullions
    private static final int[] T_FINIAL    = {2, 1}; // Brushed brass peak vent cap

    public IceTentRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(IceTentBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public void render(IceTentBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof IceTentBlock)) return;

        Level level = be.getLevel();
        BlockPos masterPos = be.getBlockPos();
        // Sample light at the open interior floor so the tent never renders pitch-black inside its roof block
        int light = level != null ? LevelRenderer.getLightColor(level, masterPos.below(1)) : packedLight;

        int rgb = be.getDyeColor();
        float cr = ((rgb >> 16) & 0xFF) / 255.0f;
        float cg = ((rgb >> 8) & 0xFF) / 255.0f;
        float cb = (rgb & 0xFF) / 255.0f;

        Direction facing = state.getValue(IceTentBlock.FACING);
        float yRot = switch (facing) {
            case WEST -> -90.0f;
            case NORTH -> 180.0f;
            case EAST -> 90.0f;
            default -> 0.0f; // SOUTH (+Z doorway)
        };

        ps.pushPose();
        ps.translate(0.5f, 0.0f, 0.5f);
        ps.mulPose(Axis.YP.rotationDegrees(yRot));

        // Geometry bounds in local space (master block is at y = +2 above floorCenter, so ice = -2.0)
        final float yFloor = -1.996f;
        final float ySkirt = -1.78f;
        final float yEave  = -0.04f;
        final float yPeak  = 0.84f;

        final float wBot = 1.44f;   // bottom perimeter half-width
        final float wTop = 1.32f;   // tapered eave half-width
        final float wRoof = 1.44f;  // overhanging roof eave half-width
        final float doorX = 0.50f;  // doorway half-width
        final float doorTop = -0.44f;

        // Window bounds on Left (-X), Right (+X), and Back (-Z) walls
        final float winHalf = 0.44f;
        final float winY0 = -1.24f;
        final float winY1 = -0.46f;

        // ---- PASS 1: Opaque Canvas, Cream Skirt, Birch Frame, Flaps & Finial ----
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(ATLAS));

        // 1. Snow-weighted cream base skirt + leather corner scuff guards (non-overlapping corners)
        // Back skirt (-Z)
        drawSolidBox(ps, vc, -1.47f, yFloor, -1.47f, 1.47f, ySkirt, -1.39f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        // Left & Right skirts (-X, +X) trimmed strictly between back & front skirts
        drawSolidBox(ps, vc, -1.47f, yFloor, -1.388f, -1.39f, ySkirt, 1.388f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, 1.39f, yFloor, -1.388f, 1.47f, ySkirt, 1.388f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        // Front left & right skirts (+Z, leaving open doorway)
        drawSolidBox(ps, vc, -1.47f, yFloor, 1.39f, -doorX, ySkirt, 1.47f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, doorX, yFloor, 1.39f, 1.47f, ySkirt, 1.47f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);

        // 2. Four sturdy birch corner poles & two doorway frame poles + leather corner shoes
        float[][] corners = {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
        for (float[] c : corners) {
            float sx = c[0], sz = c[1];
            drawSolidBox(ps, vc, sx * 1.425f - 0.062f, yFloor + 0.002f, sz * 1.425f - 0.062f,
                    sx * 1.425f + 0.062f, ySkirt + 0.04f, sz * 1.425f + 0.062f, T_LEATHER, 1f, 1f, 1f, light, packedOverlay);
            drawTiltedBeam(ps, vc, sx * 1.40f, yFloor, sz * 1.40f, sx * 1.29f, yEave, sz * 1.29f,
                    0.042f, T_POLE, 1f, 1f, 1f, light, packedOverlay);
            // Diagonal roof rafter rising from eave corner to center peak
            drawTiltedBeam(ps, vc, sx * 1.32f, yEave, sz * 1.32f, 0f, yPeak, 0f,
                    0.040f, T_POLE, 1f, 1f, 1f, light, packedOverlay);
        }
        // Front doorway birch poles
        drawTiltedBeam(ps, vc, -doorX, yFloor, 1.40f, -doorX, yEave, 1.29f, 0.038f, T_POLE, 1f, 1f, 1f, light, packedOverlay);
        drawTiltedBeam(ps, vc,  doorX, yFloor, 1.40f,  doorX, yEave, 1.29f, 0.038f, T_POLE, 1f, 1f, 1f, light, packedOverlay);
        // Horizontal eave frame rails (trimmed non-overlapping corners, slightly below eave line)
        drawSolidBox(ps, vc, -wTop, yEave - 0.065f, -wTop, wTop, yEave - 0.005f, -wTop + 0.06f, T_POLE, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, -wTop, yEave - 0.065f, wTop - 0.06f, wTop, yEave - 0.005f, wTop, T_POLE, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, -wTop, yEave - 0.065f, -wTop + 0.062f, -wTop + 0.06f, yEave - 0.005f, wTop - 0.062f, T_POLE, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, wTop - 0.06f, yEave - 0.065f, -wTop + 0.062f, wTop, yEave - 0.005f, wTop - 0.062f, T_POLE, 1f, 1f, 1f, light, packedOverlay);

        // 3. Tapered dyed canvas walls around windows & doorway
        // Back wall (-Z, with central window cutout)
        drawWallWithWindow(ps, vc, false, -1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1,
                cr, cg, cb, 0.84f, light, packedOverlay);
        // Left wall (-X, with central window cutout)
        drawWallWithWindow(ps, vc, true, -1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1,
                cr, cg, cb, 0.78f, light, packedOverlay);
        // Right wall (+X, with central window cutout)
        drawWallWithWindow(ps, vc, true, 1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1,
                cr, cg, cb, 0.88f, light, packedOverlay);

        // Front wall (+Z): Left panel, Right panel, and Doorway Header Lintel
        drawTaperedZPanel(ps, vc, 1, -wBot, -doorX, -wTop, -doorX, ySkirt, yEave, wBot, wTop,
                T_CANVAS, cr, cg, cb, 0.94f, light, packedOverlay);
        drawTaperedZPanel(ps, vc, 1, doorX, wBot, doorX, wTop, ySkirt, yEave, wBot, wTop,
                T_CANVAS, cr, cg, cb, 0.94f, light, packedOverlay);
        drawTaperedZPanel(ps, vc, 1, -doorX, doorX, -doorX, doorX, doorTop, yEave,
                lerp(wBot, wTop, (doorTop - ySkirt) / (yEave - ySkirt)), wTop,
                T_CANVAS, cr, cg, cb, 0.92f, light, packedOverlay);
        // Cream lintel trim bar above doorway
        float lintelZ = lerp(wBot, wTop, (doorTop - ySkirt) / (yEave - ySkirt));
        drawSolidBox(ps, vc, -doorX - 0.03f, doorTop - 0.05f, lintelZ - 0.04f,
                doorX + 0.03f, doorTop + 0.03f, lintelZ + 0.04f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);

        // 4. Rolled-back canvas doorway curtains + cream tie-back straps (offset proud of front wall)
        drawSolidBox(ps, vc, -doorX - 0.14f, ySkirt + 0.04f, 1.33f,
                -doorX + 0.02f, doorTop - 0.02f, 1.465f, T_CANVAS, cr * 0.85f, cg * 0.85f, cb * 0.85f, light, packedOverlay);
        drawSolidBox(ps, vc, doorX - 0.02f, ySkirt + 0.04f, 1.33f,
                doorX + 0.14f, doorTop - 0.02f, 1.465f, T_CANVAS, cr * 0.85f, cg * 0.85f, cb * 0.85f, light, packedOverlay);
        drawSolidBox(ps, vc, -doorX - 0.16f, -1.10f, 1.315f, -doorX + 0.04f, -1.01f, 1.48f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, doorX - 0.04f, -1.10f, 1.315f, doorX + 0.16f, -1.01f, 1.48f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);

        // 5. Pitched 4-sided pyramidal roof + overhanging cream trim + brass/leather peak vent cap
        float capR = 0.16f;
        float capY = yPeak - 0.06f;
        // North slope (-Z)
        drawDoubleQuad(ps, vc,
                -wRoof, yEave, -wRoof, -capR, capY, -capR, capR, capY, -capR, wRoof, yEave, -wRoof,
                T_CANVAS, 0f, 0.45f, -0.89f, cr, cg, cb, 0.88f, light, packedOverlay);
        // South slope (+Z, front)
        drawDoubleQuad(ps, vc,
                wRoof, yEave, wRoof, capR, capY, capR, -capR, capY, capR, -wRoof, yEave, wRoof,
                T_CANVAS, 0f, 0.45f, 0.89f, cr, cg, cb, 0.98f, light, packedOverlay);
        // West slope (-X)
        drawDoubleQuad(ps, vc,
                -wRoof, yEave, wRoof, -capR, capY, capR, -capR, capY, -capR, -wRoof, yEave, -wRoof,
                T_CANVAS, -0.89f, 0.45f, 0f, cr, cg, cb, 0.82f, light, packedOverlay);
        // East slope (+X)
        drawDoubleQuad(ps, vc,
                wRoof, yEave, -wRoof, capR, capY, -capR, capR, capY, capR, wRoof, yEave, wRoof,
                T_CANVAS, 0.89f, 0.45f, 0f, cr, cg, cb, 0.93f, light, packedOverlay);

        // Cream eave valance trim around roof overhang (non-overlapping corners, below roof slope)
        drawSolidBox(ps, vc, -wRoof - 0.01f, yEave - 0.075f, -wRoof - 0.01f, wRoof + 0.01f, yEave - 0.004f, -wRoof + 0.05f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, -wRoof - 0.01f, yEave - 0.075f, wRoof - 0.05f, wRoof + 0.01f, yEave - 0.004f, wRoof + 0.01f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, -wRoof - 0.01f, yEave - 0.075f, -wRoof + 0.052f, -wRoof + 0.05f, yEave - 0.004f, wRoof - 0.052f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, wRoof - 0.05f, yEave - 0.075f, -wRoof + 0.052f, wRoof + 0.01f, yEave - 0.004f, wRoof - 0.052f, T_TRIM, 1f, 1f, 1f, light, packedOverlay);

        // Leather peak collar + brass finial cap
        drawSolidBox(ps, vc, -0.22f, capY - 0.03f, -0.22f, 0.22f, yPeak + 0.02f, 0.22f, T_LEATHER, 1f, 1f, 1f, light, packedOverlay);
        drawSolidBox(ps, vc, -0.10f, yPeak + 0.02f, -0.10f, 0.10f, yPeak + 0.12f, 0.10f, T_FINIAL, 1f, 1f, 1f, light, packedOverlay);

        // Window wooden frames + cross mullions
        drawWindowFrame(ps, vc, false, -1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1, light, packedOverlay);
        drawWindowFrame(ps, vc, true, -1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1, light, packedOverlay);
        drawWindowFrame(ps, vc, true, 1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1, light, packedOverlay);

        // ---- PASS 2: Frosted Translucent Icy-Blue Window Panes ----
        VertexConsumer winVc = buffers.getBuffer(RenderType.entityTranslucent(ATLAS));
        drawWindowGlass(ps, winVc, false, -1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1, light, packedOverlay);
        drawWindowGlass(ps, winVc, true, -1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1, light, packedOverlay);
        drawWindowGlass(ps, winVc, true, 1, ySkirt, yEave, wBot, wTop, winHalf, winY0, winY1, light, packedOverlay);

        ps.popPose();
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static void drawWallWithWindow(PoseStack ps, VertexConsumer vc, boolean xWall, int sign,
                                           float y0, float y1, float wBot, float wTop,
                                           float winHalf, float wy0, float wy1,
                                           float cr, float cg, float cb, float shade, int light, int overlay) {
        float t0 = (wy0 - y0) / (y1 - y0);
        float t1 = (wy1 - y0) / (y1 - y0);
        float wAtWin0 = lerp(wBot, wTop, t0);
        float wAtWin1 = lerp(wBot, wTop, t1);

        if (!xWall) {
            // Bottom apron
            drawTaperedZPanel(ps, vc, sign, -wBot, wBot, -wAtWin0, wAtWin0, y0, wy0, wBot, wAtWin0, T_CANVAS, cr, cg, cb, shade, light, overlay);
            // Top header
            drawTaperedZPanel(ps, vc, sign, -wAtWin1, wAtWin1, -wTop, wTop, wy1, y1, wAtWin1, wTop, T_CANVAS, cr, cg, cb, shade, light, overlay);
            // Left & right piers beside window
            drawTaperedZPanel(ps, vc, sign, -wAtWin0, -winHalf, -wAtWin1, -winHalf, wy0, wy1, wAtWin0, wAtWin1, T_CANVAS, cr, cg, cb, shade, light, overlay);
            drawTaperedZPanel(ps, vc, sign, winHalf, wAtWin0, winHalf, wAtWin1, wy0, wy1, wAtWin0, wAtWin1, T_CANVAS, cr, cg, cb, shade, light, overlay);
        } else {
            drawTaperedXPanel(ps, vc, sign, -wBot, wBot, -wAtWin0, wAtWin0, y0, wy0, wBot, wAtWin0, T_CANVAS, cr, cg, cb, shade, light, overlay);
            drawTaperedXPanel(ps, vc, sign, -wAtWin1, wAtWin1, -wTop, wTop, wy1, y1, wAtWin1, wTop, T_CANVAS, cr, cg, cb, shade, light, overlay);
            drawTaperedXPanel(ps, vc, sign, -wAtWin0, -winHalf, -wAtWin1, -winHalf, wy0, wy1, wAtWin0, wAtWin1, T_CANVAS, cr, cg, cb, shade, light, overlay);
            drawTaperedXPanel(ps, vc, sign, winHalf, wAtWin0, winHalf, wAtWin1, wy0, wy1, wAtWin0, wAtWin1, T_CANVAS, cr, cg, cb, shade, light, overlay);
        }
    }

    private static void drawWindowFrame(PoseStack ps, VertexConsumer vc, boolean xWall, int sign,
                                        float y0, float y1, float wBot, float wTop,
                                        float winHalf, float wy0, float wy1, int light, int overlay) {
        float wAtWin0 = lerp(wBot, wTop, (wy0 - y0) / (y1 - y0));
        float wAtWin1 = lerp(wBot, wTop, (wy1 - y0) / (y1 - y0));
        float wMid = (wAtWin0 + wAtWin1) * 0.5f;
        float yMid = (wy0 + wy1) * 0.5f;
        float t = 0.036f;
        if (!xWall) {
            float z0 = sign * wAtWin0;
            float z1 = sign * wAtWin1;
            float zm = sign * wMid;
            drawSolidBox(ps, vc, -winHalf - t, wy0 - t, z0 - t, winHalf + t, wy0 + t, z0 + t, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawSolidBox(ps, vc, -winHalf - t, wy1 - t, z1 - t, winHalf + t, wy1 + t, z1 + t, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawTiltedBeam(ps, vc, -winHalf, wy0, z0, -winHalf, wy1, z1, t * 0.85f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawTiltedBeam(ps, vc, winHalf, wy0, z0, winHalf, wy1, z1, t * 0.85f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawTiltedBeam(ps, vc, 0f, wy0, z0, 0f, wy1, z1, 0.022f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawSolidBox(ps, vc, -winHalf, yMid - 0.022f, zm - 0.028f, winHalf, yMid + 0.022f, zm + 0.028f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
        } else {
            float x0 = sign * wAtWin0;
            float x1 = sign * wAtWin1;
            float xm = sign * wMid;
            drawSolidBox(ps, vc, x0 - t, wy0 - t, -winHalf - t, x0 + t, wy0 + t, winHalf + t, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawSolidBox(ps, vc, x1 - t, wy1 - t, -winHalf - t, x1 + t, wy1 + t, winHalf + t, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawTiltedBeam(ps, vc, x0, wy0, -winHalf, x1, wy1, -winHalf, t * 0.85f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawTiltedBeam(ps, vc, x0, wy0, winHalf, x1, wy1, winHalf, t * 0.85f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawTiltedBeam(ps, vc, x0, wy0, 0f, x1, wy1, 0f, 0.022f, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
            drawSolidBox(ps, vc, xm - 0.028f, yMid - 0.022f, -winHalf, xm + 0.028f, yMid + 0.022f, winHalf, T_WIN_FRAME, 1f, 1f, 1f, light, overlay);
        }
    }

    private static void drawWindowGlass(PoseStack ps, VertexConsumer vc, boolean xWall, int sign,
                                        float y0, float y1, float wBot, float wTop,
                                        float winHalf, float wy0, float wy1, int light, int overlay) {
        float wAtWin0 = lerp(wBot, wTop, (wy0 - y0) / (y1 - y0));
        float wAtWin1 = lerp(wBot, wTop, (wy1 - y0) / (y1 - y0));
        if (!xWall) {
            float z0 = sign * wAtWin0;
            float z1 = sign * wAtWin1;
            if (sign > 0) {
                drawSingleQuad(ps, vc, -winHalf, wy0, z0, winHalf, wy0, z0, winHalf, wy1, z1, -winHalf, wy1, z1,
                        T_WINDOW, 0f, 0.1f, 1f, 1f, 1f, 1f, 1f, light, overlay);
            } else {
                drawSingleQuad(ps, vc, winHalf, wy0, z0, -winHalf, wy0, z0, -winHalf, wy1, z1, winHalf, wy1, z1,
                        T_WINDOW, 0f, 0.1f, -1f, 1f, 1f, 1f, 1f, light, overlay);
            }
        } else {
            float x0 = sign * wAtWin0;
            float x1 = sign * wAtWin1;
            if (sign > 0) {
                drawSingleQuad(ps, vc, x0, wy0, winHalf, x0, wy0, -winHalf, x1, wy1, -winHalf, x1, wy1, winHalf,
                        T_WINDOW, 1f, 0.1f, 0f, 1f, 1f, 1f, 1f, light, overlay);
            } else {
                drawSingleQuad(ps, vc, x0, wy0, -winHalf, x0, wy0, winHalf, x1, wy1, winHalf, x1, wy1, -winHalf,
                        T_WINDOW, -1f, 0.1f, 0f, 1f, 1f, 1f, 1f, light, overlay);
            }
        }
    }

    private static void drawTaperedZPanel(PoseStack ps, VertexConsumer vc, int sign,
                                          float x0b, float x1b, float x0t, float x1t,
                                          float y0, float y1, float w0, float w1,
                                          int[] tile, float cr, float cg, float cb, float shade, int light, int overlay) {
        float z0 = sign * w0;
        float z1 = sign * w1;
        if (sign > 0) {
            drawDoubleQuad(ps, vc, x0b, y0, z0, x1b, y0, z0, x1t, y1, z1, x0t, y1, z1,
                    tile, 0f, 0.1f, 1f, cr, cg, cb, shade, light, overlay);
        } else {
            drawDoubleQuad(ps, vc, x1b, y0, z0, x0b, y0, z0, x0t, y1, z1, x1t, y1, z1,
                    tile, 0f, 0.1f, -1f, cr, cg, cb, shade, light, overlay);
        }
    }

    private static void drawTaperedXPanel(PoseStack ps, VertexConsumer vc, int sign,
                                          float z0b, float z1b, float z0t, float z1t,
                                          float y0, float y1, float w0, float w1,
                                          int[] tile, float cr, float cg, float cb, float shade, int light, int overlay) {
        float x0 = sign * w0;
        float x1 = sign * w1;
        if (sign > 0) {
            drawDoubleQuad(ps, vc, x0, y0, z1b, x0, y0, z0b, x1, y1, z0t, x1, y1, z1t,
                    tile, 1f, 0.1f, 0f, cr, cg, cb, shade, light, overlay);
        } else {
            drawDoubleQuad(ps, vc, x0, y0, z0b, x0, y0, z1b, x1, y1, z1t, x1, y1, z0t,
                    tile, -1f, 0.1f, 0f, cr, cg, cb, shade, light, overlay);
        }
    }

    private static void drawTiltedBeam(PoseStack ps, VertexConsumer vc,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float r, int[] tile, float cr, float cg, float cb, int light, int overlay) {
        // Outward-facing single-sided prism faces (never z-fights or shows backfaces)
        drawSingleQuad(ps, vc, x0 + r, y0, z0 - r, x0 - r, y0, z0 - r, x1 - r, y1, z1 - r, x1 + r, y1, z1 - r,
                tile, 0, 0, -1, cr, cg, cb, 0.86f, light, overlay);
        drawSingleQuad(ps, vc, x0 - r, y0, z0 + r, x0 + r, y0, z0 + r, x1 + r, y1, z1 + r, x1 - r, y1, z1 + r,
                tile, 0, 0, 1, cr, cg, cb, 0.92f, light, overlay);
        drawSingleQuad(ps, vc, x0 - r, y0, z0 - r, x0 - r, y0, z0 + r, x1 - r, y1, z1 + r, x1 - r, y1, z1 - r,
                tile, -1, 0, 0, cr, cg, cb, 0.78f, light, overlay);
        drawSingleQuad(ps, vc, x0 + r, y0, z0 + r, x0 + r, y0, z0 - r, x1 + r, y1, z1 - r, x1 + r, y1, z1 + r,
                tile, 1, 0, 0, cr, cg, cb, 0.82f, light, overlay);
    }

    private static void drawSingleQuad(PoseStack ps, VertexConsumer vc,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float x2, float y2, float z2, float x3, float y3, float z3,
                                       int[] tile, float nx, float ny, float nz,
                                       float cr, float cg, float cb, float shade, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD;
        float u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD;
        float v1 = (tile[1] + 1) * TILE - PAD;

        int r = clamp255(cr * shade);
        int g = clamp255(cg * shade);
        int b = clamp255(cb * shade);

        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private static void drawDoubleQuad(PoseStack ps, VertexConsumer vc,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       float x2, float y2, float z2, float x3, float y3, float z3,
                                       int[] tile, float nx, float ny, float nz,
                                       float cr, float cg, float cb, float shade, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD;
        float u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD;
        float v1 = (tile[1] + 1) * TILE - PAD;

        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float unx = len > 1e-5f ? nx / len : 0f;
        float uny = len > 1e-5f ? ny / len : 1f;
        float unz = len > 1e-5f ? nz / len : 0f;
        final float thick = 0.012f;
        float ox = -unx * thick;
        float oy = -uny * thick;
        float oz = -unz * thick;

        int r = clamp255(cr * shade);
        int g = clamp255(cg * shade);
        int b = clamp255(cb * shade);
        int ri = clamp255(cr * shade * 0.86f);
        int gi = clamp255(cg * shade * 0.86f);
        int bi = clamp255(cb * shade * 0.86f);

        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, unx, uny, unz);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, unx, uny, unz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, unx, uny, unz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, unx, uny, unz);

        vc.addVertex(mat, x3 + ox, y3 + oy, z3 + oz).setColor(ri, gi, bi, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, -unx, -uny, -unz);
        vc.addVertex(mat, x2 + ox, y2 + oy, z2 + oz).setColor(ri, gi, bi, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, -unx, -uny, -unz);
        vc.addVertex(mat, x1 + ox, y1 + oy, z1 + oz).setColor(ri, gi, bi, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, -unx, -uny, -unz);
        vc.addVertex(mat, x0 + ox, y0 + oy, z0 + oz).setColor(ri, gi, bi, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, -unx, -uny, -unz);
    }

    private static void drawSolidBox(PoseStack ps, VertexConsumer vc,
                                     float x0, float y0, float z0, float x1, float y1, float z1,
                                     int[] tile, float cr, float cg, float cb, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD;
        float u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD;
        float v1 = (tile[1] + 1) * TILE - PAD;

        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, cr, cg, cb, 1.00f, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, cr, cg, cb, 0.65f, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, cr, cg, cb, 0.88f, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, cr, cg, cb, 0.92f, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, cr, cg, cb, 0.78f, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, 1, 0, 0, cr, cg, cb, 0.82f, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             float cr, float cg, float cb, float shade, int light, int overlay) {
        int r = clamp255(cr * shade);
        int g = clamp255(cg * shade);
        int b = clamp255(cb * shade);
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private static int clamp255(float f) {
        return Math.max(0, Math.min(255, Math.round(f * 255f)));
    }
}

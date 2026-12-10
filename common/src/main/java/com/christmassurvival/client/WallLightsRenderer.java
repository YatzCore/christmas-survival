package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.WallLightsBlockEntity;
import com.christmassurvival.block.WallStrandBlock;
import com.christmassurvival.block.WallStrandBlock.EdgeConnection;
import net.minecraft.client.renderer.LightTexture;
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
 * Lightweight multiface renderer for auto-connecting glowing Wall Christmas Lights.
 * Renders all active horizontal wall faces inside a block (supporting 90-degree inner corners),
 * wraps cords seamlessly around 90-degree outer corners of pillars, and draws vivid unlit
 * emissive 7-color fairy bulbs with soft additive radial glow halos and wall light pools.
 */
public class WallLightsRenderer implements BlockEntityRenderer<WallLightsBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/entity/christmas_tree_3d.png");
    private static final ResourceLocation BULB_TEX = ChristmasSurvival.id("textures/entity/wall_light_bulb.png");
    private static final ResourceLocation HALO_TEX = ChristmasSurvival.id("textures/entity/wall_light_halo.png");

    private static final float TILE = 1.0f / 8.0f;
    private static final float PAD = 0.015f;

    // Rich festive cord, foliage, berry & brass tiles from the shared atlas
    private static final int[] T_CORD = {7, 5};        // Deep evergreen insulated cord & sockets
    private static final int[] T_PINE = {0, 0};        // Festive evergreen pine sprig
    private static final int[] T_PINE_LIGHT = {2, 0};  // Bright festive pine tip
    private static final int[] T_BERRY = {1, 6};       // Bright crimson holly berry
    private static final int[] T_GOLD = {6, 4};        // Warm brass wall mounting pin

    // 7 vivid, jewel-bright festive Christmas light colors (pure unlit emissive RGB)
    private static final float[][] BULB_COLORS = {
            {1.00f, 0.14f, 0.18f}, // Ruby Red
            {1.00f, 0.84f, 0.12f}, // Warm Sun Gold
            {0.14f, 1.00f, 0.34f}, // Emerald Green
            {0.18f, 0.68f, 1.00f}, // Electric Sapphire Blue
            {1.00f, 0.24f, 0.80f}, // Festive Berry Magenta
            {1.00f, 0.48f, 0.08f}, // Warm Tangerine Orange
            {1.00f, 0.94f, 0.62f}  // Warm Candlelight Cream-Gold
    };

    private static final float Z_WIRE_16 = 15.15f;
    private static final float Z_WIRE = Z_WIRE_16 / 16.0f;
    private static final float CORNER_INSET = (16.0f - Z_WIRE_16) / 16.0f; // 0.85/16: exact intersection of perpendicular cord planes!

    public WallLightsRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WallLightsBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof WallStrandBlock strand)) return;

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        long time = level != null ? level.getGameTime() : 0L;
        float anim = time + partialTick;
        // linked to a Garland Controller: bulbs follow its show; otherwise the classic look below
        com.christmassurvival.lights.LightShowOverride.ActiveShow show =
                com.christmassurvival.lights.LightShowOverride.resolveClient(be.lightGroup(), null, time);
        com.christmassurvival.lights.LightGroup group = LightGroupsClient.get(be.lightGroup());

        for (Direction wallDir : Direction.Plane.HORIZONTAL) {
            if (!WallStrandBlock.hasFace(state, wallDir)) continue;

            EdgeConnection leftConn;
            EdgeConnection rightConn;
            if (level != null) {
                leftConn = strand.getEdgeConnection(state, level, pos, wallDir, WallStrandBlock.leftDir(wallDir));
                rightConn = strand.getEdgeConnection(state, level, pos, wallDir, WallStrandBlock.rightDir(wallDir));
            } else {
                var sf = state.getValue(WallStrandBlock.propertyFor(wallDir));
                leftConn = sf.hasLeft() ? EdgeConnection.STRAIGHT : EdgeConnection.NONE;
                rightConn = sf.hasRight() ? EdgeConnection.STRAIGHT : EdgeConnection.NONE;
            }

            float skyFactor = level != null ? (level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos) / 15.0f) : 0.0f;
            renderFace(ps, bufferSource, pos, wallDir, leftConn, rightConn, anim, skyFactor, packedLight, packedOverlay, group, show, be.chaseIndex());
        }
    }

    private void renderFace(PoseStack ps, MultiBufferSource bufferSource, BlockPos pos,
                            Direction wallDir, EdgeConnection leftConn, EdgeConnection rightConn,
                            float anim, float skyFactor, int packedLight, int packedOverlay,
                            @org.jetbrains.annotations.Nullable com.christmassurvival.lights.LightGroup group,
                            @org.jetbrains.annotations.Nullable com.christmassurvival.lights.LightShowOverride.ActiveShow show,
                            int chaseIndex) {
        boolean left = leftConn != EdgeConnection.NONE;
        boolean right = rightConn != EdgeConnection.NONE;
        int faceSeed = wallDir.get2DDataValue();
        int posHash = pos.getX() * 31 + pos.getY() * 17 + pos.getZ() * 13 + faceSeed * 7;

        ps.pushPose();
        // Rotate around block center so local space is always wallDir=SOUTH (mounted on z=1.0 south wall, facing -Z)
        ps.translate(0.5f, 0.0f, 0.5f);
        float yRot = switch (wallDir) {
            case WEST -> -90.0f;
            case NORTH -> 180.0f;
            case EAST -> 90.0f;
            default -> 0.0f; // SOUTH
        };
        ps.mulPose(Axis.YP.rotationDegrees(yRot));
        ps.translate(-0.5f, 0.0f, -0.5f);

        // Exact endpoints so inner corners meet at (0.85/16, 15.15/16) and outer corners wrap smoothly to (-0.85/16, 15.15/16)!
        float xStart = switch (leftConn) {
            case STRAIGHT -> 0.0f;
            case INNER_CORNER -> CORNER_INSET;
            case OUTER_CORNER -> -CORNER_INSET;
            case NONE -> 1.5f / 16.0f;
        };
        float xEnd = switch (rightConn) {
            case STRAIGHT -> 1.0f;
            case INNER_CORNER -> 1.0f - CORNER_INSET;
            case OUTER_CORNER -> 1.0f + CORNER_INSET;
            case NONE -> 14.5f / 16.0f;
        };

        // Keep bulbs neatly distributed inside the visible wall span [bulbStart..bulbEnd]
        float bulbStart = leftConn == EdgeConnection.INNER_CORNER ? (1.4f / 16.0f) : (left ? 0.0f : 1.5f / 16.0f);
        float bulbEnd = rightConn == EdgeConnection.INNER_CORNER ? (14.6f / 16.0f) : (right ? 1.0f : 14.5f / 16.0f);

        // ---- PASS 1: Lit physical parts (evergreen cord, pine sprigs, holly berries, brass pins, sockets) ----
        VertexConsumer solidVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS));

        if (!left) {
            drawSwatchBox(ps, solidVc, 0.85f / 16f, 12.55f / 16f, 14.8f / 16f, 1.65f / 16f, 13.45f / 16f, 1.0f, T_GOLD, packedLight, packedOverlay, 1.0f);
        }
        if (!right) {
            drawSwatchBox(ps, solidVc, 14.35f / 16f, 12.55f / 16f, 14.8f / 16f, 15.15f / 16f, 13.45f / 16f, 1.0f, T_GOLD, packedLight, packedOverlay, 1.0f);
        }

        // Smooth continuous dark-evergreen festive cord (12 segments)
        int segs = 12;
        float wireHalf = 0.28f / 16.0f;
        for (int i = 0; i < segs; i++) {
            float x0 = xStart + (xEnd - xStart) * (i / (float) segs);
            float x1 = xStart + (xEnd - xStart) * ((i + 1) / (float) segs);
            float y0 = strandY(x0, xStart, xEnd, left, right) / 16.0f;
            float y1 = strandY(x1, xStart, xEnd, left, right) / 16.0f;

            float dx = x1 - x0;
            float dy = y1 - y0;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float slopeDeg = (float) Math.toDegrees(Math.atan2(dy, dx));

            ps.pushPose();
            ps.translate(x0, y0, Z_WIRE);
            ps.mulPose(Axis.ZP.rotationDegrees(slopeDeg));
            float hw = wireHalf + ((i & 1) == 0 ? 0.0004f : 0.0f);
            drawSwatchBox(ps, solidVc, -0.002f, -hw, -hw, len + 0.002f, hw, hw, T_CORD, packedLight, packedOverlay, 1.0f);
            ps.popPose();
        }

        // Festive mini pine sprigs & bright crimson berries tucked neatly along the cord
        int sprigCount = 5;
        for (int s = 0; s < sprigCount; s++) {
            float frac = (s + 0.5f) / sprigCount;
            float sx = bulbStart + (bulbEnd - bulbStart) * frac;
            float sy = strandY(sx, xStart, xEnd, left, right) / 16.0f;
            float tilt = ((s & 1) == 0 ? 18.0f : -18.0f);

            ps.pushPose();
            ps.translate(sx, sy + 0.12f / 16.0f, Z_WIRE - 0.12f / 16.0f);
            ps.mulPose(Axis.ZP.rotationDegrees(tilt));
            int[] leafTile = (s & 1) == 0 ? T_PINE : T_PINE_LIGHT;
            drawSwatchBox(ps, solidVc, -0.70f / 16f, -0.26f / 16f, -0.22f / 16f, 0.70f / 16f, 0.34f / 16f, 0.22f / 16f, leafTile, packedLight, packedOverlay, 1.0f);
            ps.popPose();

            if ((s & 1) == 1) {
                float br = 0.26f / 16.0f;
                drawSwatchBox(ps, solidVc, sx - br, sy + 0.20f / 16f, Z_WIRE - 0.58f / 16f, sx + br, sy + 0.72f / 16f, Z_WIRE - 0.08f / 16f, T_BERRY, packedLight, packedOverlay, 1.0f);
            }
        }

        // Precompute 6 festive bulbs along the swag (gently swaying in outdoor wind)
        float windAmp = (0.15f + com.christmassurvival.season.ChristmasSeason.getClientWindIntensity() * 0.85f) * skyFactor;
        float windOsc = (float) Math.sin(anim * 0.14f + posHash * 0.7f) * windAmp;

        int bulbCount = 6;
        float[] bX = new float[bulbCount];
        float[] bY = new float[bulbCount];
        float[] bTilt = new float[bulbCount];
        float[] bPulse = new float[bulbCount];
        int[] bColorIdx = new int[bulbCount];
        float[][] bRgb = new float[bulbCount][];
        float[] bLevel = new float[bulbCount];
        int[] palette = group != null ? group.palette() : null;

        float sw = 0.34f / 16.0f;
        float sh = 0.48f / 16.0f;
        for (int b = 0; b < bulbCount; b++) {
            float frac = (b + 0.5f) / bulbCount;
            bX[b] = bulbStart + (bulbEnd - bulbStart) * frac;
            bY[b] = strandY(bX[b], xStart, xEnd, left, right) / 16.0f;
            float swayDeg = windOsc * 11.0f * (float) Math.sin(frac * Math.PI);
            bTilt[b] = ((b & 1) == 0 ? 7.5f : -7.5f) + swayDeg;
            int globalBulbIdx = (pos.getX() + pos.getZ() + pos.getY() * 2 + faceSeed * 3) * bulbCount + b;
            bColorIdx[b] = Math.floorMod(globalBulbIdx, BULB_COLORS.length);

            float wave = (float) Math.sin(anim * 0.11f + (posHash + b) * 1.85f);
            bPulse[b] = 0.5f + 0.5f * wave;
            if (show != null) {
                com.christmassurvival.lights.LightShow.BulbState st = com.christmassurvival.lights.YolkaShowSequence.bulb(
                        show.kind(), anim - show.startGameTime(), chaseIndex * bulbCount + b);
                int c = st.rgb();
                bRgb[b] = new float[]{((c >> 16) & 255) / 255.0f, ((c >> 8) & 255) / 255.0f, (c & 255) / 255.0f};
                bLevel[b] = st.brightness();
            } else if (group != null) {
                com.christmassurvival.lights.LightShow.BulbState st = com.christmassurvival.lights.LightShow.bulb(group.mode, palette,
                        group.speed, group.brightness / 100.0f, group.power, anim, chaseIndex * bulbCount + b);
                int c = st.rgb();
                bRgb[b] = new float[]{((c >> 16) & 255) / 255.0f, ((c >> 8) & 255) / 255.0f, (c & 255) / 255.0f};
                bLevel[b] = st.brightness();
            } else {
                bRgb[b] = BULB_COLORS[bColorIdx[b]];
            }

            ps.pushPose();
            ps.translate(bX[b], bY[b], Z_WIRE);
            ps.mulPose(Axis.ZP.rotationDegrees(bTilt[b]));
            drawSwatchBox(ps, solidVc, -sw, -sh, -sw, sw, 0.0f, sw, T_CORD, packedLight, packedOverlay, 1.0f);
            ps.popPose();
        }

        // ---- PASS 2: 100% Unlit Emissive Vibrant Bulbs ----
        VertexConsumer bulbVc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(BULB_TEX, false));
        float bw = 0.58f / 16.0f;
        float bh = 1.12f / 16.0f;
        float tipW = 0.36f / 16.0f;
        float tipH = 0.44f / 16.0f;

        for (int b = 0; b < bulbCount; b++) {
            float[] rgb = bRgb[b];
            float pulse = bPulse[b];
            float bright = 0.86f + 0.14f * pulse;
            float hot = 0.14f + 0.22f * pulse;
            float tipHot = 0.28f + 0.24f * pulse;
            if (show != null || group != null) { // an unlit bulb keeps a dim glass tint
                bright = 0.22f + 0.78f * bLevel[b];
                hot = 0.30f * bLevel[b];
                tipHot = 0.45f * bLevel[b];
            }
            float r = Math.min(1.0f, (rgb[0] * (1.0f - hot) + hot) * bright);
            float g = Math.min(1.0f, (rgb[1] * (1.0f - hot) + hot) * bright);
            float bl = Math.min(1.0f, (rgb[2] * (1.0f - hot) + hot) * bright);

            float tr = Math.min(1.0f, (rgb[0] * (1.0f - tipHot) + tipHot) * bright);
            float tg = Math.min(1.0f, (rgb[1] * (1.0f - tipHot) + tipHot) * bright);
            float tb = Math.min(1.0f, (rgb[2] * (1.0f - tipHot) + tipHot) * bright);

            ps.pushPose();
            ps.translate(bX[b], bY[b], Z_WIRE);
            ps.mulPose(Axis.ZP.rotationDegrees(bTilt[b]));
            drawEmissiveBox(ps, bulbVc, -bw, -sh - bh, -bw, bw, -sh, bw, r, g, bl, packedOverlay);
            drawEmissiveBox(ps, bulbVc, -tipW, -sh - bh - tipH, -tipW, tipW, -sh - bh, tipW, tr, tg, tb, packedOverlay);
            ps.popPose();
        }

        // ---- PASS 3: Soft Additive Radial Glow Halos & Warm Wall Light Pools ----
        VertexConsumer haloVc = bufferSource.getBuffer(RenderType.eyes(HALO_TEX));
        float haloR = 2.15f / 16.0f;
        float wallGlowR = 3.10f / 16.0f;
        float zWallGlow = 15.80f / 16.0f;

        for (int b = 0; b < bulbCount; b++) {
            float[] rgb = bRgb[b];
            float pulse = bPulse[b];
            float haloStrength = 0.28f + 0.20f * pulse;
            float wallStrength = 0.20f + 0.14f * pulse;
            if (show != null || group != null) {
                if (bLevel[b] < 0.02f) continue; // off: no glow at all
                haloStrength = 0.48f * bLevel[b];
                wallStrength = 0.34f * bLevel[b];
            }

            float cy = bY[b] - sh - bh * 0.62f;
            float cx = bX[b];

            drawAdditiveQuadFront(ps, haloVc, cx - haloR, cy - haloR, cx + haloR, cy + haloR, Z_WIRE - bw - 0.22f / 16.0f,
                    rgb[0] * haloStrength, rgb[1] * haloStrength, rgb[2] * haloStrength, packedOverlay);

            drawAdditiveQuadSide(ps, haloVc, cx, cy - haloR * 0.85f, Z_WIRE - haloR * 0.85f, cy + haloR * 0.85f, Math.min(15.78f / 16.0f, Z_WIRE + haloR * 0.45f),
                    rgb[0] * haloStrength * 0.72f, rgb[1] * haloStrength * 0.72f, rgb[2] * haloStrength * 0.72f, packedOverlay);

            drawAdditiveQuadFront(ps, haloVc, cx - wallGlowR, cy - wallGlowR, cx + wallGlowR, cy + wallGlowR, zWallGlow,
                    rgb[0] * wallStrength, rgb[1] * wallStrength, rgb[2] * wallStrength, packedOverlay);
        }

        ps.popPose();
    }

    /**
     * Smooth catenary sag curve guaranteed to land at y=12.6 on every connected endpoint
     * (straight, inner corner, or outer corner) and y=13.0 on every pinned free endpoint.
     */
    private static float strandY(float x, float xStart, float xEnd, boolean left, boolean right) {
        float span = Math.max(0.001f, xEnd - xStart);
        float t = Math.max(0.0f, Math.min(1.0f, (x - xStart) / span));
        float yStart = left ? 12.6f : 13.0f;
        float yEnd = right ? 12.6f : 13.0f;
        float baseline = yStart + (yEnd - yStart) * t;
        float sag = (left && right) ? 3.8f : ((left || right) ? 3.5f : 3.8f);
        return baseline - (float) Math.sin(t * Math.PI) * sag;
    }

    private static void drawEmissiveBox(PoseStack ps, VertexConsumer vc,
                                        float x0, float y0, float z0, float x1, float y1, float z1,
                                        float r, float g, float b, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        int light = LightTexture.FULL_BRIGHT;

        quadRgb(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 0, 1, 1, 0, 1, 0, r, g, b, 1.0f, light, overlay);
        quadRgb(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, 0, 1, 1, 0, -1, 0, r * 0.90f, g * 0.90f, b * 0.90f, 1.0f, light, overlay);
        quadRgb(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, 1, 1, 0, 0, -1, r, g, b, 1.0f, light, overlay);
        quadRgb(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, 1, 0, 0, 1, r * 0.94f, g * 0.94f, b * 0.94f, 1.0f, light, overlay);
        quadRgb(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, 0, 0, 1, 1, -1, 0, 0, r * 0.95f, g * 0.95f, b * 0.95f, 1.0f, light, overlay);
        quadRgb(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 0, 0, 1, 1, 1, 0, 0, r * 0.95f, g * 0.95f, b * 0.95f, 1.0f, light, overlay);
    }

    private static void drawAdditiveQuadFront(PoseStack ps, VertexConsumer vc,
                                              float x0, float y0, float x1, float y1, float z,
                                              float r, float g, float b, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        quadRgb(vc, mat, pose, x1, y1, z, x1, y0, z, x0, y0, z, x0, y1, z, 0, 0, 1, 1, 0, 0, -1, r, g, b, 1.0f, LightTexture.FULL_BRIGHT, overlay);
    }

    private static void drawAdditiveQuadSide(PoseStack ps, VertexConsumer vc,
                                             float x, float y0, float z0, float y1, float z1,
                                             float r, float g, float b, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        quadRgb(vc, mat, pose, x, y1, z0, x, y0, z0, x, y0, z1, x, y1, z1, 0, 0, 1, 1, -1, 0, 0, r, g, b, 1.0f, LightTexture.FULL_BRIGHT, overlay);
        quadRgb(vc, mat, pose, x, y1, z1, x, y0, z1, x, y0, z0, x, y1, z0, 0, 0, 1, 1, 1, 0, 0, r, g, b, 1.0f, LightTexture.FULL_BRIGHT, overlay);
    }

    private static void drawSwatchBox(PoseStack ps, VertexConsumer vc,
                                      float x0, float y0, float z0, float x1, float y1, float z1,
                                      int[] tile, int light, int overlay, float bright) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD;
        float u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD;
        float v1 = (tile[1] + 1) * TILE - PAD;

        float sTop = bright;
        float sSide = bright * 0.86f;
        float sSide2 = bright * 0.78f;
        float sBot = bright * 0.64f;

        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, sTop, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, sBot, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, sSide, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, sSide, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, sSide2, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, 1, 0, 0, sSide2, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             float shade, int light, int overlay) {
        quadRgb(vc, mat, pose, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, u0, v0, u1, v1, nx, ny, nz, shade, shade, shade, 1.0f, light, overlay);
    }

    private static void quadRgb(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                float x2, float y2, float z2, float x3, float y3, float z3,
                                float u0, float v0, float u1, float v1,
                                float nx, float ny, float nz,
                                float rf, float gf, float bf, float af, int light, int overlay) {
        int r = Math.max(0, Math.min(255, (int) (255 * rf)));
        int g = Math.max(0, Math.min(255, (int) (255 * gf)));
        int b = Math.max(0, Math.min(255, (int) (255 * bf)));
        int a = Math.max(0, Math.min(255, (int) (255 * af)));
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

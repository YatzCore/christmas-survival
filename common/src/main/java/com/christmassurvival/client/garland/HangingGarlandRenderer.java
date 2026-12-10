package com.christmassurvival.client.garland;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.client.LightGroupsClient;
import com.christmassurvival.garland.GarlandRopeSim;
import com.christmassurvival.garland.GarlandRules;
import com.christmassurvival.garland.GarlandSpan;
import com.christmassurvival.garland.HangingPendulum;
import com.christmassurvival.garland.StrandKind;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightShow;
import com.christmassurvival.lights.LightShowOverride;
import com.christmassurvival.lights.YolkaShowSequence;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * World-space renderer for draped Christmas Lights, Pine Garlands, Tinsel, clipped ornaments,
 * crosshair target highlights, and live sagging placement previews using Minecraft-native
 * crossed pixel-art cutout ribbons and flush face-oriented anchor hooks.
 */
public final class HangingGarlandRenderer {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/entity/christmas_tree_3d.png");
    private static final ResourceLocation GARLAND_TEX = ChristmasSurvival.id("textures/entity/garland/garland_strand.png");
    private static final ResourceLocation TINSEL_TEX = ChristmasSurvival.id("textures/entity/garland/tinsel_strand.png");
    private static final ResourceLocation LIGHTS_CORD_TEX = ChristmasSurvival.id("textures/entity/garland/lights_cord.png");
    private static final ResourceLocation BULB_TEX = ChristmasSurvival.id("textures/entity/wall_light_bulb.png");
    private static final ResourceLocation HALO_TEX = ChristmasSurvival.id("textures/entity/wall_light_halo.png");

    private static final float TILE = 1.0f / 8.0f;
    private static final float PAD = 0.015f;

    private static final int[] T_CORD = {7, 5};
    private static final int[] T_GOLD = {6, 4};

    private static final float[][] BULB_COLORS = {
            {1.00f, 0.14f, 0.18f},
            {1.00f, 0.84f, 0.12f},
            {0.14f, 1.00f, 0.34f},
            {0.18f, 0.68f, 1.00f},
            {1.00f, 0.24f, 0.80f},
            {1.00f, 0.48f, 0.08f},
            {1.00f, 0.94f, 0.62f}
    };

    private HangingGarlandRenderer() {}

    /** Renders solid/cutout strands, anchor hooks, bulb sockets/bodies, and clipped ornaments before translucent blocks. */
    public static void renderOpaque(PoseStack ps, Camera camera, MultiBufferSource buffers, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        Player player = mc.player;
        if (level == null || player == null) return;

        Vec3 cam = camera.getPosition();
        float anim = level.getGameTime() + partialTick;
        ClientGarlandState.PickHit target = ClientGarlandState.pickTarget(player, partialTick, 5.5);

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        for (GarlandSpan span : ClientGarlandState.spans()) {
            Vec3 mid = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, 0.5f);
            if (mid.distanceToSqr(cam) > 96.0 * 96.0) continue;
            boolean targetedSpan = target != null && target.span().id.equals(span.id) && target.ornament() == null;
            GarlandSpan.ClippedDecor targetedOrnament =
                    target != null && target.span().id.equals(span.id) ? target.ornament() : null;
            renderSpanOpaque(ps, buffers, level, span, anim, partialTick, targetedSpan, targetedOrnament);
        }

        ps.popPose();
    }

    /** Renders additive bulb halos and translucent placement previews after translucent blocks. */
    public static void renderTranslucent(PoseStack ps, Camera camera, MultiBufferSource buffers, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        Player player = mc.player;
        if (level == null || player == null) return;

        Vec3 cam = camera.getPosition();
        float anim = level.getGameTime() + partialTick;

        Vector3f leftVec = camera.getLeftVector();
        Vec3 camRight = new Vec3(-leftVec.x(), -leftVec.y(), -leftVec.z()).normalize();
        Vector3f upVec = camera.getUpVector();
        Vec3 camUp = new Vec3(upVec.x(), upVec.y(), upVec.z()).normalize();
        Vector3f lookVec = camera.getLookVector();
        Vec3 camBack = new Vec3(-lookVec.x(), -lookVec.y(), -lookVec.z()).normalize();

        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);

        for (GarlandSpan span : ClientGarlandState.spans()) {
            if (span.kind != StrandKind.LIGHTS) continue;
            Vec3 mid = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, 0.5f);
            if (mid.distanceToSqr(cam) > 96.0 * 96.0) continue;
            Vec3[] pts = buildPoints(span, partialTick);
            renderBulbHalos(ps, buffers, span, pts, anim, camRight, camUp, camBack);
        }

        ClientGarlandState.Pending pending = ClientGarlandState.getPending();
        if (pending != null) {
            renderPreview(ps, buffers, level, player, pending, mc.hitResult);
        }

        ps.popPose();
    }

    private static Vec3[] buildPoints(GarlandSpan span, float partialTick) {
        GarlandRopeSim sim = ClientGarlandState.simFor(span);
        int segs = sim != null ? sim.segments() : 14;
        Vec3[] pts = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) {
            pts[i] = sim != null
                    ? new Vec3(sim.x(i, partialTick), sim.y(i, partialTick), sim.z(i, partialTick))
                    : GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, i / (float) segs);
        }
        return pts;
    }

    private static void renderSpanOpaque(PoseStack ps, MultiBufferSource buffers, Level level, GarlandSpan span,
                                         float anim, float partialTick, boolean highlightSpan,
                                         @Nullable GarlandSpan.ClippedDecor highlightOrnament) {
        Vec3[] pts = buildPoints(span, partialTick);
        int segs = pts.length - 1;
        float bright = highlightSpan ? 1.30f : 1.0f;

        VertexConsumer solidVc = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        Direction faceA = span.faceA != null ? span.faceA : GarlandRules.inferAnchorFace(span.posA, span.anchorA);
        Direction faceB = span.faceB != null ? span.faceB : GarlandRules.inferAnchorFace(span.posB, span.anchorB);
        renderAnchorFastener(ps, solidVc, level, span.posA, faceA, pts[0], pts[1], bright);
        renderAnchorFastener(ps, solidVc, level, span.posB, faceB, pts[segs], pts[segs - 1], bright);

        renderCrossedRibbon(ps, buffers, level, span, pts, faceA, faceB, highlightSpan);

        if (span.kind == StrandKind.LIGHTS) {
            renderBulbsOpaque(ps, buffers, level, span, pts, anim, bright);
        }

        // Clipped ornaments hanging from the live rope curve
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        for (GarlandSpan.ClippedDecor d : span.ornaments) {
            Vec3 attach = samplePts(pts, d.t);
            BlockPos bp = BlockPos.containing(attach);
            int light = LevelRenderer.getLightColor(level, bp);
            HangingPendulum pend = ClientGarlandState.pendulumForOrnament(d);
            float ax = pend.angleX(partialTick);
            float az = pend.angleZ(partialTick);

            Vec3 dir = span.anchorB.subtract(span.anchorA);
            float spanYaw = (float) Math.atan2(dir.z, dir.x);
            boolean ornHighlighted = highlightOrnament != null && highlightOrnament.id.equals(d.id);

            ps.pushPose();
            ps.translate(attach.x, attach.y, attach.z);

            // 2x2 px gold clasp hugging the strand
            float claspR = 1.0f / 16.0f;
            drawCordBox(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS)),
                    -claspR, -claspR, -claspR, claspR, claspR, claspR,
                    T_GOLD, light, ornHighlighted ? 1.4f : 1.0f);

            ps.mulPose(Axis.XP.rotation(ax));
            ps.mulPose(Axis.ZP.rotation(az));

            // 1x1 px gold hanging cord down to ornament hook
            float cordLen = d.kind.cordLength();
            float cordHalf = 0.5f / 16.0f;
            drawCordBox(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS)),
                    -cordHalf, -cordLen, -cordHalf, cordHalf, 0.0f, cordHalf,
                    T_GOLD, light, ornHighlighted ? 1.4f : 1.0f);

            ps.mulPose(Axis.YP.rotation(-spanYaw));
            float scale = 0.85f;
            ps.scale(scale, scale, scale);
            ps.translate(-0.5f, -cordLen / scale - d.kind.topHookY(), -d.kind.zCenter());

            BlockState modelState = d.kind.renderState(d.filled, d.naughty);
            BakedModel model = dispatcher.getBlockModel(modelState);
            VertexConsumer modelVc = buffers.getBuffer(RenderType.cutout());
            dispatcher.getModelRenderer().renderModel(ps.last(), modelVc, modelState, model, 1f, 1f, 1f,
                    light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
    }

    private static void renderCrossedRibbon(PoseStack ps, MultiBufferSource buffers, Level level,
                                            GarlandSpan span, Vec3[] pts,
                                            @Nullable Direction faceA, @Nullable Direction faceB,
                                            boolean highlightSpan) {
        int n = pts.length;
        ResourceLocation tex = switch (span.kind) {
            case LIGHTS -> LIGHTS_CORD_TEX;
            case GARLAND -> GARLAND_TEX;
            case TINSEL -> TINSEL_TEX;
        };
        float halfW = span.kind == StrandKind.LIGHTS ? (2.0f / 16.0f) : (3.0f / 16.0f);

        Vec3[] tangents = new Vec3[n];
        for (int i = 0; i < n; i++) {
            Vec3 t = (i == 0)
                    ? pts[1].subtract(pts[0])
                    : (i == n - 1 ? pts[n - 1].subtract(pts[n - 2]) : pts[i + 1].subtract(pts[i - 1]));
            if (t.lengthSqr() < 1e-8 && i < n - 1) t = pts[i + 1].subtract(pts[i]);
            tangents[i] = t.lengthSqr() > 1e-8 ? t.normalize() : new Vec3(1, 0, 0);
        }

        Vec3[] d1 = new Vec3[n];
        Vec3[] d2 = new Vec3[n];
        Vec3[] side = new Vec3[n];
        Vec3[] up = new Vec3[n];
        Vec3 refUp = new Vec3(0, 1, 0);

        for (int i = 0; i < n; i++) {
            Vec3 t = tangents[i];
            Vec3 s;
            if (i == 0) {
                s = t.cross(refUp);
                if (s.lengthSqr() < 1e-6) s = t.cross(new Vec3(1, 0, 0));
            } else {
                s = side[i - 1].subtract(t.scale(side[i - 1].dot(t)));
                if (s.lengthSqr() < 1e-6) {
                    s = t.cross(refUp);
                    if (s.lengthSqr() < 1e-6) s = t.cross(new Vec3(1, 0, 0));
                }
            }
            side[i] = s.normalize();
            up[i] = side[i].cross(t).normalize();
            d1[i] = side[i].add(up[i]).normalize().scale(halfW);
            d2[i] = side[i].subtract(up[i]).normalize().scale(halfW);
        }

        int[] lights = new int[n];
        lights[0] = sampleAirLight(level, span.posA, faceA, pts[0], pts[1]);
        lights[n - 1] = sampleAirLight(level, span.posB, faceB, pts[n - 1], pts[n - 2]);
        for (int i = 1; i < n - 1; i++) {
            BlockPos bp = BlockPos.containing(pts[i]);
            lights[i] = LevelRenderer.getLightColor(level, bp);
        }

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        int cr = highlightSpan ? 255 : 238;
        int cg = highlightSpan ? 255 : 238;
        int cb = highlightSpan ? 210 : 238;
        float arcU = 0.0f;

        for (int i = 0; i < n - 1; i++) {
            double segLen = pts[i].distanceTo(pts[i + 1]);
            if (segLen < 1e-5) continue;
            float u0 = arcU;
            float u1 = arcU + (float) segLen;
            arcU = u1 % 1.0f;

            Vec3 n1 = d2[i].add(d2[i + 1]);
            n1 = n1.lengthSqr() > 1e-8 ? n1.normalize() : new Vec3(0, 1, 0);
            Vec3 n2 = d1[i].add(d1[i + 1]);
            n2 = n2.lengthSqr() > 1e-8 ? n2.normalize() : new Vec3(1, 0, 0);

            emitRibbonQuad(vc, mat, pose, pts[i], pts[i + 1], d1[i], d1[i + 1], u0, u1,
                    (float) n1.x, (float) n1.y, (float) n1.z, cr, cg, cb, 255, lights[i], lights[i + 1]);
            emitRibbonQuad(vc, mat, pose, pts[i], pts[i + 1], d2[i], d2[i + 1], u0, u1,
                    (float) n2.x, (float) n2.y, (float) n2.z, cr, cg, cb, 255, lights[i], lights[i + 1]);
        }
    }

    private static void emitRibbonQuad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                                       Vec3 p0, Vec3 p1, Vec3 w0, Vec3 w1, float u0, float u1,
                                       float nx, float ny, float nz, int r, int g, int b, int a, int l0, int l1) {
        int ov = OverlayTexture.NO_OVERLAY;
        vc.addVertex(mat, (float) (p0.x - w0.x), (float) (p0.y - w0.y), (float) (p0.z - w0.z))
                .setColor(r, g, b, a).setUv(u0, 0.0f).setOverlay(ov).setLight(l0).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, (float) (p0.x + w0.x), (float) (p0.y + w0.y), (float) (p0.z + w0.z))
                .setColor(r, g, b, a).setUv(u0, 1.0f).setOverlay(ov).setLight(l0).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, (float) (p1.x + w1.x), (float) (p1.y + w1.y), (float) (p1.z + w1.z))
                .setColor(r, g, b, a).setUv(u1, 1.0f).setOverlay(ov).setLight(l1).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, (float) (p1.x - w1.x), (float) (p1.y - w1.y), (float) (p1.z - w1.z))
                .setColor(r, g, b, a).setUv(u1, 0.0f).setOverlay(ov).setLight(l1).setNormal(pose, nx, ny, nz);
    }

    private static int sampleAirLight(Level level, BlockPos anchorPos, @Nullable Direction face,
                                      Vec3 endPt, Vec3 nextPt) {
        BlockState anchorState = level.getBlockState(anchorPos);
        boolean isPost = face == null || GarlandRules.isPostBlock(anchorState);
        if (!isPost) {
            BlockPos airPos = anchorPos.relative(face);
            if (!level.getBlockState(airPos).isSolidRender(level, airPos)) {
                return LevelRenderer.getLightColor(level, airPos);
            }
        }
        Vec3 stepIn = endPt.lerp(nextPt, 0.35);
        BlockPos stepPos = BlockPos.containing(stepIn);
        if (!level.getBlockState(stepPos).isSolidRender(level, stepPos)) {
            return LevelRenderer.getLightColor(level, stepPos);
        }
        return LevelRenderer.getLightColor(level, BlockPos.containing(endPt));
    }

    private static void renderAnchorFastener(PoseStack ps, VertexConsumer solidVc, Level level,
                                             BlockPos anchorPos, @Nullable Direction face,
                                             Vec3 endPt, Vec3 nextPt, float bright) {
        BlockState state = level.getBlockState(anchorPos);
        boolean isPost = face == null || GarlandRules.isPostBlock(state);
        int light = sampleAirLight(level, anchorPos, face, endPt, nextPt);

        ps.pushPose();
        ps.translate(endPt.x, endPt.y, endPt.z);

        if (isPost) {
            boolean thinPost = state.getBlock() instanceof ChainBlock
                    || state.getBlock() instanceof IronBarsBlock
                    || state.is(Blocks.CHAIN)
                    || state.is(Blocks.IRON_BARS);
            float r = thinPost ? (1.5f / 16.0f) : (2.4f / 16.0f);
            float h = 0.75f / 16.0f;
            drawCordBox(ps, solidVc, -r, -h, -r, r, h, r, T_GOLD, light, bright);
        } else {
            float plateHalf = 1.0f / 16.0f;
            float plateDepth = 0.6f / 16.0f;
            float nubHalf = 0.5f / 16.0f;
            float nubDepth = 1.2f / 16.0f;
            float sx = face.getStepX();
            float sy = face.getStepY();
            float sz = face.getStepZ();

            switch (face.getAxis()) {
                case X -> {
                    drawSortedBox(ps, solidVc, 0f, -plateHalf, -plateHalf, sx * plateDepth, plateHalf, plateHalf, T_GOLD, light, bright);
                    drawSortedBox(ps, solidVc, 0f, -nubHalf, -nubHalf, sx * nubDepth, nubHalf, nubHalf, T_GOLD, light, bright);
                }
                case Y -> {
                    drawSortedBox(ps, solidVc, -plateHalf, 0f, -plateHalf, plateHalf, sy * plateDepth, plateHalf, T_GOLD, light, bright);
                    drawSortedBox(ps, solidVc, -nubHalf, 0f, -nubHalf, nubHalf, sy * nubDepth, nubHalf, T_GOLD, light, bright);
                }
                case Z -> {
                    drawSortedBox(ps, solidVc, -plateHalf, -plateHalf, 0f, plateHalf, plateHalf, sz * plateDepth, T_GOLD, light, bright);
                    drawSortedBox(ps, solidVc, -nubHalf, -nubHalf, 0f, nubHalf, nubHalf, sz * nubDepth, T_GOLD, light, bright);
                }
            }
        }

        ps.popPose();
    }

    private static void drawSortedBox(PoseStack ps, VertexConsumer vc, float ax, float ay, float az,
                                      float bx, float by, float bz, int[] tile, int light, float bright) {
        drawCordBox(ps, vc, Math.min(ax, bx), Math.min(ay, by), Math.min(az, bz),
                Math.max(ax, bx), Math.max(ay, by), Math.max(az, bz), tile, light, bright);
    }

    private static void renderBulbsOpaque(PoseStack ps, MultiBufferSource buffers, Level level, GarlandSpan span,
                                          Vec3[] pts, float anim, float brightMult) {
        int bulbCount = span.bulbCount();
        LightShowOverride.ActiveShow show = LightShowOverride.resolveClient(span.lightGroup, null, (long) Math.floor(anim));
        LightGroup group = LightGroupsClient.get(span.lightGroup);
        int[] palette = group != null ? group.palette() : null;

        Vec3 dir = span.anchorB.subtract(span.anchorA);
        float spanYaw = (float) Math.atan2(dir.z, dir.x);

        VertexConsumer solidVc = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        Vec3[] bPos = new Vec3[bulbCount];
        float[][] bRgb = new float[bulbCount][];
        float[] bLevel = new float[bulbCount];
        float[] bPulse = new float[bulbCount];

        float sw = 0.5f / 16.0f;
        float sh = 1.0f / 16.0f;
        for (int b = 0; b < bulbCount; b++) {
            float t = (b + 0.5f) / bulbCount;
            bPos[b] = samplePts(pts, t);
            BlockPos bp = BlockPos.containing(bPos[b]);
            int light = LevelRenderer.getLightColor(level, bp);
            float tilt = (b & 1) == 0 ? 6.0f : -6.0f;

            ps.pushPose();
            ps.translate(bPos[b].x, bPos[b].y, bPos[b].z);
            ps.mulPose(Axis.YP.rotation(-spanYaw));
            ps.mulPose(Axis.ZP.rotationDegrees(tilt));
            drawCordBox(ps, solidVc, -sw, -sh, -sw, sw, 0.0f, sw, T_CORD, light, brightMult);
            ps.popPose();

            float wave = (float) Math.sin(anim * 0.11f + (span.id.hashCode() + b) * 1.85f);
            bPulse[b] = 0.5f + 0.5f * wave;
            if (show != null) {
                LightShow.BulbState st = YolkaShowSequence.bulb(show.kind(), anim - show.startGameTime(), span.chaseStartIndex + b);
                int c = st.rgb();
                bRgb[b] = new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f};
                bLevel[b] = st.brightness();
            } else if (group != null) {
                LightShow.BulbState st = LightShow.bulb(group.mode, palette, group.speed,
                        group.brightness / 100.0f, group.power, anim, span.chaseStartIndex + b);
                int c = st.rgb();
                bRgb[b] = new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f};
                bLevel[b] = st.brightness();
            } else {
                bRgb[b] = BULB_COLORS[Math.floorMod(span.id.hashCode() + b, BULB_COLORS.length)];
                bLevel[b] = 1.0f;
            }
        }

        // Write full depth (depthtex0) via entityCutoutNoCull so Iris/shader fog & sky never bleed through bulbs
        VertexConsumer bulbVc = buffers.getBuffer(RenderType.entityCutoutNoCull(BULB_TEX));
        float bw = 0.6f / 16.0f;
        float bh = 2.0f / 16.0f;
        float tipW = 0.4f / 16.0f;
        float tipH = 0.8f / 16.0f;

        boolean driven = show != null || group != null;
        for (int b = 0; b < bulbCount; b++) {
            float[] rgb = bRgb[b];
            float pulse = bPulse[b];
            float bright = driven ? (0.22f + 0.78f * bLevel[b]) : (0.86f + 0.14f * pulse);
            float hot = driven ? (0.30f * bLevel[b]) : (0.14f + 0.22f * pulse);
            float tipHot = driven ? (0.45f * bLevel[b]) : (0.28f + 0.24f * pulse);

            float r = Math.min(1f, (rgb[0] * (1f - hot) + hot) * bright);
            float g = Math.min(1f, (rgb[1] * (1f - hot) + hot) * bright);
            float bl = Math.min(1f, (rgb[2] * (1f - hot) + hot) * bright);

            float tr = Math.min(1f, (rgb[0] * (1f - tipHot) + tipHot) * bright);
            float tg = Math.min(1f, (rgb[1] * (1f - tipHot) + tipHot) * bright);
            float tb = Math.min(1f, (rgb[2] * (1f - tipHot) + tipHot) * bright);

            float tilt = (b & 1) == 0 ? 6.0f : -6.0f;
            ps.pushPose();
            ps.translate(bPos[b].x, bPos[b].y, bPos[b].z);
            ps.mulPose(Axis.YP.rotation(-spanYaw));
            ps.mulPose(Axis.ZP.rotationDegrees(tilt));
            drawEmissiveBox(ps, bulbVc, -bw, -sh - bh, -bw, bw, -sh, bw, r, g, bl);
            drawEmissiveBox(ps, bulbVc, -tipW, -sh - bh - tipH, -tipW, tipW, -sh - bh, tipW, tr, tg, tb);
            ps.popPose();
        }
    }

    private static void renderBulbHalos(PoseStack ps, MultiBufferSource buffers, GarlandSpan span, Vec3[] pts,
                                        float anim, Vec3 camRight, Vec3 camUp, Vec3 camBack) {
        int bulbCount = span.bulbCount();
        LightShowOverride.ActiveShow show = LightShowOverride.resolveClient(span.lightGroup, null, (long) Math.floor(anim));
        LightGroup group = LightGroupsClient.get(span.lightGroup);
        int[] palette = group != null ? group.palette() : null;

        Vec3 dir = span.anchorB.subtract(span.anchorA);
        float spanYaw = (float) Math.atan2(dir.z, dir.x);
        float sh = 1.0f / 16.0f;
        float bw = 0.6f / 16.0f;
        float bh = 2.0f / 16.0f;
        float tipW = 0.4f / 16.0f;
        float tipH = 0.8f / 16.0f;
        float eps = 0.002f;

        Vec3[] bPos = new Vec3[bulbCount];
        float[][] bRgb = new float[bulbCount][];
        float[] bLevel = new float[bulbCount];
        float[] bPulse = new float[bulbCount];

        for (int b = 0; b < bulbCount; b++) {
            float t = (b + 0.5f) / bulbCount;
            bPos[b] = samplePts(pts, t);
            float wave = (float) Math.sin(anim * 0.11f + (span.id.hashCode() + b) * 1.85f);
            bPulse[b] = 0.5f + 0.5f * wave;
            if (show != null) {
                LightShow.BulbState st = YolkaShowSequence.bulb(show.kind(), anim - show.startGameTime(), span.chaseStartIndex + b);
                int c = st.rgb();
                bRgb[b] = new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f};
                bLevel[b] = st.brightness();
            } else if (group != null) {
                LightShow.BulbState st = LightShow.bulb(group.mode, palette, group.speed,
                        group.brightness / 100.0f, group.power, anim, span.chaseStartIndex + b);
                int c = st.rgb();
                bRgb[b] = new float[]{((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f};
                bLevel[b] = st.brightness();
            } else {
                bRgb[b] = BULB_COLORS[Math.floorMod(span.id.hashCode() + b, BULB_COLORS.length)];
                bLevel[b] = 1.0f;
            }
        }

        boolean driven = show != null || group != null;
        // Additive emissive shell over the opaque bulb core (maps to gbuffers_spidereyes in Iris)
        VertexConsumer shellVc = buffers.getBuffer(RenderType.eyes(BULB_TEX));
        for (int b = 0; b < bulbCount; b++) {
            if (driven && bLevel[b] < 0.02f) continue;
            float[] rgb = bRgb[b];
            float glow = driven ? (0.60f * bLevel[b]) : (0.45f + 0.15f * bPulse[b]);
            float tilt = (b & 1) == 0 ? 6.0f : -6.0f;
            ps.pushPose();
            ps.translate(bPos[b].x, bPos[b].y, bPos[b].z);
            ps.mulPose(Axis.YP.rotation(-spanYaw));
            ps.mulPose(Axis.ZP.rotationDegrees(tilt));
            drawEmissiveBox(ps, shellVc,
                    -bw - eps, -sh - bh - eps, -bw - eps, bw + eps, -sh + eps, bw + eps,
                    rgb[0] * glow, rgb[1] * glow, rgb[2] * glow);
            drawEmissiveBox(ps, shellVc,
                    -tipW - eps, -sh - bh - tipH - eps, -tipW - eps, tipW + eps, -sh - bh + eps, tipW + eps,
                    rgb[0] * glow, rgb[1] * glow, rgb[2] * glow);
            ps.popPose();
        }

        VertexConsumer haloVc = buffers.getBuffer(RenderType.eyes(HALO_TEX));
        float hr = 0.12f;
        Vec3 rVec = camRight.scale(hr);
        Vec3 uVec = camUp.scale(hr);
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float nx = (float) camBack.x;
        float ny = (float) camBack.y;
        float nz = (float) camBack.z;

        for (int b = 0; b < bulbCount; b++) {
            float[] rgb = bRgb[b];
            float strength;
            if (driven) {
                if (bLevel[b] < 0.02f) continue;
                strength = 0.42f * bLevel[b];
            } else {
                strength = 0.24f + 0.16f * bPulse[b];
            }
            if (strength <= 0.01f) continue;

            Vec3 c = bPos[b].add(0, -2.0f / 16.0f, 0);
            quad(haloVc, mat, pose,
                    (float) (c.x - rVec.x + uVec.x), (float) (c.y - rVec.y + uVec.y), (float) (c.z - rVec.z + uVec.z),
                    (float) (c.x - rVec.x - uVec.x), (float) (c.y - rVec.y - uVec.y), (float) (c.z - rVec.z - uVec.z),
                    (float) (c.x + rVec.x - uVec.x), (float) (c.y + rVec.y - uVec.y), (float) (c.z + rVec.z - uVec.z),
                    (float) (c.x + rVec.x + uVec.x), (float) (c.y + rVec.y + uVec.y), (float) (c.z + rVec.z + uVec.z),
                    0, 0, 1, 1, nx, ny, nz,
                    rgb[0] * strength, rgb[1] * strength, rgb[2] * strength, 1f,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static void renderPreview(PoseStack ps, MultiBufferSource buffers, Level level, Player player,
                                      ClientGarlandState.Pending pending, @Nullable HitResult hit) {
        Vec3 targetPt;
        boolean canAnchor = false;
        if (hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK) {
            canAnchor = GarlandRules.canAnchorBlock(level, bhr.getBlockPos(), bhr.getDirection());
            targetPt = GarlandRules.computeAnchorPoint(bhr.getBlockPos(), level.getBlockState(bhr.getBlockPos()),
                    bhr.getDirection(), pending.kind().layerYOffset());
        } else {
            targetPt = player.getEyePosition().add(player.getLookAngle().scale(4.0));
        }

        double dist = pending.anchor().distanceTo(targetPt);
        int cost = GarlandRules.itemCostForDistance(dist);
        ItemStack held = StrandKind.fromItem(player.getMainHandItem()) == pending.kind()
                ? player.getMainHandItem() : player.getOffhandItem();
        boolean valid = canAnchor && GarlandRules.isValidSpan(pending.anchor(), targetPt)
                && (player.getAbilities().instabuild || held.getCount() >= cost);

        float sag = GarlandRules.autoSagFor(pending.anchor(), targetPt);
        int r = valid ? 64 : 255;
        int g = valid ? 242 : 64;
        int b = valid ? 115 : 64;
        int a = 184;

        int segs = 14;
        Vec3[] pts = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) {
            pts[i] = GarlandRules.sampleCatenary(pending.anchor(), targetPt, sag, i / (float) segs);
        }

        float halfW = 0.03f;
        Vec3[] d1 = new Vec3[segs + 1];
        Vec3[] d2 = new Vec3[segs + 1];
        Vec3[] side = new Vec3[segs + 1];
        Vec3 refUp = new Vec3(0, 1, 0);
        for (int i = 0; i <= segs; i++) {
            Vec3 t = (i == 0)
                    ? pts[1].subtract(pts[0])
                    : (i == segs ? pts[segs].subtract(pts[segs - 1]) : pts[i + 1].subtract(pts[i - 1]));
            t = t.lengthSqr() > 1e-8 ? t.normalize() : new Vec3(1, 0, 0);
            Vec3 s = i == 0 ? t.cross(refUp) : side[i - 1].subtract(t.scale(side[i - 1].dot(t)));
            if (s.lengthSqr() < 1e-6) s = t.cross(new Vec3(1, 0, 0));
            side[i] = s.normalize();
            Vec3 u = side[i].cross(t).normalize();
            d1[i] = side[i].add(u).normalize().scale(halfW);
            d2[i] = side[i].subtract(u).normalize().scale(halfW);
        }

        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(BULB_TEX, false));
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        for (int i = 0; i < segs; i++) {
            Vec3 n1 = d2[i].add(d2[i + 1]);
            n1 = n1.lengthSqr() > 1e-8 ? n1.normalize() : new Vec3(0, 1, 0);
            Vec3 n2 = d1[i].add(d1[i + 1]);
            n2 = n2.lengthSqr() > 1e-8 ? n2.normalize() : new Vec3(1, 0, 0);
            emitRibbonQuad(vc, mat, pose, pts[i], pts[i + 1], d1[i], d1[i + 1], 0f, 1f,
                    (float) n1.x, (float) n1.y, (float) n1.z, r, g, b, a,
                    LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT);
            emitRibbonQuad(vc, mat, pose, pts[i], pts[i + 1], d2[i], d2[i + 1], 0f, 1f,
                    (float) n2.x, (float) n2.y, (float) n2.z, r, g, b, a,
                    LightTexture.FULL_BRIGHT, LightTexture.FULL_BRIGHT);
        }
    }

    private static Vec3 samplePts(Vec3[] pts, float t) {
        double scaled = Math.max(0.0, Math.min(1.0, t)) * (pts.length - 1);
        int i0 = Math.min(pts.length - 2, (int) Math.floor(scaled));
        double f = scaled - i0;
        return pts[i0].lerp(pts[i0 + 1], f);
    }

    private static void drawCordBox(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0,
                                    float x1, float y1, float z1, int[] tile, int light, float bright) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD, u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD, v1 = (tile[1] + 1) * TILE - PAD;
        int overlay = OverlayTexture.NO_OVERLAY;
        float top = Math.min(1f, bright), side = Math.min(1f, bright * 0.85f), bot = Math.min(1f, bright * 0.65f);
        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, top, top, top, 1f, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, bot, bot, bot, 1f, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, side, side, side, 1f, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, side, side, side, 1f, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, side, side, side, 1f, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, 1, 0, 0, side, side, side, 1f, light, overlay);
    }

    private static void drawEmissiveBox(PoseStack ps, VertexConsumer vc,
                                        float x0, float y0, float z0, float x1, float y1, float z1,
                                        float r, float g, float b) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        int light = LightTexture.FULL_BRIGHT, ov = OverlayTexture.NO_OVERLAY;
        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 0, 1, 1, 0, 1, 0, r, g, b, 1f, light, ov);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, 0, 1, 1, 0, -1, 0, r * .9f, g * .9f, b * .9f, 1f, light, ov);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, 1, 1, 0, 0, -1, r, g, b, 1f, light, ov);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, 1, 0, 0, 1, r, g, b, 1f, light, ov);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, 0, 0, 1, 1, -1, 0, 0, r * .95f, g * .95f, b * .95f, 1f, light, ov);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 0, 0, 1, 1, 1, 0, 0, r * .95f, g * .95f, b * .95f, 1f, light, ov);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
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

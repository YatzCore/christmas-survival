package com.christmassurvival.client.fishing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.fishing.IceFishingRodItem;
import com.christmassurvival.fishing.IceHoleBlock;
import com.christmassurvival.fishing.IceHoleBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Renders the active winter fishing bobber (with tapered teardrop float + animated water ripple)
 * and the passive Tip-Up (Zherlitsa) beveled disk, twin birch brackets, spoked spool, and scarlet-and-cream flag.
 */
public class IceHoleRenderer implements BlockEntityRenderer<IceHoleBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/block/ice_fishing_gear.png");
    private static final float TILE = 1.0f / 4.0f;
    private static final float PAD = 0.008f;
    private static final float PX = 1.0f / 16.0f;

    // 4x4 atlas tiles in ice_fishing_gear.png
    private static final int[] T_DISK      = {0, 0}; // Blue enameled Tip-Up disk
    private static final int[] T_SPOOL     = {1, 0}; // Birch wood bracket & spool flange
    private static final int[] T_METAL     = {2, 0}; // Spring steel strip & wound line
    private static final int[] T_FLAG_RED  = {3, 0}; // Bright scarlet strike flag
    private static final int[] T_BOBBER_O  = {0, 1}; // Glossy orange float bulb
    private static final int[] T_BOBBER_W  = {1, 1}; // Cream/white float belly & flag stripe
    private static final int[] T_LINE      = {2, 1}; // Frosted fishing line & ripple foam
    private static final int[] T_BRASS     = {3, 1}; // Brass reel hub & nut

    public IceHoleRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 64;
    }

    @Override
    public boolean shouldRenderOffScreen(IceHoleBlockEntity be) {
        return be.isBobberActive();
    }

    @Override
    public void render(IceHoleBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof IceHoleBlock)) return;

        boolean hasTipUp = state.getValue(IceHoleBlock.HAS_TIPUP);
        boolean hasBobber = be.isBobberActive();
        if (!hasTipUp && !hasBobber) return;

        Level level = be.getLevel();
        float anim = (level != null ? level.getGameTime() : 0L) + partialTick;
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS));

        if (hasTipUp) {
            renderTipUp(ps, vc, be.isTipUpFlagUp(), anim, packedLight, packedOverlay);
        }
        if (hasBobber) {
            Player angler = !hasTipUp && level != null && be.getActiveAnglerUuid() != null
                    ? level.getPlayerByUUID(be.getActiveAnglerUuid()) : null;
            float pull = be.isBobberBiting() ? .7f : 0;
            if (angler != null) {
                RodAnimations.observe(angler, be.getBlockPos());
                pull = RodAnimations.pose(angler, handSign(angler) < 0, partialTick).pull();
            }
            float pulseAge = level != null && be.getJigPulseTick() != 0
                    ? (level.getGameTime() - be.getJigPulseTick()) + partialTick : 100;
            var eye = renderBobber(ps, vc, be.isBobberBiting(), pull, pulseAge, anim, packedLight, packedOverlay);
            renderFishingLine(ps, bufferSource, be, eye, pull, angler, partialTick);
        }
    }

    private static void renderTipUp(PoseStack ps, VertexConsumer vc, boolean flagUp, float anim, int light, int overlay) {
        ps.pushPose();
        ps.translate(0.5f, 1.0f, 0.5f);

        // Octagonal beveled blue enameled base disk
        drawBox(ps, vc, -4.8f * PX, 0f, -3.4f * PX, 4.8f * PX, 0.55f * PX, 3.4f * PX, T_DISK, light, overlay);
        drawBox(ps, vc, -3.4f * PX, 0f, -4.8f * PX, 3.4f * PX, 0.55f * PX, 4.8f * PX, T_DISK, light, overlay);
        drawBox(ps, vc, -2.2f * PX, 0.55f * PX, -2.2f * PX, 2.2f * PX, 0.90f * PX, 2.2f * PX, T_DISK, light, overlay);

        // Twin birch reel brackets + brass axle + spoked spool with wound line
        drawBox(ps, vc, -1.6f * PX, 0.9f * PX, -2.4f * PX, -0.95f * PX, 4.3f * PX, -1.2f * PX, T_SPOOL, light, overlay);
        drawBox(ps, vc,  0.95f * PX, 0.9f * PX, -2.4f * PX,  1.6f * PX, 4.3f * PX, -1.2f * PX, T_SPOOL, light, overlay);
        // Spool flanges & line core
        drawBox(ps, vc, -0.95f * PX, 2.0f * PX, -2.8f * PX, -0.55f * PX, 4.1f * PX, -0.8f * PX, T_SPOOL, light, overlay);
        drawBox(ps, vc,  0.55f * PX, 2.0f * PX, -2.8f * PX,  0.95f * PX, 4.1f * PX, -0.8f * PX, T_SPOOL, light, overlay);
        drawBox(ps, vc, -0.55f * PX, 2.35f * PX, -2.45f * PX,  0.55f * PX, 3.75f * PX, -1.15f * PX, T_METAL, light, overlay);
        drawBox(ps, vc, -1.75f * PX, 2.85f * PX, -2.0f * PX,  1.75f * PX, 3.25f * PX, -1.6f * PX, T_BRASS, light, overlay);

        // Spring-loaded scarlet flag with cream reflective stripe
        ps.pushPose();
        ps.translate(0f, 0.85f * PX, 2.1f * PX);
        if (flagUp) {
            float flutter = (float) Math.sin(anim * 0.45f) * 7.5f;
            ps.mulPose(Axis.XP.rotationDegrees(flutter));
            drawBox(ps, vc, -0.22f * PX, 0f, -0.22f * PX, 0.22f * PX, 11.2f * PX, 0.22f * PX, T_METAL, light, overlay);
            drawBox(ps, vc, -0.18f * PX, 7.2f * PX, 0.2f * PX, 0.18f * PX, 11.2f * PX, 4.8f * PX, T_FLAG_RED, light, overlay);
            drawBox(ps, vc, -0.22f * PX, 8.7f * PX, 0.4f * PX, 0.22f * PX, 9.7f * PX, 4.6f * PX, T_BOBBER_W, light, overlay);
        } else {
            ps.mulPose(Axis.XP.rotationDegrees(-74f));
            drawBox(ps, vc, -0.22f * PX, 0f, -0.22f * PX, 0.22f * PX, 6.8f * PX, 0.22f * PX, T_METAL, light, overlay);
            drawBox(ps, vc, -0.18f * PX, 4.2f * PX, 0.2f * PX, 0.18f * PX, 6.9f * PX, 3.6f * PX, T_FLAG_RED, light, overlay);
            drawBox(ps, vc, -0.22f * PX, 5.2f * PX, 0.4f * PX, 0.22f * PX, 5.9f * PX, 3.4f * PX, T_BOBBER_W, light, overlay);
        }
        ps.popPose();

        ps.popPose();
    }

    private static int handSign(Player angler) {
        return (angler.getMainHandItem().getItem() instanceof IceFishingRodItem)
                == (angler.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1;
    }

    private static Vec3 renderBobber(PoseStack ps, VertexConsumer vc, boolean biting, float pull, float pulseAge,
                                      float anim, int light, int overlay) {
        // Dips follow rod load. The float rides up on a jig and darts sideways under a fighting fish.
        float jig = !biting && pulseAge >= 0 && pulseAge < 10 ? Mth.sin(pulseAge * Mth.PI / 10) : 0;
        float sway = pull * Mth.sin(anim * .47f);
        float x = .5f + sway * 1.42f * PX;
        float z = .5f + pull * Mth.cos(anim * .33f) * 1.05f * PX;
        float y = (14.42f + Mth.sin(anim * .18f) * .25f + jig * 1.55f - 2.7f * pull
                + pull * .62f * Mth.sin(anim * 1.21f)) * PX;
        float tilt = -.37f * sway;
        if (biting || jig > 0 || pull > .105f) {
            float wave = biting ? (anim % 11)/11 : jig > 0 ? pulseAge/10 : (anim % 14)/14;
            float radius = (1.3f + 2.35f * wave) * PX;
            float width = (.19f - .14f * wave) * PX;
            // Broken octagonal crests, confined to the open water.
            for (int i=0; i<8; i++) {
                ps.pushPose();
                ps.translate(.5,13.86f*PX,.5);
                ps.mulPose(Axis.YP.rotationDegrees(i*45));
                float h = radius * ((i & 1) == 0 ? .39f : .26f);
                drawBox(ps,vc,-h,0,radius-width,h,.055f*PX,radius,T_LINE,light,overlay);
                ps.popPose();
            }
        }

        ps.pushPose();
        ps.translate(x,y,z);
        ps.mulPose(Axis.ZP.rotation(tilt));
        // Tapered teardrop float: lower keel pin, cream belly, wider scarlet-orange bulb, antenna tip
        drawBox(ps, vc, -0.35f * PX, -1.5f * PX, -0.35f * PX, 0.35f * PX, -0.5f * PX, 0.35f * PX, T_BRASS, light, overlay);
        drawBox(ps, vc, -0.75f * PX, -0.5f * PX, -0.75f * PX, 0.75f * PX, 0.55f * PX, 0.75f * PX, T_BOBBER_W, light, overlay);
        drawBox(ps, vc, -0.90f * PX, 0.55f * PX, -0.90f * PX, 0.90f * PX, 1.55f * PX, 0.90f * PX, T_BOBBER_O, light, overlay);
        drawBox(ps, vc, -0.50f * PX, 1.55f * PX, -0.50f * PX, 0.50f * PX, 2.25f * PX, 0.50f * PX, T_BOBBER_O, light, overlay);
        ps.popPose();
        return new Vec3(x - 2.25f * PX * Mth.sin(tilt), y + 2.25f * PX * Mth.cos(tilt), z);
    }

    private static void renderFishingLine(PoseStack ps, MultiBufferSource bufferSource, IceHoleBlockEntity be,
                                          Vec3 eye, float pull, @Nullable Player angler, float partialTick) {
        float sx = (float)eye.x, sy = (float)eye.y, sz = (float)eye.z;
        float ex = .5f, ey = sy + 7.25f * PX, ez = .5f;
        boolean biting = be.isBobberBiting();
        if (angler != null) {
            boolean mainRod = angler.getMainHandItem().getItem() instanceof IceFishingRodItem;
            int handSign = handSign(angler);
            Minecraft mc = Minecraft.getInstance();
            boolean firstPerson = angler == mc.player && mc.options.getCameraType().isFirstPerson();
            var motion = RodAnimations.pose(angler, handSign < 0, partialTick);
            Vec3 tip = RodAnimations.guide(angler);
            if (firstPerson) {
                boolean swingingRod = (angler.swingingArm == net.minecraft.world.InteractionHand.MAIN_HAND) == mainRod;
                tip = IceRodPose.guide(handSign, swingingRod ? angler.getAttackAnim(partialTick) : 0, motion);
            } else if (tip == null) {
                double px = Mth.lerp(partialTick, angler.xo, angler.getX());
                double py = Mth.lerp(partialTick, angler.yo, angler.getY());
                double pz = Mth.lerp(partialTick, angler.zo, angler.getZ());
                float bodyYaw = Mth.lerp(partialTick, angler.yBodyRotO, angler.yBodyRot) * Mth.DEG_TO_RAD;
                double fwdX = -Math.sin(bodyYaw);
                double fwdZ = Math.cos(bodyYaw);
                double rightX = -Math.cos(bodyYaw);
                double rightZ = -Math.sin(bodyYaw);
                double yOff = angler.isPassenger() ? 0.96 : 1.08;
                tip = new Vec3(px + fwdX * 1.55 + rightX * 0.30 * handSign,
                        py + yOff,
                        pz + fwdZ * 1.55 + rightZ * 0.30 * handSign);
            }
            BlockPos pos = be.getBlockPos();
            ex = (float) (tip.x - pos.getX());
            ey = (float) (tip.y - pos.getY());
            ez = (float) (tip.z - pos.getZ());
        }

        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.lines());
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float sag = .008f + .108f * (1-pull) * (1-pull);
        int cr = biting ? 255 : 225;
        int cg = biting ? 238 : 240;
        int cb = biting ? 170 : 255;
        int ca = biting ? 255 : 235;

        final int segs = 10;
        for (int i = 0; i < segs; i++) {
            float t0 = i / (float) segs;
            float t1 = (i + 1) / (float) segs;
            float ax = Mth.lerp(t0, sx, ex);
            float ay = Mth.lerp(t0, sy, ey) - sag * 4.0f * t0 * (1.0f - t0);
            float az = Mth.lerp(t0, sz, ez);
            float bx = Mth.lerp(t1, sx, ex);
            float by = Mth.lerp(t1, sy, ey) - sag * 4.0f * t1 * (1.0f - t1);
            float bz = Mth.lerp(t1, sz, ez);

            float dx = bx - ax;
            float dy = by - ay;
            float dz = bz - az;
            float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            float nx = len > 1e-5f ? dx / len : 0f;
            float ny = len > 1e-5f ? dy / len : 1f;
            float nz = len > 1e-5f ? dz / len : 0f;

            lineVc.addVertex(mat, ax, ay, az).setColor(cr, cg, cb, ca).setNormal(pose, nx, ny, nz);
            lineVc.addVertex(mat, bx, by, bz).setColor(cr, cg, cb, ca).setNormal(pose, nx, ny, nz);
        }
    }

    private static void drawBox(PoseStack ps, VertexConsumer vc,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int[] tile, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD;
        float u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD;
        float v1 = (tile[1] + 1) * TILE - PAD;

        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, 1.0f, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, 0.65f, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, 0.88f, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, 0.88f, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, 0.76f, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, 1, 0, 0, 0.76f, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             float shade, int light, int overlay) {
        int c = Math.max(0, Math.min(255, (int) (255 * shade)));
        vc.addVertex(mat, x0, y0, z0).setColor(c, c, c, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(c, c, c, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(c, c, c, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(c, c, c, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

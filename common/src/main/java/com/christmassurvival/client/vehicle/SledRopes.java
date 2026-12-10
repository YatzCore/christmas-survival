package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.Gangline;
import com.christmassurvival.vehicle.RopeForce;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import java.util.List;

/**
 * The ropes one sled draws instead of vanilla's straight leads (sled feel rework 2026-12-04): the tow lead to
 * whoever pulls it, and for a dog team the gangline (nose -> wheel pair -> lead pair) plus a short tug line to
 * each dog's harness. Simulated per client tick ({@link Rope}), drawn interpolated as a crossed ribbon. In
 * {@code towOnly} mode (the horse sleigh, whose rigging is a solid model part) only the tow lead is drawn.
 */
final class SledRopes {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/sled/rope.png");
    private static final float HALF_WIDTH = 0.032F;
    /** Nose attachment: ahead of the sled's centre, above its runners. */
    private static final double NOSE_AHEAD = 0.75, NOSE_UP = 0.3;
    /** A pair's lines meet a little behind the dogs, at harness height. */
    private static final double JUNCTION_BACK = 0.45, JUNCTION_UP = 0.45, HARNESS_UP = 0.55, HARNESS_BACK = 0.15;
    private static final double LINE0_LENGTH = Gangline.WHEEL_GAP + 0.05 - JUNCTION_BACK + 0.12;
    private static final double LINE1_LENGTH = Gangline.PAIR_GAP + 0.12;
    private static final double TUG_LENGTH = 0.75;

    private final Rope tow = new Rope(14);
    private final Rope[] line = {new Rope(8), new Rope(8)};
    private final Rope[] tugs = {new Rope(4), new Rope(4), new Rope(4), new Rope(4)};
    private boolean towLive, lineLive[] = new boolean[2], tugLive[] = new boolean[4];
    private int lastTick = Integer.MIN_VALUE;
    private final boolean towOnly;
    private final double noseAhead, noseUp;

    /** The sled's ropes: the tow lead, the gangline and the tugs. */
    SledRopes() {
        this(false, NOSE_AHEAD, NOSE_UP);
    }

    /** @param towOnly draw only the tow lead (no gangline or tugs), anchored {@code noseAhead} ahead and {@code noseUp} up */
    SledRopes(boolean towOnly, double noseAhead, double noseUp) {
        this.towOnly = towOnly;
        this.noseAhead = noseAhead;
        this.noseUp = noseUp;
    }

    /** Steps the ropes once per sled tick (the renderer may run many frames per tick). */
    void tick(SledEntity sled) {
        if (sled.tickCount == lastTick) return;
        boolean fresh = lastTick == Integer.MIN_VALUE || sled.tickCount - lastTick > 5 || sled.tickCount < lastTick;
        lastTick = sled.tickCount;
        Level level = sled.level();
        Rope.Floor floor = (x, y, z) -> floorAt(level, x, y, z);

        Vec3 nose = nose(sled, 1F);
        Entity holder = sled.getLeashHolder();
        if (holder != null) {
            Vec3 hand = holder.getRopeHoldPosition(1F);
            if (fresh || !towLive) tow.reset(nose.x, nose.y, nose.z, hand.x, hand.y, hand.z);
            tow.step(nose.x, nose.y, nose.z, hand.x, hand.y, hand.z, RopeForce.SLACK, floor);
        }
        towLive = holder != null;

        List<Entity> dogs = towOnly ? List.of() : sled.dogEntities();
        int pairs = Gangline.pairs(dogs.size());
        Vec3 from = nose;
        for (int p = 0; p < 2; p++) {
            boolean live = p < pairs;
            if (live) {
                Vec3 j = junction(dogs, p, 1F);
                if (fresh || !lineLive[p]) line[p].reset(from.x, from.y, from.z, j.x, j.y, j.z);
                line[p].step(from.x, from.y, from.z, j.x, j.y, j.z, p == 0 ? LINE0_LENGTH : LINE1_LENGTH, floor);
                for (int k = 2 * p; k < Math.min(2 * p + 2, dogs.size()); k++) {
                    Vec3 h = harness(dogs.get(k), 1F);
                    if (fresh || !tugLive[k]) tugs[k].reset(j.x, j.y, j.z, h.x, h.y, h.z);
                    tugs[k].step(j.x, j.y, j.z, h.x, h.y, h.z, TUG_LENGTH, floor);
                }
                from = j;
            }
            lineLive[p] = live;
        }
        for (int k = 0; k < 4; k++) tugLive[k] = k < dogs.size();
    }

    void render(SledEntity sled, float pt, PoseStack poseStack, MultiBufferSource buffers) {
        if (!towLive && !lineLive[0]) return;
        Vec3 origin = new Vec3(Mth.lerp(pt, sled.xo, sled.getX()), Mth.lerp(pt, sled.yo, sled.getY()), Mth.lerp(pt, sled.zo, sled.getZ()));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Level level = sled.level();
        Vec3 nose = nose(sled, pt);
        Entity holder = sled.getLeashHolder();
        if (towLive && holder != null) draw(tow, nose, holder.getRopeHoldPosition(pt), pt, origin, level, poseStack, vc);
        if (towOnly) return;
        List<Entity> dogs = sled.dogEntities();
        Vec3 from = nose;
        for (int p = 0; p < 2; p++) {
            if (!lineLive[p] || 2 * p >= dogs.size()) continue;
            Vec3 j = junction(dogs, p, pt);
            draw(line[p], from, j, pt, origin, level, poseStack, vc);
            for (int k = 2 * p; k < Math.min(2 * p + 2, dogs.size()); k++) {
                if (tugLive[k]) draw(tugs[k], j, harness(dogs.get(k), pt), pt, origin, level, poseStack, vc);
            }
            from = j;
        }
    }

    private Vec3 nose(SledEntity sled, float pt) {
        float yaw = Mth.rotLerp(pt, sled.yRotO, sled.getYRot());
        double r = Math.toRadians(yaw);
        double x = Mth.lerp(pt, sled.xo, sled.getX()), y = Mth.lerp(pt, sled.yo, sled.getY()), z = Mth.lerp(pt, sled.zo, sled.getZ());
        return new Vec3(x - Math.sin(r) * noseAhead, y + noseUp - Math.sin(sled.bodyPitch(pt)) * noseAhead, z + Math.cos(r) * noseAhead);
    }

    private static Vec3 pos(Entity e, float pt) {
        return new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
    }

    private static float bodyYaw(Entity e, float pt) {
        return e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : e.getYRot();
    }

    /** Where pair {@code p}'s lines meet the gangline: between and a little behind its dogs. */
    private static Vec3 junction(List<Entity> dogs, int p, float pt) {
        Entity a = dogs.get(2 * p);
        Entity b = 2 * p + 1 < dogs.size() ? dogs.get(2 * p + 1) : a;
        Vec3 mid = pos(a, pt).add(pos(b, pt)).scale(0.5);
        double r = Math.toRadians(bodyYaw(a, pt));
        return new Vec3(mid.x + Math.sin(r) * JUNCTION_BACK, mid.y + JUNCTION_UP, mid.z - Math.cos(r) * JUNCTION_BACK);
    }

    private static Vec3 harness(Entity dog, float pt) {
        Vec3 p = pos(dog, pt);
        double r = Math.toRadians(bodyYaw(dog, pt));
        return new Vec3(p.x + Math.sin(r) * HARNESS_BACK, p.y + HARNESS_UP, p.z - Math.cos(r) * HARNESS_BACK);
    }

    /** Top of the block a rope point has sunk into, or -infinity in the air. */
    private static double floorAt(Level level, double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState state = level.getBlockState(pos);
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) return Double.NEGATIVE_INFINITY;
        double top = pos.getY() + shape.max(Direction.Axis.Y);
        return y < top ? top + 0.03 : Double.NEGATIVE_INFINITY;
    }

    /** One rope as two crossed ribbons, ends pinned to the interpolated anchors. */
    private static void draw(Rope rope, Vec3 a, Vec3 b, float pt, Vec3 origin, Level level, PoseStack poseStack, VertexConsumer vc) {
        int n = rope.segments();
        Vec3[] p = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) p[i] = new Vec3(rope.x(i, pt), rope.y(i, pt), rope.z(i, pt));
        p[0] = a;
        p[n] = b;
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < n; i++) {
            Vec3 d = p[i + 1].subtract(p[i]);
            if (d.lengthSqr() < 1e-8) continue;
            Vec3 side = d.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() < 1e-8) side = d.cross(new Vec3(1, 0, 0));
            side = side.normalize();
            Vec3 up = side.cross(d).normalize();
            int l0 = LevelRenderer.getLightColor(level, BlockPos.containing(p[i]));
            int l1 = LevelRenderer.getLightColor(level, BlockPos.containing(p[i + 1]));
            ribbon(vc, pose, p[i].subtract(origin), p[i + 1].subtract(origin), side.scale(HALF_WIDTH), up, l0, l1);
            ribbon(vc, pose, p[i].subtract(origin), p[i + 1].subtract(origin), up.scale(HALF_WIDTH), side, l0, l1);
        }
    }

    private static void ribbon(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 w, Vec3 normal, int l0, int l1) {
        Vector3f nrm = new Vector3f((float) normal.x, (float) normal.y, (float) normal.z);
        vertex(vc, pose, a.subtract(w), 0, 0, l0, nrm);
        vertex(vc, pose, a.add(w), 0, 1, l0, nrm);
        vertex(vc, pose, b.add(w), 1, 1, l1, nrm);
        vertex(vc, pose, b.subtract(w), 1, 0, l1, nrm);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, float u, float v, int light, Vector3f n) {
        vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, n.x, n.y, n.z);
    }
}

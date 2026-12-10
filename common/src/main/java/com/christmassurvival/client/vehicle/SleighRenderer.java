package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.vehicle.SleighEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the horse sleigh (or the chest sleigh) tilted to the ground, with the boat-style hit wobble. The body is
 * drawn from a greyscale texture tinted by the dye colour (undyed: deep Christmas red), then the fixed materials
 * (iron, gold, cream, wood) untinted; the two textures are complementary. The rigging is aimed every frame at the
 * hitched animals' interpolated positions, so it is right on every client, not just the driver's.
 */
public class SleighRenderer<T extends SleighEntity> extends EntityRenderer<T> {
    private static final ResourceLocation TEXTURE = ChristmasSurvival.id("textures/entity/sleigh/sleigh.png");
    private static final ResourceLocation BODY = ChristmasSurvival.id("textures/entity/sleigh/sleigh_body.png");
    /** The undyed body colour. */
    public static final int UNDYED = 0xB01E23;
    /** The dash (rigging pivot, rope anchor): the entity's nose, half the sleigh's 2.6 length ahead. */
    static final double NOSE_AHEAD = 1.3, NOSE_UP = 0.45;
    private static final float MAX_RIG_YAW = 60f, MAX_RIG_PITCH = 35f;

    private final SleighModel model;
    private final Map<T, SledRenderer.Bells> bells = new WeakHashMap<>();
    private final Map<T, SledRopes> ropes = new WeakHashMap<>();

    public SleighRenderer(EntityRendererProvider.Context context, boolean chest) {
        super(context);
        this.model = new SleighModel(context.bakeLayer(chest ? SleighModel.CHEST_LAYER : SleighModel.LAYER));
        this.shadowRadius = 0.9f;
    }

    /**
     * The rigging's aim from the nose to an animal (or a pair's midpoint): {yaw relative to the sleigh, degrees,
     * positive = to its right as in vanilla; pitch, degrees, negative = up}. Pure maths.
     */
    public static float[] riggingAngles(double noseX, double noseY, double noseZ, double animalX, double animalY, double animalZ, float sleighYaw) {
        double dx = animalX - noseX, dy = animalY - noseY, dz = animalZ - noseZ;
        double flat = Math.sqrt(dx * dx + dz * dz);
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = yaw - sleighYaw;
        rel = ((rel % 360) + 540) % 360 - 180;
        double pitch = -Math.toDegrees(Math.atan2(dy, flat));
        return new float[]{(float) rel, (float) pitch};
    }

    @Override
    public void render(T sleigh, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        SledRopes r = ropes.computeIfAbsent(sleigh, s -> new SledRopes(true, NOSE_AHEAD, NOSE_UP));
        r.tick(sleigh);
        r.render(sleigh, partialTick, poseStack, buffers);
        float yaw = Mth.rotLerp(partialTick, sleigh.yRotO, sleigh.getYRot());
        float bodyPitch = sleigh.bodyPitch(partialTick);
        aimRigging(sleigh, yaw, bodyPitch, partialTick);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotation(bodyPitch));
        poseStack.mulPose(Axis.ZP.rotation(sleigh.bodyRoll(partialTick)));
        float hurt = sleigh.getHurtTime() - partialTick;
        float damage = Math.max(0, sleigh.getDamage() - partialTick);
        if (hurt > 0) poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * sleigh.getHurtDir()));
        poseStack.scale(-1.0F, -1.0F, 1.0F);

        model.setupAnim(sleigh, 0, 0, sleigh.tickCount + partialTick, 0, 0);
        if (sleigh.hasBells()) {
            SledRenderer.Bells b = bells.computeIfAbsent(sleigh, s -> new SledRenderer.Bells());
            b.update(sleigh, partialTick);
            model.swingBells(b.fore.angle(partialTick), b.side.angle(partialTick));
        }
        int color = sleigh.getColor() == -1 ? UNDYED : sleigh.getColor();
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), light,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.opaque(color));
        model.renderToBuffer(poseStack, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
        super.render(sleigh, entityYaw, partialTick, poseStack, buffers, light);
    }

    /** Shafts toward one animal, the pole toward a pair's midpoint; hidden with no team. Set every frame (shared model). */
    private void aimRigging(T sleigh, float yaw, float bodyPitch, float pt) {
        List<Entity> team = sleigh.dogEntities();
        int n = Math.min(2, team.size());
        if (n == 0) {
            model.setRigging(0, 0, 0);
            return;
        }
        double tx = 0, ty = 0, tz = 0;
        for (int i = 0; i < n; i++) {
            Entity e = team.get(i);
            tx += Mth.lerp(pt, e.xo, e.getX()) / n;
            ty += Mth.lerp(pt, e.yo, e.getY()) / n;
            tz += Mth.lerp(pt, e.zo, e.getZ()) / n;
        }
        double rad = Math.toRadians(yaw);
        double x = Mth.lerp(pt, sleigh.xo, sleigh.getX()), y = Mth.lerp(pt, sleigh.yo, sleigh.getY()), z = Mth.lerp(pt, sleigh.zo, sleigh.getZ());
        // the nose at ground level (lowered by the body's pitch, as the drawn pivot is) and the animals' feet: on flat
        // ground the pitch is 0 and the mesh's own rise shows
        float[] a = riggingAngles(x - Math.sin(rad) * NOSE_AHEAD, y - Math.sin(bodyPitch) * NOSE_AHEAD,
                z + Math.cos(rad) * NOSE_AHEAD, tx, ty, tz, yaw);
        float rel = Mth.clamp(a[0], -MAX_RIG_YAW, MAX_RIG_YAW);
        float pitch = Mth.clamp(a[1] - (float) Math.toDegrees(bodyPitch), -MAX_RIG_PITCH, MAX_RIG_PITCH);
        model.setRigging(n, rel, pitch);
    }

    /** Also draw while only the horses are on screen; the model is longer than the entity's square box. */
    @Override
    public boolean shouldRender(T sleigh, Frustum frustum, double camX, double camY, double camZ) {
        if (super.shouldRender(sleigh, frustum, camX, camY, camZ)) return true;
        return sleigh.shouldRender(camX, camY, camZ) && frustum.isVisible(sleigh.getBoundingBox().inflate(sleigh.dogEntities().isEmpty() ? 1.0 : 4.0));
    }

    @Override
    public ResourceLocation getTextureLocation(T sleigh) {
        return TEXTURE;
    }
}

package com.christmassurvival.client.sports;

import com.christmassurvival.client.wearable.SkiAnimation;
import com.christmassurvival.item.HockeyStickItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Stick handling in camera space and the independent third-person skating pose. */
public final class HockeyAnimation {
    // The model's lower wrap is centered on (8,8,8), with the upper wrap centered at y=21.5.
    public static final float TOP_HAND_SHAFT_Y = (21.5f - 8f) * 0.72f / 16f;
    private static final float ARM_WIDTH = 0.75f;
    private static final float ARM_LENGTH = 0.92f;
    private static float releaseCharge;

    private static int localShotTicks = 0;
    private static int suppressSwingPacketTicks = 0;
    private static final int SHOT_DURATION = 11;
    private static final float STRIKE_PHASE = .28f;

    private HockeyAnimation() {}

    public static boolean isHockeyStick(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof HockeyStickItem;
    }

    public static boolean isHoldingStickTwoHanded(LivingEntity entity) {
        return entity != null && isHockeyStick(entity.getMainHandItem()) && entity.getOffhandItem().isEmpty();
    }

    /** Triggers snappy shot follow-through sweep; pass suppressPacket=true when firing from a charged Right-Click release. */
    public static void triggerShotFollowThrough(boolean suppressPacket) {
        // Item.releaseUsing runs before the client clears its use duration.
        releaseCharge = suppressPacket ? slapshotCharge(Minecraft.getInstance().player, 0f) : 0f;
        // Right-click release arrives before aiStep decrements the clock. Wrist shots start after it.
        localShotTicks = SHOT_DURATION + (suppressPacket ? 1 : 0);
        if (suppressPacket) {
            suppressSwingPacketTicks = 5;
        }
    }

    public static boolean shouldSendSwingPacket() {
        return suppressSwingPacketTicks <= 0;
    }

    public static void clientTick() {
        if (localShotTicks > 0) localShotTicks--;
        if (suppressSwingPacketTicks > 0) suppressSwingPacketTicks--;
    }

    /** Returns 0..1 slapshot wind-up charge progress when holding Right-Click with a Hockey Stick. */
    public static float slapshotCharge(LivingEntity entity, float partialTick) {
        if (entity instanceof Player p && p.isUsingItem() && isHockeyStick(p.getUseItem())) {
            int max = HockeyStickItem.maxChargeTicks(p);
            float held = (p.getUseItem().getUseDuration(p) - p.getUseItemRemainingTicks()) + partialTick;
            return Mth.clamp(held / (float) max, 0f, 1f);
        }
        return 0f;
    }

    /** Returns 0..1 shot follow-through curve (peaks quickly then eases smoothly back to ready stance). */
    public static float shotSweep(LivingEntity entity, float partialTick) {
        if (entity == Minecraft.getInstance().player && localShotTicks > 0) {
            float progress = 1.0f - (localShotTicks - partialTick) / (float) SHOT_DURATION;
            progress = Mth.clamp(progress, 0f, 1f);
            if (progress < STRIKE_PHASE) {
                return Mth.sin((progress / STRIKE_PHASE) * Mth.HALF_PI);
            }
            float t = (progress - STRIKE_PHASE) / (1f - STRIKE_PHASE);
            return 1.0f - (t * t * (3f - 2f * t));
        }
        if (entity != null && entity.swinging && isHockeyStick(entity.getMainHandItem())) {
            float a = entity.getAttackAnim(partialTick);
            return Mth.sin(a * Mth.PI);
        }
        return 0f;
    }

    /** One rigid transform for both grip points and the blade. Local +Y runs up the shaft. */
    record StickPose(float x, float y, float z, float yaw, float drop, float twist) {
        Quaternionf rotation() {
            return new Quaternionf().rotationYXZ(yaw * Mth.DEG_TO_RAD, (90f - drop) * Mth.DEG_TO_RAD, 0f)
                    .rotateY(twist * Mth.DEG_TO_RAD);
        }

        Vector3f grip(float height) {
            return rotation().transform(new Vector3f(0, height, 0)).add(x, y, z);
        }
    }

    static StickPose computeFirstPersonStickPose(int side, float charge, float sweep, double speed, float time) {
        float pull = charge * charge * (3f - 2f * charge);
        float skating = (float) Mth.clamp(speed / 0.26, 0.0, 1.0) * (1f - pull) * (1f - sweep);
        float stride = skating * Mth.sin(time * 0.34f);
        float lift = skating * Mth.cos(time * 0.68f);
        // Pivot through the lower glove. The blade moves out to the strong side on the
        // backswing, then extends forward across the ice while the top hand stays low.
        float x = .17f + .092f * pull - .19f * sweep + .035f * stride;
        float y = -.394f + .018f * pull - .01f * sweep + .009f * lift;
        float z = -1f - .03f * pull - .08f * sweep;
        float heading = 65f + 6f * pull - 22f * sweep + 4f * stride;
        float drop = 21f - 2.5f * pull - .5f * sweep + lift;
        float twist = -43f - 3f * pull - 12f * sweep;
        // Left-handed item display mirrors translations, but does not mirror element
        // geometry. Turn the toe around the shaft as well, without reversing face winding.
        return new StickPose(side * x, y, z, -side * heading, drop, side > 0 ? twist : 180f - twist);
    }

    /**
     * Builds an exact proper right-handed rotation aligning PlayerModel's arm shoulder axis (-Y)
     * directly from {@code fistPos} toward {@code shoulderTarget} (with natural forearm roll).
     */
    public static Quaternionf buildArmToShoulderRotation(Vector3f fistPos, Vector3f shoulderTarget, float forearmRollDeg) {
        Vector3f toShoulder = new Vector3f(shoulderTarget).sub(fistPos);
        if (toShoulder.lengthSquared() < 1e-6f) {
            return new Quaternionf();
        }
        Vector3f yAxis = toShoulder.normalize().negate();
        Vector3f refUp = new Vector3f(0f, 1f, 0f);
        if (Math.abs(yAxis.dot(refUp)) > 0.96f) {
            refUp.set(0f, 0f, -1f);
        }
        Vector3f xAxis = new Vector3f(refUp).cross(yAxis).normalize();
        Vector3f zAxis = new Vector3f(xAxis).cross(yAxis).normalize();

        Matrix3f basis = new Matrix3f(
                xAxis.x, xAxis.y, xAxis.z,
                yAxis.x, yAxis.y, yAxis.z,
                zAxis.x, zAxis.y, zAxis.z
        );
        Quaternionf q = new Quaternionf().setFromNormalized(basis);
        if (Math.abs(forearmRollDeg) > 1e-4f) {
            q.mul(Axis.YP.rotationDegrees(forearmRollDeg));
        }
        return q;
    }

    public static void poseFirstPerson(PoseStack poses, MultiBufferSource buffer, int light,
                                       AbstractClientPlayer player, float partialTick, float equip) {
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        float charge = slapshotCharge(player, partialTick);
        float sweep = charge > 0f ? 0f : shotSweep(player, partialTick);
        // Fade out the last held wind-up only on the outbound stroke.
        float elapsed = SHOT_DURATION - localShotTicks + partialTick;
        if (charge == 0f && elapsed < SHOT_DURATION * STRIKE_PHASE) {
            charge = releaseCharge * (1f - sweep);
        }
        var pose = computeFirstPersonStickPose(side, charge, sweep, player.getDeltaMovement().horizontalDistance(),
                player.tickCount + partialTick);
        // Vanilla also lowers the item when use starts and while attack strength refills.
        // Retain the slot transition without adding a second dip to either kind of shot.
        if (!player.isUsingItem() && !player.swinging && localShotTicks == 0) {
            poses.translate(0f, -.62f * equip, 0f);
        }
        if (!player.isInvisible() && !player.isSpectator()
                && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
            boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
            renderArm(poses, buffer, light, player, renderer, right, slim, pose.grip(0f));
            if (player.getOffhandItem().isEmpty()) {
                renderArm(poses, buffer, light, player, renderer, !right, slim, pose.grip(TOP_HAND_SHAFT_Y));
            }
        }
        poses.translate(pose.x, pose.y, pose.z);
        poses.mulPose(pose.rotation());
    }

    static void anchorArm(PoseStack poses, boolean right, boolean slim, Vector3f fist) {
        int side = right ? 1 : -1;
        poses.translate(fist.x, fist.y, fist.z);
        var shoulder = new Vector3f(.58f * side, -.81f, -.27f);
        poses.mulPose(buildArmToShoulderRotation(fist, shoulder, side * 12f));
        poses.scale(ARM_WIDTH, ARM_LENGTH, ARM_WIDTH);
        // HumanoidModel.setupAnim resets both arm pivots to y=2, including slim skins.
        poses.translate(SkiAnimation.fistCenterCancelX(right, slim), -10f / 16f, 0f);
    }

    private static void renderArm(PoseStack poses, MultiBufferSource buffer, int light,
                                  AbstractClientPlayer player, PlayerRenderer renderer,
                                  boolean right, boolean slim, Vector3f fist) {
        poses.pushPose();
        try {
            anchorArm(poses, right, slim, fist);
            SkiAnimation.renderGuardedHand(renderer, poses, buffer, light, player, right);
        } finally {
            poses.popPose();
        }
    }

    /** Third-person two-handed hockey posture, skating lean, slapshot wind-up, and follow-through! */
    public static void applyThirdPersonPose(HumanoidModel<?> model, LivingEntity entity,
                                            float limbSwing, float limbSwingAmount, float partialTick) {
        if (SkiAnimation.isRenderingFirstPersonArm()) return;
        if (!isHoldingStickTwoHanded(entity)) return;

        boolean mainRight = entity.getMainArm() == HumanoidArm.RIGHT;
        int side = mainRight ? 1 : -1;
        float charge = slapshotCharge(entity, partialTick);
        float sweep = shotSweep(entity, partialTick);
        double speed = entity.getDeltaMovement().horizontalDistance();

        float lean = Mth.clamp(0.14f + (float) Math.min(0.12, speed * 0.30) + charge * 0.08f, 0f, 0.30f);
        float[] waist = SkiAnimation.waistAnchoredBodyOffset(lean);
        model.body.xRot = lean;
        model.body.y = waist[0];
        model.body.z = waist[1];
        model.body.yRot = side * (-charge * 0.34f + sweep * 0.42f);

        model.head.y = model.body.y;
        model.head.z = model.body.z;
        model.rightArm.y = model.body.y + 2.0f;
        model.rightArm.z = model.body.z;
        model.leftArm.y = model.body.y + 2.0f;
        model.leftArm.z = model.body.z;

        var bottomArm = mainRight ? model.rightArm : model.leftArm;
        var topArm = mainRight ? model.leftArm : model.rightArm;

        float swingPitch = -charge * 0.48f + sweep * 0.58f;
        float swingYaw = side * (-charge * 0.36f + sweep * 0.54f);

        bottomArm.xRot = -0.78f + swingPitch;
        bottomArm.yRot = -0.16f * side + swingYaw;
        bottomArm.zRot = 0.08f * side;

        topArm.xRot = -0.68f + swingPitch * 0.72f;
        topArm.yRot = 0.56f * side + swingYaw * 0.65f;
        topArm.zRot = -0.14f * side;
    }
}

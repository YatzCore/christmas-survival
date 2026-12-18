package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.wearable.WoodenSkis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * First-person and third-person skiing & dual ski-pole animation curves + true 3D first-person skis & boots:
 * - Automatic dual-hand pole grip with exact vanilla PlayerModel pivot compensation (wide & slim skins)
 * - Guarded PlayerRenderer.renderHand call so third-person pose never leaks into first-person arms
 * - Synchronized Plant -> Power Push -> Recovery double-pole stroke
 * - Waist-anchored athletic third-person torso lean (zero torso-leg gap)
 * - Full 6-faced 3D first-person Wooden Skis with bindings and leather ski boots
 */
public final class SkiAnimation {
    private static final ResourceLocation SKI_TEX =
            ResourceLocation.fromNamespaceAndPath("christmassurvival", "textures/wearable/wooden_skis.png");

    private static boolean renderingFirstPersonArm = false;

    private SkiAnimation() {}

    public static boolean isRenderingFirstPersonArm() {
        return renderingFirstPersonArm;
    }

    /** Safely invokes PlayerRenderer.renderRightHand / renderLeftHand with third-person pose suppression. */
    public static void renderGuardedHand(PlayerRenderer pr, PoseStack poseStack, MultiBufferSource buffer,
                                         int combinedLight, AbstractClientPlayer player, boolean rightArm) {
        renderingFirstPersonArm = true;
        try {
            if (rightArm) {
                pr.renderRightHand(poseStack, buffer, combinedLight, player);
            } else {
                pr.renderLeftHand(poseStack, buffer, combinedLight, player);
            }
        } finally {
            renderingFirstPersonArm = false;
        }
    }

    public static boolean isSkiPoles(ItemStack stack) {
        return ModItems.SKI_POLES != null && !stack.isEmpty() && stack.is(ModItems.SKI_POLES.get());
    }

    /** True when the entity holds Ski Poles in main hand and should automatically mirror the second pole in offhand. */
    public static boolean shouldMirrorOffhandPole(LivingEntity entity) {
        return entity != null && isSkiPoles(entity.getMainHandItem()) && entity.getOffhandItem().isEmpty();
    }

    public static boolean hasAnyPoles(LivingEntity entity) {
        return entity != null && (isSkiPoles(entity.getMainHandItem()) || isSkiPoles(entity.getOffhandItem()));
    }

    /**
     * Exact X translation to cancel vanilla PlayerModel arm pivot (±5/16) + box center (±1/16 wide, ±0.5/16 slim),
     * bringing the fist center cleanly onto X = 0 (the Ski Pole grip axis).
     */
    public static float fistCenterCancelX(boolean rightArm, boolean slim) {
        float side = rightArm ? 1.0f : -1.0f;
        return side * (slim ? 5.5f / 16.0f : 6.0f / 16.0f);
    }

    /**
     * Exact Y translation to cancel vanilla PlayerModel arm pivot (2.0/16 wide, 2.5/16 slim) + fist center (8.0/16),
     * placing the pole shaft strictly INSIDE the center of the closed 4x4 fist!
     */
    public static float fistCenterCancelY(boolean slim) {
        return -(slim ? 10.5f / 16.0f : 10.0f / 16.0f);
    }

    /** Pure waist-anchor helper: computes (bodyY, bodyZ) so bottom of 12px torso stays locked at (0, 12.2, 0). */
    public static float[] waistAnchoredBodyOffset(float leanRad) {
        float by = 12.2f - 12.0f * Mth.cos(leanRad);
        float bz = -12.0f * Mth.sin(leanRad);
        return new float[]{by, bz};
    }

    /** Returns 0 when idle, or smooth 0..1 progress through the double-pole push animation. */
    public static float polePushPhase(LivingEntity entity, float partialTick) {
        if (entity instanceof Player p && ModItems.SKI_POLES != null) {
            if (p == Minecraft.getInstance().player) {
                float local = SkisClient.polePushProgress(partialTick);
                if (local > 0.001f) return local;
            }
            float cd = p.getCooldowns().getCooldownPercent(ModItems.SKI_POLES.get(), partialTick);
            if (cd > 0.001f) return Mth.clamp(1.0f - cd, 0f, 1f);
        }
        return 0f;
    }

    /** Evaluates the double-pole stroke curve (-0.58 = forward plant, +1.0 = swept back behind hips). */
    public static float strokeSweep(float phase) {
        if (phase <= 0f || phase >= 1f) return 0f;
        if (phase < 0.22f) {
            float t = phase / 0.22f;
            return -0.58f * Mth.sin(t * Mth.HALF_PI);
        }
        if (phase < 0.66f) {
            float t = (phase - 0.22f) / 0.44f;
            float smooth = t * t * (3f - 2f * t);
            return Mth.lerp(smooth, -0.58f, 1.0f);
        }
        float t = (phase - 0.66f) / 0.34f;
        float smooth = t * t * (3f - 2f * t);
        return Mth.lerp(smooth, 1.0f, 0f);
    }

    /** First-person transform applied right before rendering each Ski Pole + gripping arm. */
    public static void applyFirstPersonPoleTransform(PoseStack poseStack, AbstractClientPlayer player,
                                                     HumanoidArm arm, float partialTick) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float phase = polePushPhase(player, partialTick);
        float sweep = strokeSweep(phase);
        boolean skiing = SkisClient.isSkiing() && WoodenSkis.isWearing(player);
        double speed = skiing ? SkisClient.currentSpeed() : player.getDeltaMovement().horizontalDistance();

        // Natural lower-outer shoulder-width ready stance: pole passes straight through the center of both closed fists!
        float pitchDeg = 16f;
        float rollDeg = side * -7f;
        float yawDeg = 0f;
        float tx = side * -0.03f;
        float ty = 0.05f;
        float tz = -0.20f;

        if (phase > 0f) {
            // Vivid double-pole Plant -> Power Sweep -> Recovery across lower view
            float plantDip = phase < 0.26f ? Mth.sin((phase / 0.26f) * Mth.PI) : 0f;
            pitchDeg += sweep * -48f + plantDip * 14f;
            ty += -Math.max(0f, sweep) * 0.14f - plantDip * 0.04f;
            tz += sweep * 0.18f - plantDip * 0.12f;
            tx += side * (Math.max(0f, sweep) * 0.08f - plantDip * 0.02f);
            rollDeg += side * sweep * 10f;
        } else if (skiing && speed > 0.04) {
            float glide = Mth.sin(SkisClient.stridePhase() + (side > 0 ? 0f : Mth.PI));
            float amp = (float) Math.min(1.0, speed / 0.26);
            pitchDeg += glide * 7.5f * amp;
            tz += glide * 0.045f * amp;
            ty += Mth.sin(SkisClient.stridePhase() * 2f) * 0.012f * amp;
            rollDeg += SkisClient.smoothedSteer() * 11f;
            if (speed > 0.42 && !SkisClient.isSnowplowing()) {
                // Aerodynamic downhill tuck: pull poles back cleanly alongside your hips
                pitchDeg += 32f;
                ty -= 0.04f;
                tz += 0.10f;
            }
        }

        if (skiing && SkisClient.isSnowplowing()) {
            tx += side * 0.06f;
            rollDeg += side * 10f;
            pitchDeg += 8f;
        }

        poseStack.translate(tx, ty, tz);
        poseStack.mulPose(Axis.YP.rotationDegrees(yawDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rollDeg));
    }

    /** Renders the player's actual arm, sleeve, and worn gloves wrapped tightly around the Ski Pole grip at (0,0,0). */
    public static void renderFirstPersonGrippingArm(PoseStack poseStack, MultiBufferSource buffer, int combinedLight,
                                                    AbstractClientPlayer player, HumanoidArm arm) {
        if (player.isInvisible() || player.isSpectator()) return;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerRenderer pr)) return;

        boolean right = arm == HumanoidArm.RIGHT;
        int side = right ? 1 : -1;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;

        poseStack.pushPose();
        // Pole handle passes strictly through the center of the closed hand: pommel & crimson grip emerge above, shaft below!
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 22f));
        poseStack.mulPose(Axis.XP.rotationDegrees(-76f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * -18f));
        poseStack.scale(0.56f, 0.56f, 0.56f);
        poseStack.translate(fistCenterCancelX(right, slim), fistCenterCancelY(slim), 0.0f);

        renderingFirstPersonArm = true;
        try {
            if (right) {
                pr.renderRightHand(poseStack, buffer, combinedLight, player);
            } else {
                pr.renderLeftHand(poseStack, buffer, combinedLight, player);
            }
        } finally {
            renderingFirstPersonArm = false;
        }
        poseStack.popPose();
    }

    /** Third-person full-body skiing stance & dual-hand ski pole animation in HumanoidModel.setupAnim. */
    public static void applyThirdPersonPose(HumanoidModel<?> model, LivingEntity entity,
                                            float limbSwing, float limbSwingAmount, float ageInTicks, float partialTick) {
        // When PlayerRenderer.renderHand invokes setupAnim internally, keep arms strictly neutral at vanilla rest!
        if (renderingFirstPersonArm) {
            model.rightArm.xRot = 0f;
            model.rightArm.yRot = 0f;
            model.rightArm.zRot = 0f;
            model.leftArm.xRot = 0f;
            model.leftArm.yRot = 0f;
            model.leftArm.zRot = 0f;
            return;
        }

        boolean wearingSkis = WoodenSkis.isWearing(entity);
        boolean dualPoles = shouldMirrorOffhandPole(entity)
                || (isSkiPoles(entity.getMainHandItem()) && isSkiPoles(entity.getOffhandItem()));
        boolean anyPoles = hasAnyPoles(entity);
        if (!wearingSkis && !anyPoles) return;

        boolean onSnow = wearingSkis && entity.onGround() && WoodenSkis.isOnSnow(entity.level(), entity);
        double speed = entity.getDeltaMovement().horizontalDistance();
        boolean isLocal = entity == Minecraft.getInstance().player;
        if (isLocal && SkisClient.isSkiing()) {
            speed = Math.max(speed, SkisClient.currentSpeed());
        }
        float phase = polePushPhase(entity, partialTick);
        float sweep = strokeSweep(phase);

        // --- Legs & Waist-Locked Torso Skiing Stance ---
        if (onSnow) {
            boolean snowplow = (isLocal && SkisClient.isSnowplowing()) || (entity.isShiftKeyDown() && speed > 0.05);
            boolean downhillTuck = !snowplow && speed > 0.42;

            float lean = downhillTuck ? 0.28f : (snowplow ? 0.16f : (float) Math.min(0.18, 0.04 + speed * 0.24));
            if (phase > 0f) {
                lean += Math.max(0f, sweep) * 0.14f;
            }
            lean = Mth.clamp(lean, 0f, 0.34f);

            float[] waist = waistAnchoredBodyOffset(lean);
            model.body.xRot = lean;
            model.body.y = waist[0];
            model.body.z = waist[1];

            model.head.y = model.body.y;
            model.head.z = model.body.z;
            model.rightArm.y = model.body.y + 2.0f;
            model.rightArm.z = model.body.z;
            model.leftArm.y = model.body.y + 2.0f;
            model.leftArm.z = model.body.z;

            model.rightLeg.y = 12.0f;
            model.leftLeg.y = 12.0f;
            model.rightLeg.z = 0.0f;
            model.leftLeg.z = 0.0f;

            if (snowplow) {
                model.rightLeg.xRot = -0.10f;
                model.leftLeg.xRot = -0.10f;
                model.rightLeg.zRot = 0.10f;
                model.leftLeg.zRot = -0.10f;
                model.rightLeg.yRot = -0.22f;
                model.leftLeg.yRot = 0.22f;
            } else if (downhillTuck) {
                float carve = isLocal ? SkisClient.smoothedSteer() * 0.14f : 0f;
                model.rightLeg.xRot = -0.12f;
                model.leftLeg.xRot = -0.08f;
                model.rightLeg.zRot = carve;
                model.leftLeg.zRot = carve;
                model.rightLeg.yRot = 0f;
                model.leftLeg.yRot = 0f;
            } else {
                float glide = Mth.sin(limbSwing * 0.42f) * Math.min(0.18f, limbSwingAmount * 0.28f);
                model.rightLeg.xRot = glide;
                model.leftLeg.xRot = -glide;
                model.rightLeg.zRot = 0.02f;
                model.leftLeg.zRot = -0.02f;
                model.rightLeg.yRot = 0f;
                model.leftLeg.yRot = 0f;
            }
        } else {
            model.body.y = 0f;
            model.body.z = 0f;
            model.head.y = 0f;
            model.head.z = 0f;
            model.rightArm.y = 2.0f;
            model.rightArm.z = 0f;
            model.leftArm.y = 2.0f;
            model.leftArm.z = 0f;
            model.rightLeg.z = 0f;
            model.leftLeg.z = 0f;
        }

        // --- Arms & Dual Ski Poles ---
        if (dualPoles || (anyPoles && onSnow)) {
            if (phase > 0f) {
                float armPitch = -0.52f + sweep * 1.25f;
                model.rightArm.xRot = armPitch;
                model.leftArm.xRot = armPitch;
                model.rightArm.zRot = 0.14f + Math.max(0f, sweep) * 0.10f;
                model.leftArm.zRot = -0.14f - Math.max(0f, sweep) * 0.10f;
                model.rightArm.yRot = -0.06f;
                model.leftArm.yRot = 0.06f;
            } else if (onSnow && speed > 0.42 && !entity.isShiftKeyDown()) {
                model.rightArm.xRot = -0.78f;
                model.leftArm.xRot = -0.78f;
                model.rightArm.zRot = 0.22f;
                model.leftArm.zRot = -0.22f;
            } else {
                float stride = onSnow ? Mth.sin(limbSwing * 0.42f) * Math.min(0.28f, limbSwingAmount * 0.36f) : 0f;
                model.rightArm.xRot = -0.48f - stride;
                model.leftArm.xRot = -0.48f + stride;
                model.rightArm.zRot = 0.12f;
                model.leftArm.zRot = -0.12f;
            }
        }
    }

    /** Renders true 3D wooden skis, forged bindings, and leather winter ski boots under the player in First Person! */
    public static void renderFirstPersonSkis(PoseStack poseStack, Camera camera, MultiBufferSource buffers, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson() || mc.options.hideGui) return;
        if (player.isSpectator() || !WoodenSkis.isWearing(player)) return;

        Vec3 pPos = player.getPosition(partialTick);
        Vec3 cam = camera.getPosition();
        float yaw = Mth.lerp(partialTick, player.yRotO, player.getYRot());
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(pPos.x, pPos.y + 0.25, pPos.z));

        double groundLift = 0.015;
        var feetState = mc.level.getBlockState(player.blockPosition());
        if (feetState.getBlock() instanceof SnowLayerBlock) {
            double snowTop = player.blockPosition().getY() + feetState.getValue(SnowLayerBlock.LAYERS) * 0.125;
            groundLift = Mth.clamp(snowTop - pPos.y + 0.008, 0.01, 0.15);
        }

        poseStack.pushPose();
        poseStack.translate(pPos.x - cam.x, pPos.y - cam.y + groundLift, pPos.z - cam.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));

        boolean snowplow = SkisClient.isSkiing() && SkisClient.isSnowplowing();
        float carveRoll = SkisClient.isSkiing() ? SkisClient.smoothedSteer() * 6.5f : 0f;
        float stride = SkisClient.isSkiing()
                ? Mth.sin(SkisClient.stridePhase()) * (float) Math.min(0.075, SkisClient.currentSpeed() * 0.22)
                : 0f;

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(SKI_TEX));
        drawFirstPersonSki3D(poseStack, vc, light, -0.145f, stride, snowplow ? 13f : 0f, carveRoll);
        drawFirstPersonSki3D(poseStack, vc, light, 0.145f, -stride, snowplow ? -13f : 0f, carveRoll);
        poseStack.popPose();
    }

    private static void drawFirstPersonSki3D(PoseStack ps, VertexConsumer vc, int light,
                                             float xOffset, float zSlide, float plowYaw, float roll) {
        ps.pushPose();
        ps.translate(xOffset, 0f, zSlide);
        if (plowYaw != 0f) ps.mulPose(Axis.YP.rotationDegrees(plowYaw));
        if (roll != 0f) ps.mulPose(Axis.ZP.rotationDegrees(roll));

        // UV helpers into 64x64 wooden_skis.png
        // Birch + crimson top stripe: [18..21, 11..29], side wood: [0..16, 28..29], crimson tip: [36..39, 0..2]
        // Leather boot: [4..8, 0..4], steel binding: [48..55, 52..59], wool cuff: [56..63, 52..59]
        final float S = 64f;

        // 1. Main 3D wooden ski plank (centered under player's feet z = -0.56 .. +0.62, forward is +Z)
        drawBox3D(ps, vc, light, -0.070f, 0.0f, -0.56f, 0.070f, 0.028f, 0.62f,
                18f / S, 11f / S, 21f / S, 29f / S,
                1f / S, 28f / S, 16f / S, 29f / S);

        // 2. Smooth 2-stage upturned crimson & golden Nordic ski tip (+Z forward)
        ps.pushPose();
        ps.translate(0f, 0.0f, 0.62f);
        ps.mulPose(Axis.XP.rotationDegrees(-22f));
        drawBox3D(ps, vc, light, -0.068f, 0.0f, 0.0f, 0.068f, 0.026f, 0.15f,
                36f / S, 0f / S, 39f / S, 2f / S,
                36f / S, 2f / S, 39f / S, 3f / S);
        ps.translate(0f, 0.0f, 0.15f);
        ps.mulPose(Axis.XP.rotationDegrees(-24f));
        drawBox3D(ps, vc, light, -0.062f, 0.0f, 0.0f, 0.062f, 0.024f, 0.13f,
                36f / S, 2f / S, 39f / S, 3f / S,
                36f / S, 2f / S, 39f / S, 3f / S);
        ps.popPose();

        // 3. Forged iron binding plate & front toe clamp locking the boot to the wooden ski
        drawBox3D(ps, vc, light, -0.062f, 0.028f, -0.16f, 0.062f, 0.044f, 0.18f,
                49f / S, 53f / S, 54f / S, 58f / S,
                49f / S, 53f / S, 54f / S, 58f / S);
        drawBox3D(ps, vc, light, -0.074f, 0.040f, 0.13f, 0.074f, 0.076f, 0.185f,
                49f / S, 53f / S, 54f / S, 58f / S,
                49f / S, 53f / S, 54f / S, 58f / S);

        // 4. 3D oiled-leather winter ski boot + cozy sheepskin collar cuff right under your feet!
        drawBox3D(ps, vc, light, -0.072f, 0.044f, -0.14f, 0.072f, 0.135f, 0.155f,
                4f / S, 0f / S, 8f / S, 4f / S,
                4f / S, 4f / S, 8f / S, 7f / S);
        drawBox3D(ps, vc, light, -0.074f, 0.125f, -0.145f, 0.074f, 0.185f, 0.045f,
                4f / S, 4f / S, 8f / S, 7f / S,
                4f / S, 4f / S, 8f / S, 7f / S);
        drawBox3D(ps, vc, light, -0.079f, 0.180f, -0.150f, 0.079f, 0.212f, 0.050f,
                57f / S, 53f / S, 62f / S, 58f / S,
                57f / S, 53f / S, 62f / S, 58f / S);

        ps.popPose();
    }

    private static void drawBox3D(PoseStack ps, VertexConsumer vc, int light,
                                  float x0, float y0, float z0, float x1, float y1, float z1,
                                  float tu0, float tv0, float tu1, float tv1,
                                  float su0, float sv0, float su1, float sv1) {
        Matrix4f m = ps.last().pose();
        // UP (shade 1.0)
        quad(vc, m, light, 255, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, tu0, tv0, tu1, tv1, 0, 1, 0);
        // DOWN (shade 0.58)
        quad(vc, m, light, 148, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, su0, sv0, su1, sv1, 0, -1, 0);
        // FRONT +Z (shade 0.88)
        quad(vc, m, light, 224, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, su0, sv0, su1, sv1, 0, 0, 1);
        // BACK -Z (shade 0.82)
        quad(vc, m, light, 210, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, su0, sv0, su1, sv1, 0, 0, -1);
        // WEST -X (shade 0.76)
        quad(vc, m, light, 194, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, su0, sv0, su1, sv1, -1, 0, 0);
        // EAST +X (shade 0.80)
        quad(vc, m, light, 204, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, su0, sv0, su1, sv1, 1, 0, 0);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, int light, int shade,
                             float ax, float ay, float az,
                             float bx, float by, float bz,
                             float cx, float cy, float cz,
                             float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz) {
        vc.addVertex(m, ax, ay, az).setColor(shade, shade, shade, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, bx, by, bz).setColor(shade, shade, shade, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, cx, cy, cz).setColor(shade, shade, shade, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, dx, dy, dz).setColor(shade, shade, shade, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }
}

package com.christmassurvival.client.wearable;

import com.christmassurvival.client.vehicle.TrackRenderer;
import com.christmassurvival.item.SkiPolesItem;
import com.christmassurvival.wearable.WoodenSkis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side skiing controller: snow glide, downhill carving, snowplow spray, pole impulse, FOV boost,
 * ski animation state, and twin ski tracks in {@link TrackRenderer}.
 */
public final class SkisClient {
    private static boolean activeThisTick;
    private static boolean hadStoredVel;
    private static boolean wasOnSnow;
    private static boolean snowplowing;
    private static double storedVx, storedVz;
    private static double intendedVx, intendedVz;
    private static double lastSpeed;
    private static float smoothedSteer;
    private static float stridePhase;
    private static int polePushTicks;
    private static int prevPolePushTicks;
    private static int glideSoundCooldown;

    private SkisClient() {}

    public static void triggerPolePush() {
        polePushTicks = SkiPolesItem.COOLDOWN_TICKS;
        prevPolePushTicks = SkiPolesItem.COOLDOWN_TICKS;
    }

    public static boolean isSkiing() { return wasOnSnow; }
    public static boolean isSnowplowing() { return snowplowing; }
    public static double currentSpeed() { return lastSpeed; }
    public static float smoothedSteer() { return smoothedSteer; }
    public static float stridePhase() { return stridePhase; }

    /** Returns 0.0 when idle, or 0..1 progress through the double-pole push stroke. */
    public static float polePushProgress(float partialTick) {
        if (polePushTicks <= 0 && prevPolePushTicks <= 0) return 0f;
        float rem = Mth.lerp(partialTick, prevPolePushTicks, polePushTicks);
        return Mth.clamp(1.0f - (rem / (float) SkiPolesItem.COOLDOWN_TICKS), 0f, 1f);
    }

    public static void beforeTravel(LocalPlayer player) {
        activeThisTick = false;
        prevPolePushTicks = polePushTicks;
        if (player.isPassenger() || player.getAbilities().flying || player.isInWater() || player.isFallFlying()
                || !WoodenSkis.isWearing(player)) {
            reset(player.getId());
            return;
        }
        if (polePushTicks > 0) polePushTicks--;
        if (glideSoundCooldown > 0) glideSoundCooldown--;

        Level level = player.level();
        boolean onGround = player.onGround();
        boolean onSnow = onGround && WoodenSkis.isOnSnow(level, player);
        Vec3 v = player.getDeltaMovement();
        double vx0 = hadStoredVel ? storedVx : v.x;
        double vz0 = hadStoredVel ? storedVz : v.z;

        if (!onSnow && !(wasOnSnow && !onGround && Math.hypot(vx0, vz0) > 0.25)) {
            TrackRenderer.breakSkis(player.getId());
            hadStoredVel = false;
            wasOnSnow = false;
            snowplowing = false;
            smoothedSteer *= 0.75f;
            lastSpeed = Math.max(0, lastSpeed * 0.8);
            return;
        }

        float fwd = (player.input.up ? 1.0f : 0.0f) - (player.input.down ? 1.0f : 0.0f);
        float strafe = (player.input.left ? 1.0f : 0.0f) - (player.input.right ? 1.0f : 0.0f);
        boolean sneak = player.input.shiftKeyDown;
        double slope = onSnow ? WoodenSkis.sampleSlope(level, player) : 0.0;

        smoothedSteer = Mth.lerp(0.22f, smoothedSteer, strafe);

        WoodenSkis.Result r = WoodenSkis.step(
                vx0, v.y, vz0, player.getYRot(),
                fwd, strafe, player.isSprinting(), sneak,
                onGround, onSnow, slope, polePushTicks);

        activeThisTick = true;
        intendedVx = r.vx();
        intendedVz = r.vz();
        player.setDeltaMovement(r.vx(), r.vy(), r.vz());
        double speed = Math.hypot(r.vx(), r.vz());
        lastSpeed = speed;
        wasOnSnow = onSnow;
        snowplowing = r.snowplow();
        if (onSnow && speed > 0.03) {
            stridePhase += (float) (speed * 0.85);
        }

        if (onGround && onSnow && speed > 0.03) {
            TrackRenderer.recordSkis(level, player.getId(), player.getX(), player.getY(), player.getZ(),
                    player.getYRot(), speed, r.snowplow() || r.carving(), level.getGameTime());
        } else {
            TrackRenderer.breakSkis(player.getId());
        }

        if (onGround && onSnow && speed > 0.22) {
            if (glideSoundCooldown == 0) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.POWDER_SNOW_STEP,
                        SoundSource.PLAYERS, (r.snowplow() || r.carving()) ? 0.42f : 0.18f,
                        1.45f + (float) Math.min(0.4, speed * 0.4), false);
                glideSoundCooldown = (r.snowplow() || r.carving()) ? 6 : 11;
            }
            if (r.snowplow() || r.carving() || (speed > 0.40 && player.tickCount % 2 == 0)) {
                RandomSource rand = player.getRandom();
                int count = (r.snowplow() || r.carving()) ? 4 : 1;
                for (int i = 0; i < count; i++) {
                    level.addParticle(ParticleTypes.SNOWFLAKE,
                            player.getX() + (rand.nextDouble() - 0.5) * 0.4,
                            player.getY() + 0.08,
                            player.getZ() + (rand.nextDouble() - 0.5) * 0.4,
                            -r.vx() * 0.22, 0.05 + rand.nextDouble() * 0.05, -r.vz() * 0.22);
                }
            }
        }
    }

    public static void afterTravel(LocalPlayer player) {
        if (!activeThisTick) return;
        activeThisTick = false;
        Vec3 post = player.getDeltaMovement();
        if (player.horizontalCollision) {
            storedVx = post.x;
            storedVz = post.z;
            hadStoredVel = true;
            return;
        }
        storedVx = intendedVx;
        storedVz = intendedVz;
        hadStoredVel = true;
        player.setDeltaMovement(intendedVx, post.y, intendedVz);
    }

    private static void reset(int entityId) {
        if (hadStoredVel || wasOnSnow) {
            TrackRenderer.breakSkis(entityId);
        }
        polePushTicks = 0;
        prevPolePushTicks = 0;
        wasOnSnow = false;
        snowplowing = false;
        activeThisTick = false;
        hadStoredVel = false;
        smoothedSteer = 0f;
        lastSpeed = 0.0;
    }

    public static float fovBoost(LocalPlayer player) {
        if (!wasOnSnow || !WoodenSkis.isWearing(player)) return 1.0f;
        return lastSpeed > 0.30 ? 1.0f + (float) Math.min(0.14, (lastSpeed - 0.30) * 0.32) : 1.0f;
    }
}

package com.christmassurvival.wearable;

import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pure cross-country and downhill skiing physics for Wooden Skis (Лыжи).
 * Glides smoothly across snow layers without deep-snow slowdown, accelerates down slopes,
 * surges forward with Ski Pole pushes, and brakes with Sneak (snowplow).
 */
public final class WoodenSkis {
    public static final double NORMAL_MAX_SPEED = 0.255;
    public static final double SPRINT_MAX_SPEED = 0.325;
    public static final double POLE_BOOST_BONUS = 0.095;
    public static final double DOWNHILL_MAX_SPEED = 0.74;
    public static final double GLIDE_RETENTION = 0.935;
    public static final double SNOWPLOW_RETENTION = 0.78;
    public static final double CARVE_ALIGNMENT = 0.34;
    public static final double AIR_RETENTION = 0.985;

    private WoodenSkis() {}

    public record Result(
            double vx,
            double vy,
            double vz,
            boolean snowplow,
            boolean carving,
            double slopeRatio
    ) {}

    public static boolean isWearing(LivingEntity entity) {
        return ModConfig.get().wearableEffectsEnabled && WearableQuery.wears(entity, ModWearables.WOODEN_SKIS);
    }

    public static boolean isOnSnow(Level level, Entity entity) {
        BlockState feet = level.getBlockState(entity.blockPosition());
        BlockState below = level.getBlockState(entity.getOnPos());
        return feet.is(BlockTags.SNOW) || below.is(BlockTags.SNOW) || feet.getBlock() instanceof SnowloggedBlock;
    }

    /** Samples snow height ~1.2 blocks ahead vs behind along yaw; positive = downhill, negative = uphill. */
    public static double sampleSlope(Level level, Entity entity) {
        double yawRad = Math.toRadians(entity.getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double y0 = entity.getY();
        double front = surfaceHeightAt(level, entity.getX() + fx * 1.2, y0, entity.getZ() + fz * 1.2);
        double back = surfaceHeightAt(level, entity.getX() - fx * 1.2, y0, entity.getZ() - fz * 1.2);
        if (Double.isNaN(front) || Double.isNaN(back)) return 0.0;
        double delta = back - front;
        return Math.max(-0.85, Math.min(0.85, delta / 2.4));
    }

    private static double surfaceHeightAt(Level level, double x, double baseY, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        int iy = (int) Math.floor(baseY);
        for (int dy = 1; dy >= -2; dy--) {
            p.set(ix, iy + dy, iz);
            BlockState st = level.getBlockState(p);
            if (st.getBlock() instanceof SnowLayerBlock) {
                return p.getY() + st.getValue(SnowLayerBlock.LAYERS) / 8.0;
            }
            if (!st.getCollisionShape(level, p).isEmpty()) {
                return p.getY() + 1.0;
            }
        }
        return Double.NaN;
    }

    public static Result step(double vx, double vy, double vz, float playerYaw,
                              float forwardInput, float strafeInput,
                              boolean sprinting, boolean sneaking,
                              boolean onGround, boolean onSnow,
                              double slopeRatio, int polePushTicks) {
        double yawRad = Math.toRadians(playerYaw);
        double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);
        double leftX = Math.cos(yawRad), leftZ = Math.sin(yawRad);

        double wishX = fwdX * forwardInput + leftX * strafeInput;
        double wishZ = fwdZ * forwardInput + leftZ * strafeInput;
        double wishLen = Math.hypot(wishX, wishZ);
        boolean hasInput = wishLen > 0.05;
        if (hasInput) {
            wishX /= wishLen;
            wishZ /= wishLen;
        }

        double speed = Math.hypot(vx, vz);

        if (!onGround) {
            double nvx = vx * AIR_RETENTION;
            double nvz = vz * AIR_RETENTION;
            return new Result(nvx, vy, nvz, false, false, slopeRatio);
        }

        if (!onSnow) {
            return new Result(vx * 0.80, vy, vz * 0.80, false, false, 0.0);
        }

        // Sneak: snowplow brake
        if (sneaking && speed > 0.06) {
            double stopSpeed = speed * SNOWPLOW_RETENTION;
            if (stopSpeed < 0.02) return new Result(0, vy, 0, true, false, slopeRatio);
            return new Result(vx * SNOWPLOW_RETENTION, vy, vz * SNOWPLOW_RETENTION, true, false, slopeRatio);
        }

        double slopeBonus = slopeRatio > 0.03 ? Math.min(0.42, slopeRatio * 0.62) : (slopeRatio < -0.06 ? Math.max(-0.09, slopeRatio * 0.16) : 0.0);
        // Smooth bell-curved pole push synced with the double-pole arm sweep (ticks 14..3 of a 16-tick stride)
        double pushCurve = 0.0;
        if (polePushTicks > 0) {
            double p = Math.max(0.0, Math.min(1.0, (16.0 - polePushTicks) / 16.0));
            if (p >= 0.12 && p <= 0.78) {
                pushCurve = Math.sin(((p - 0.12) / 0.66) * Math.PI);
            } else {
                pushCurve = 0.25;
            }
        }
        double poleBonus = polePushTicks > 0 ? POLE_BOOST_BONUS * (0.45 + 0.55 * pushCurve) : 0.0;
        double baseCap = sprinting ? SPRINT_MAX_SPEED : NORMAL_MAX_SPEED;
        double maxSpeed = Math.min(DOWNHILL_MAX_SPEED, Math.max(0.20, baseCap + slopeBonus + poleBonus));

        // Pole push impulse drives smoothly forward during the power sweep even without pressing W
        double pushImpulse = polePushTicks > 0 ? (0.012 + 0.042 * pushCurve) : 0.0;
        double downGravity = slopeRatio > 0.04 ? slopeRatio * 0.042 : 0.0;

        if (hasInput || downGravity > 0.0 || pushImpulse > 0.0) {
            double targetDirX = hasInput ? wishX : fwdX;
            double targetDirZ = hasInput ? wishZ : fwdZ;
            double accel = (sprinting ? 0.036 : 0.028) + downGravity + pushImpulse;

            double dirX = targetDirX, dirZ = targetDirZ;
            boolean carving = false;
            if (speed > 0.05) {
                double curX = vx / speed, curZ = vz / speed;
                double dot = Math.max(-1.0, Math.min(1.0, curX * targetDirX + curZ * targetDirZ));
                carving = Math.toDegrees(Math.acos(dot)) > 22.0 && speed > 0.25;
                dirX = curX + (targetDirX - curX) * CARVE_ALIGNMENT;
                dirZ = curZ + (targetDirZ - curZ) * CARVE_ALIGNMENT;
                double dl = Math.hypot(dirX, dirZ);
                if (dl > 1e-6) {
                    dirX /= dl;
                    dirZ /= dl;
                }
            }

            double nextSpeed = speed < maxSpeed ? Math.min(maxSpeed, speed + accel) : speed * 0.988;
            return new Result(dirX * nextSpeed, vy, dirZ * nextSpeed, false, carving, slopeRatio);
        }

        double glideSpeed = speed * GLIDE_RETENTION;
        if (glideSpeed < 0.012) return new Result(0, vy, 0, false, false, slopeRatio);
        return new Result(vx * GLIDE_RETENTION, vy, vz * GLIDE_RETENTION, false, false, slopeRatio);
    }
}

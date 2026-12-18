package com.christmassurvival.wearable;

import com.christmassurvival.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pure skating physics for Ice Skates: momentum glide, razor-sharp blade edge carving (replaces vanilla's clumsy
 * ice slip), subtle carve-pumping bonus when weaving on ice, smooth snow-edge coasting off frozen lakes,
 * Sneak Hockey Stops & Power-Carves, and graceful Space Skating Leaps across ice cracks/gaps.
 */
public final class IceSkates {
    public static final double NORMAL_MAX_SPEED = 0.58;
    public static final double SPRINT_MAX_SPEED = 0.78;
    public static final double BLUE_ICE_MAX_SPEED = 0.88;
    public static final double CARVE_PUMP_BONUS = 0.08;
    public static final double GLIDE_RETENTION = 0.978;
    public static final double SNOW_COAST_RETENTION = 0.90;
    public static final double HOCKEY_STOP_RETENTION = 0.74;
    public static final double CARVE_ALIGNMENT = 0.42;
    public static final double POWER_CARVE_ALIGNMENT = 0.56;
    public static final double LEAP_MIN_SPEED = 0.25;
    public static final double LEAP_VY = 0.50;
    public static final double LEAP_BOOST = 0.12;
    public static final double LEAP_MAX_SPEED = 0.92;
    public static final double AIR_RETENTION = 0.988;

    private IceSkates() {}

    public record Result(
            double vx,
            double vy,
            double vz,
            boolean hockeyStop,
            boolean powerCarve,
            boolean leaped,
            boolean snowCoasting,
            double carveDegrees
    ) {}

    public static boolean isWearing(LivingEntity entity) {
        return ModConfig.get().wearableEffectsEnabled && WearableQuery.wears(entity, ModWearables.ICE_SKATES);
    }

    /** True when standing on any ice block (including thin ice, or 1–2 thin snow layers dusted over ice). */
    public static boolean isOnIce(Level level, Entity entity) {
        BlockPos onPos = entity.getOnPos();
        BlockState onState = level.getBlockState(onPos);
        if (WearableEffects.isIce(onState)) return true;
        if (onState.getBlock() instanceof SnowLayerBlock && onState.getValue(SnowLayerBlock.LAYERS) <= 2) {
            return WearableEffects.isIce(level.getBlockState(onPos.below()));
        }
        BlockState feet = level.getBlockState(entity.blockPosition());
        if (feet.getBlock() instanceof SnowLayerBlock && feet.getValue(SnowLayerBlock.LAYERS) <= 2) {
            return WearableEffects.isIce(level.getBlockState(entity.blockPosition().below()));
        }
        return false;
    }

    public static boolean isOnBlueIce(Level level, Entity entity) {
        BlockPos onPos = entity.getOnPos();
        BlockState onState = level.getBlockState(onPos);
        if (onState.is(Blocks.BLUE_ICE)) return true;
        if (onState.getBlock() instanceof SnowLayerBlock && onState.getValue(SnowLayerBlock.LAYERS) <= 2) {
            return level.getBlockState(onPos.below()).is(Blocks.BLUE_ICE);
        }
        return false;
    }

    /** True when standing on snow (used for smooth snow-edge coasting after gliding off ice and leaving skate tracks). */
    public static boolean isOnSnow(Level level, Entity entity) {
        BlockState feet = level.getBlockState(entity.blockPosition());
        BlockState below = level.getBlockState(entity.getOnPos());
        return feet.is(BlockTags.SNOW) || below.is(BlockTags.SNOW);
    }

    /** Returns true when a horizontal collision on ice was merely a minor step (not an actual wall stop). */
    public static boolean isRealWallCollision(boolean horizontalCollision, double actualHorizDist, double intendedHorizDist) {
        if (!horizontalCollision) return false;
        if (intendedHorizDist <= 0.05) return true;
        return actualHorizDist < intendedHorizDist * 0.40;
    }

    /** Computes sustained sprint intent so minor 1–2 layer snow edges on lakes never break a skater's sprint. */
    public static boolean resolveSprintState(boolean wasSkateSprinting, boolean currentlySprinting, boolean sprintKeyDown,
                                             float fwdInput, boolean sneaking, boolean usingItem, boolean canHungerSprint) {
        if (!canHungerSprint || sneaking || usingItem || fwdInput <= 0.05f) {
            return false;
        }
        return currentlySprinting || sprintKeyDown || wasSkateSprinting;
    }

    /** Compatibility overload without snow-coasting flag. */
    public static Result step(double vx, double vy, double vz, float playerYaw,
                              float forwardInput, float strafeInput,
                              boolean sprinting, boolean sneaking, boolean jumping,
                              boolean onGround, boolean onIce, boolean onBlueIce, boolean airborneLeap) {
        return step(vx, vy, vz, playerYaw, forwardInput, strafeInput, sprinting, sneaking, jumping,
                onGround, onIce, onBlueIce, false, airborneLeap);
    }

    /**
     * Advances one tick of ice skating velocity. Pure math, no world access.
     */
    public static Result step(double vx, double vy, double vz, float playerYaw,
                              float forwardInput, float strafeInput,
                              boolean sprinting, boolean sneaking, boolean jumping,
                              boolean onGround, boolean onIce, boolean onBlueIce, boolean onSnow,
                              boolean airborneLeap) {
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

        // Mid-air carry from a Skating Leap: keeps smooth horizontal momentum over cracks/gaps.
        if (!onGround) {
            if (!airborneLeap) return new Result(vx, vy, vz, false, false, false, false, 0.0);
            double nvx = vx * AIR_RETENTION;
            double nvz = vz * AIR_RETENTION;
            if (hasInput) {
                nvx += wishX * 0.014;
                nvz += wishZ * 0.014;
                double ns = Math.hypot(nvx, nvz);
                if (ns > LEAP_MAX_SPEED) {
                    nvx *= LEAP_MAX_SPEED / ns;
                    nvz *= LEAP_MAX_SPEED / ns;
                }
            }
            return new Result(nvx, vy, nvz, false, false, false, false, 0.0);
        }

        // Gliding off an ice lake onto snow: smoothly coast out your remaining momentum instead of snapping dead!
        if (!onIce) {
            if (onSnow && speed > 0.24) {
                double nextSpeed = speed * SNOW_COAST_RETENTION;
                double dirX = vx / speed, dirZ = vz / speed;
                if (hasInput) {
                    dirX = dirX * 0.78 + wishX * 0.22;
                    dirZ = dirZ * 0.78 + wishZ * 0.22;
                    double dl = Math.hypot(dirX, dirZ);
                    if (dl > 1e-6) {
                        dirX /= dl;
                        dirZ /= dl;
                    }
                }
                return new Result(dirX * nextSpeed, vy, dirZ * nextSpeed, false, false, false, true, 0.0);
            }
            return new Result(vx, vy, vz, false, false, false, false, 0.0);
        }

        // Graceful Skating Leap when jumping while gliding on ice!
        if (jumping && speed >= LEAP_MIN_SPEED) {
            double dirX = speed > 1e-6 ? vx / speed : wishX;
            double dirZ = speed > 1e-6 ? vz / speed : wishZ;
            if (hasInput) {
                dirX = dirX * 0.65 + wishX * 0.35;
                dirZ = dirZ * 0.65 + wishZ * 0.35;
                double dl = Math.hypot(dirX, dirZ);
                if (dl > 1e-6) {
                    dirX /= dl;
                    dirZ /= dl;
                }
            }
            double leapSpeed = Math.min(LEAP_MAX_SPEED, speed + LEAP_BOOST);
            return new Result(dirX * leapSpeed, Math.max(vy, LEAP_VY), dirZ * leapSpeed, false, false, true, false, 0.0);
        }

        // Sneak on ice while moving: Power-Carve if strafing/turning, Hockey Stop if braking straight!
        if (sneaking && speed > 0.10) {
            if (Math.abs(strafeInput) > 0.05f && hasInput) {
                double curX = vx / speed, curZ = vz / speed;
                double carveDeg = angleBetweenDeg(curX, curZ, wishX, wishZ);
                double bx = curX + (wishX - curX) * POWER_CARVE_ALIGNMENT;
                double bz = curZ + (wishZ - curZ) * POWER_CARVE_ALIGNMENT;
                double bl = Math.hypot(bx, bz);
                if (bl > 1e-6) {
                    bx /= bl;
                    bz /= bl;
                }
                double nextSpeed = speed * 0.945;
                return new Result(bx * nextSpeed, vy, bz * nextSpeed, false, true, false, false, Math.max(carveDeg, 25.0));
            }
            double stopSpeed = speed * HOCKEY_STOP_RETENTION;
            if (stopSpeed < 0.02) return new Result(0, vy, 0, true, false, false, false, 0.0);
            return new Result(vx * HOCKEY_STOP_RETENTION, vy, vz * HOCKEY_STOP_RETENTION, true, false, false, false, 0.0);
        }

        // Active stride with razor-sharp edge carving & smooth momentum build (+ carve-pumping bonus when weaving!).
        if (hasInput) {
            double maxSpeed = onBlueIce ? BLUE_ICE_MAX_SPEED : (sprinting ? SPRINT_MAX_SPEED : NORMAL_MAX_SPEED);
            double accel = sprinting ? 0.052 : 0.036;
            if (onBlueIce) accel *= 1.15;

            double dirX, dirZ;
            double carveDeg = 0.0;
            if (speed > 0.04) {
                double curX = vx / speed, curZ = vz / speed;
                carveDeg = angleBetweenDeg(curX, curZ, wishX, wishZ);
                if (carveDeg >= 10.0 && carveDeg <= 45.0 && speed > 0.35) {
                    maxSpeed += CARVE_PUMP_BONUS;
                }
                double align = carveDeg > 100.0 ? 0.58 : CARVE_ALIGNMENT;
                dirX = curX + (wishX - curX) * align;
                dirZ = curZ + (wishZ - curZ) * align;
                double dl = Math.hypot(dirX, dirZ);
                if (dl > 1e-6) {
                    dirX /= dl;
                    dirZ /= dl;
                } else {
                    dirX = wishX;
                    dirZ = wishZ;
                }
            } else {
                dirX = wishX;
                dirZ = wishZ;
            }

            double nextSpeed;
            if (carveDeg > 120.0 && speed > 0.25) {
                nextSpeed = speed * 0.86;
            } else if (speed < maxSpeed) {
                nextSpeed = Math.min(maxSpeed, speed + accel);
            } else {
                nextSpeed = speed * 0.992;
            }
            return new Result(dirX * nextSpeed, vy, dirZ * nextSpeed, false, false, false, false, carveDeg);
        }

        // Silky free glide when keys are released.
        double glideSpeed = speed * GLIDE_RETENTION;
        if (glideSpeed < 0.012) return new Result(0, vy, 0, false, false, false, false, 0.0);
        return new Result(vx * GLIDE_RETENTION, vy, vz * GLIDE_RETENTION, false, false, false, false, 0.0);
    }

    private static double angleBetweenDeg(double ax, double az, double bx, double bz) {
        double dot = Math.max(-1.0, Math.min(1.0, ax * bx + az * bz));
        return Math.toDegrees(Math.acos(dot));
    }
}

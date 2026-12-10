package com.christmassurvival.vehicle;

import static com.christmassurvival.vehicle.SledTuning.*;

/**
 * One tick of sled/sleigh motion. Pure maths, no world access: the entity samples the {@link Ground}, calls
 * {@link #step}, moves by the resulting velocity and writes the real vertical movement and ground contact back.
 *
 * <p>Supports hybrid mouse + A/D steering, turn-in-place, smooth reverse on S, controlled Minecraft snow-drifting
 * with anti-spinout stability and carve-exit boost on the sled, heavy snow tail-sweep on the sleigh, Space hopping
 * with coyote-time and downhill crest bonus, aero tuck on Left Shift, and glancing wall deflection.
 */
public final class SledPhysics {
    private SledPhysics() {}

    /** Result of a horizontal wall/tree collision: glancing slide or blunt bump/crash. */
    public record WallHit(double vx, double vz, float yawDelta, boolean deflected, boolean crashed, double lostSpeed) {}

    /**
     * Advances {@code s} by one tick using default sled tuning and keyboard-only controls.
     */
    public static void step(SledState s, Ground g, SledControls c, boolean selfPushAllowed, double fx, double fy, double fz) {
        step(VehicleTuning.SLED, s, g, c, 0f, selfPushAllowed, false, fx, fy, fz);
    }

    /** Advances {@code s} by one tick with a vehicle's tuning and keyboard-only controls. */
    public static void step(VehicleTuning t, SledState s, Ground g, SledControls c, boolean selfPushAllowed, double fx, double fy, double fz) {
        step(t, s, g, c, 0f, selfPushAllowed, false, fx, fy, fz);
    }

    /**
     * Full physics step with hybrid mouse steer bias ({@code mouseSteer} in [-1, 1]) and team presence.
     */
    public static void step(VehicleTuning t, SledState s, Ground g, SledControls c, float mouseSteer,
                            boolean selfPushAllowed, boolean hasTeam, double fx, double fy, double fz) {
        double speed0 = s.horizontalSpeed();
        if (s.pushCooldown > 0) s.pushCooldown--;
        if (s.jumpCooldown > 0) s.jumpCooldown--;
        if (s.driftBoostTicks > 0) s.driftBoostTicks--;
        s.driftChargedCue = false;
        s.driftBoostJustFired = false;
        s.justJumped = false;

        if (s.onGround) {
            s.coyoteTicks = 3;
        } else if (s.coyoteTicks > 0) {
            s.coyoteTicks--;
        }

        // Combined steering input: explicit A/D always wins; otherwise gentle weighted mouse guidance.
        float steerInput = c.steer() != 0
                ? (float) c.steer()
                : (float) Math.max(-1.0, Math.min(1.0, mouseSteer)) * 0.85f;

        // Hop / crest launch / team hurdle (also allowed within coyote-time right off a crest).
        boolean canHop = selfPushAllowed || hasTeam;
        if (c.jump() && canHop && s.jumpCooldown == 0 && (s.onGround || s.coyoteTicks > 0)) {
            double yawRadJump = Math.toRadians(s.yaw);
            double jFwdX = -Math.sin(yawRadJump), jFwdZ = Math.cos(yawRadJump);
            double fwdSpeed = s.vx * jFwdX + s.vz * jFwdZ;
            boolean crestBonus = t.driftCapable() && g.pitch() > Math.toRadians(8) && speed0 > 0.5;
            s.vy = t.hopVelocity() + (crestBonus ? CREST_HOP_BONUS : 0.0);
            if (fwdSpeed > 0.05) {
                s.vx += jFwdX * 0.035;
                s.vz += jFwdZ * 0.035;
            }
            s.onGround = false;
            s.coyoteTicks = 0;
            s.jumpCooldown = t.hopCooldown();
            s.justJumped = true;
            // Air step for the rest of this tick
            s.yaw += steerInput * yawRate(t, speed0) * 0.30f;
            addForceAndCap(s, fx, fy, fz);
            return;
        }

        if (!s.onGround) {
            s.yaw += steerInput * yawRate(t, speed0) * 0.30f;
            s.vy -= AIR_GRAVITY;
            double dragMult = s.driftBoostTicks > 0 || (selfPushAllowed && c.boost()) ? TUCK_DRAG_MULT : 1.0;
            scaleHorizontal(s, speed0 > 0 ? Math.max(0, speed0 - DRAG * dragMult * speed0 * speed0) / speed0 : 0);
            s.slipAngle *= 0.85f;
            addForceAndCap(s, fx, fy, fz);
            return;
        }

        // Steering on ground (works smoothly even at rest; Space handbrake adds crisp drift turn-in authority).
        boolean spaceDriftTurnIn = t.driftCapable() && isSnowOrIce(g.surface()) && c.brake() && speed0 >= DRIFT_MIN_SPEED;
        s.yaw += steerInput * yawRate(t, speed0) * (spaceDriftTurnIn ? 1.18f : 1.0f);
        double yawRad = Math.toRadians(s.yaw);
        double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);
        double rightX = -Math.cos(yawRad), rightZ = -Math.sin(yawRad);
        double forwardSpeed0 = s.vx * fwdX + s.vz * fwdZ;
        boolean movingBackward = forwardSpeed0 < -1e-4;

        boolean snowyOrIcy = isSnowOrIce(g.surface());
        double baseGrip = Math.min(1.0, g.surface().grip() * t.gripScale());
        boolean activelyDrifting = false;
        double speed = speed0;

        if (speed0 > 1e-9) {
            double velYaw = Math.toDegrees(Math.atan2(-s.vx, s.vz));
            double slip = wrapDegrees(s.yaw - velYaw);
            if (Math.abs(slip) > 90) slip = wrapDegrees(slip - 180);
            s.slipAngle = speed0 > 0.05 ? (float) slip : 0f;

            double effectiveGrip = baseGrip;
            double scrubCoeff = SCRUB;

            if (t.driftCapable()) {
                boolean wantsDrift = snowyOrIcy && !movingBackward && speed0 >= DRIFT_MIN_SPEED
                        && (c.steer() != 0 || (c.brake() && (Math.abs(slip) >= 4.0 || Math.abs(mouseSteer) > 0.15f)));
                if (wantsDrift) {
                    activelyDrifting = true;
                    if (s.driftDir == 0 && Math.abs(slip) >= 4.0) {
                        s.driftDir = slip > 0 ? 1 : -1;
                    }
                    double gripMult = c.brake() ? 0.16 : 0.34;
                    effectiveGrip = baseGrip * gripMult;
                    // Anti-spinout stability: smoothly stiffen lateral grip past 42 deg so it holds wide arcs cleanly.
                    double absSlip = Math.abs(slip);
                    if (absSlip > 42.0) {
                        double clampT = Math.min(1.0, (absSlip - 42.0) / (DRIFT_MAX_SLIP - 42.0));
                        effectiveGrip = effectiveGrip + (0.78 - effectiveGrip) * clampT;
                    }
                    scrubCoeff = DRIFT_SCRUB;

                    if (absSlip >= 10.0) {
                        float prevCharge = s.driftCharge;
                        float chargeGain = DRIFT_CHARGE_RATE
                                * (c.brake() ? 1.40f : 1.0f)
                                * (float) Math.min(1.4, absSlip / 22.0);
                        s.driftCharge = Math.min(1.0f, s.driftCharge + chargeGain);
                        if (prevCharge < DRIFT_BOOST_THRESHOLD && s.driftCharge >= DRIFT_BOOST_THRESHOLD) {
                            s.driftChargedCue = true;
                        }
                    }
                } else {
                    // Straightening out after a clean charged drift: runners bite in and launch forward!
                    if (s.driftCharge >= DRIFT_BOOST_THRESHOLD && !movingBackward && speed0 >= 0.18
                            && (!c.brake() && (c.steer() == 0 || Math.abs(slip) < 12.0))) {
                        double boost = DRIFT_BOOST_BASE + DRIFT_BOOST_SCALE * s.driftCharge;
                        s.vx += fwdX * boost;
                        s.vz += fwdZ * boost;
                        speed0 = s.horizontalSpeed();
                        speed = speed0;
                        s.driftBoostTicks = DRIFT_BOOST_TICKS;
                        s.driftBoostJustFired = true;
                        s.driftCharge = 0f;
                        s.driftDir = 0;
                    } else if (Math.abs(slip) < 8.0 || speed0 < 0.18 || !snowyOrIcy) {
                        s.driftCharge = Math.max(0f, s.driftCharge - 0.06f);
                        if (s.driftCharge <= 0f) s.driftDir = 0;
                    }
                }
            } else {
                // Horse sleigh: planted on normal turns; heavy controlled tail-sweep when Space-drifting at speed.
                if (snowyOrIcy && !movingBackward && speed0 >= 0.40 && c.brake() && (c.steer() != 0 || Math.abs(slip) >= 6.0)) {
                    effectiveGrip = Math.abs(slip) > 26.0 ? baseGrip : baseGrip * 0.35;
                    scrubCoeff = DRIFT_SCRUB * 2.0;
                    activelyDrifting = true;
                }
                s.driftCharge = 0f;
                s.driftDir = 0;
            }

            double turn = Math.toRadians(slip * effectiveGrip);
            double cos = Math.cos(turn), sin = Math.sin(turn);
            double nx = s.vx * cos - s.vz * sin;
            double nz = s.vx * sin + s.vz * cos;
            s.vx = nx;
            s.vz = nz;
            double remainingSlip = Math.toRadians(slip - slip * effectiveGrip);
            speed = speed0 * (1 - scrubCoeff * Math.abs(Math.sin(remainingSlip)));
        } else {
            s.slipAngle = 0f;
            s.driftCharge = 0f;
            s.driftDir = 0;
        }

        // Friction, braking (S = gentle slow, Space = smooth snow-plow handbrake or low-loss drift kick), and drag.
        double brakeMu = 0.0;
        if (c.brake()) {
            brakeMu += activelyDrifting ? DRIFT_KICK_MU : HANDBRAKE_MU;
        }
        if (c.back() && forwardSpeed0 > 0.02) {
            brakeMu += BRAKE_MU;
        }
        double dragMult = ((selfPushAllowed && c.boost() && speed0 > 0.5) || s.driftBoostTicks > 0) ? TUCK_DRAG_MULT : 1.0;
        double mu = g.surface().mu() + brakeMu;
        double loss = mu * speed0 + g.surface().c() + DRAG * dragMult * speed0 * speed0;
        double newSpeed = Math.max(0, speed - loss);
        scaleHorizontal(s, speed0 > 1e-9 ? newSpeed / speed0 : 0);

        // Gravity along the slope (heading) and across it (side-slip, taken out by grip next tick).
        double pitch = g.pitch();
        double along = SLOPE_GRAVITY * Math.sin(pitch);
        double across = SLOPE_GRAVITY * Math.sin(g.roll());
        s.vx += fwdX * along + rightX * across;
        s.vz += fwdZ * along + rightZ * across;

        // Self-push on solo sled (W = brisk jog; Left Shift + W = punchier kicks; weakens on steep uphill).
        if (selfPushAllowed && c.forward() && s.pushCooldown == 0) {
            double maxPush = c.boost() ? BOOST_PUSH_MAX_SPEED : PUSH_MAX_SPEED;
            if (speed0 < maxPush) {
                double slopeFactor = pitch < 0 ? Math.max(0.15, 1.0 + pitch / Math.toRadians(20)) : 1.0;
                double impulse = (c.boost() ? BOOST_PUSH_IMPULSE : PUSH_IMPULSE) * slopeFactor;
                s.vx += fwdX * impulse;
                s.vz += fwdZ * impulse;
                s.pushCooldown = c.boost() ? BOOST_PUSH_PERIOD : PUSH_PERIOD;
            }
        }

        // Smooth reverse when S is held while slow or stopped (never fights braking from high speed).
        double forwardSpeedAfter = s.vx * fwdX + s.vz * fwdZ;
        if ((selfPushAllowed || hasTeam) && c.back() && !c.forward() && !c.brake() && forwardSpeed0 <= 0.05) {
            double targetRev = -t.reverseSpeed();
            if (forwardSpeedAfter > targetRev) {
                double revNeed = Math.min(0.05, forwardSpeedAfter - targetRev);
                double surfaceAssist = g.surface().c() + g.surface().mu() * Math.abs(forwardSpeedAfter);
                double revAccel = revNeed + Math.min(0.04, surfaceAssist);
                s.vx -= fwdX * revAccel;
                s.vz -= fwdZ * revAccel;
                // Cap reverse speed cleanly
                double fwdNow = s.vx * fwdX + s.vz * fwdZ;
                if (fwdNow < targetRev) {
                    double excess = targetRev - fwdNow;
                    s.vx += fwdX * excess;
                    s.vz += fwdZ * excess;
                }
            }
        }

        // Vertical: hug the slope unless following it would need more than free fall (a lip: take off).
        double forwardSpeed = s.vx * fwdX + s.vz * fwdZ;
        double vyHug = Math.abs(pitch) > MAX_HUG_PITCH ? Double.NEGATIVE_INFINITY : -forwardSpeed * Math.tan(pitch);
        if (vyHug < s.vy - AIR_GRAVITY) {
            s.vy -= AIR_GRAVITY;
        } else {
            s.vy = vyHug - 0.02;
        }
        addForceAndCap(s, fx, fy, fz);
    }

    public static boolean isSnowOrIce(Surface surface) {
        return surface.isSnowy() || surface == Surface.ICE || surface == Surface.BLUE_ICE;
    }

    /** Turn rate in degrees per tick for the sled: responsive at all speeds, wide enough to feel weighted. */
    public static float yawRate(double speed) {
        return yawRate(VehicleTuning.SLED, speed);
    }

    /** Turn rate in degrees per tick for a given vehicle tuning. */
    public static float yawRate(VehicleTuning t, double speed) {
        return (float) Math.max(t.minYawRate(), t.maxYawRate() / (1.0 + 1.5 * speed));
    }

    /**
     * Resolves a horizontal collision with a block: shallow grazing hits slide along the open axis and gently
     * deflect yaw past the obstacle; blunt hits check {@link VehicleTuning#canCrashEject()} and {@link #isCrash}.
     */
    public static WallHit deflect(VehicleTuning t, double ix, double iz, double mx, double mz,
                                  double vx, double vz, float yaw) {
        double intendedSpeed = Math.hypot(ix, iz);
        double movedSpeed = Math.hypot(mx, mz);
        boolean blockedX = Math.abs(mx - ix) > 1e-4;
        boolean blockedZ = Math.abs(mz - iz) > 1e-4;

        // Glancing collision on one axis: slide past trees/walls while preserving most momentum.
        if ((blockedX ^ blockedZ) && intendedSpeed > 1e-4 && movedSpeed >= intendedSpeed * 0.45) {
            double nvx = blockedX ? 0.0 : vx * 0.85;
            double nvz = blockedZ ? 0.0 : vz * 0.85;
            float yawDelta = 0f;
            if (Math.hypot(nvx, nvz) > 0.05) {
                double slideYaw = Math.toDegrees(Math.atan2(-nvx, nvz));
                double diff = wrapDegrees(slideYaw - yaw);
                if (Math.abs(diff) <= 90.0) {
                    yawDelta = (float) Math.max(-12.0, Math.min(12.0, diff * 0.35));
                }
            }
            return new WallHit(nvx, nvz, yawDelta, true, false, Math.max(0.0, intendedSpeed - movedSpeed));
        }

        double lost = Math.max(0.0, intendedSpeed - movedSpeed);
        boolean crashed = t.canCrashEject() && isCrash(lost);
        double nvx = (crashed || blockedX) ? 0.0 : vx * 0.5;
        double nvz = (crashed || blockedZ) ? 0.0 : vz * 0.5;
        return new WallHit(nvx, nvz, 0f, false, crashed, lost);
    }

    public static boolean isCrash(double lostSpeed) {
        return lostSpeed > CRASH_THRESHOLD;
    }

    public static float crashDamage(double lostSpeed) {
        return isCrash(lostSpeed) ? (float) ((lostSpeed - CRASH_THRESHOLD) * CRASH_DAMAGE_PER_SPEED) : 0f;
    }

    /**
     * A driver's client reports how much speed a crash killed; the server believes at most what it saw the sled
     * moving (plus a little slack), never a negative loss.
     */
    public static double clampReportedLoss(double reported, double observedSpeed) {
        return Math.max(0, Math.min(reported, observedSpeed + 0.1));
    }

    /** Share of the fall distance riders take on landing: the sled absorbs half, snow half again. */
    public static float landingDamageScale(Surface surface) {
        return surface.isSnowy() ? 0.25f : 0.5f;
    }

    /**
     * Height the sled rests at, given the support under its centre and under its runner ends.
     */
    public static double supportHeight(double centre, double front, double rear) {
        return supportHeight(centre, front, rear, STEP_UP);
    }

    /** As above, for a vehicle whose runner ends may differ by up to {@code stepUp} blocks. */
    public static double supportHeight(double centre, double front, double rear, double stepUp) {
        if (Math.abs(front - rear) > stepUp) return centre;
        return Math.max(centre, (front + rear) / 2);
    }

    /**
     * Whether a vehicle at height {@code y} rests on the ground between centre support and bridged runner height.
     */
    public static boolean isGroundedOnSupport(double y, double centreSupport, double bridgeHeight, double gap) {
        return y >= Math.min(centreSupport, bridgeHeight) - gap && y <= Math.max(centreSupport, bridgeHeight) + gap;
    }

    /** Downward speed (blocks/tick) a landing must come in at to thump, puff snow and shake the bells. */
    public static final double LANDING_SPEED = 0.25;

    /** Whether the sled just landed from an airborne drop. */
    public static boolean isLanding(boolean wasGrounded, boolean grounded, double previousDy) {
        return !wasGrounded && grounded && previousDy < -LANDING_SPEED;
    }

    /** Fraction of speed kept after riding up a step of {@code stepHeight} blocks. */
    public static double bumpLoss(double stepHeight) {
        return bumpLoss(stepHeight, STEP_UP);
    }

    /** As above, for a vehicle whose largest step is {@code maxStep} blocks. */
    public static double bumpLoss(double stepHeight, double maxStep) {
        double t = Math.max(0, Math.min(1, stepHeight / maxStep));
        return 1 - BUMP_LOSS_AT_MAX_STEP * t;
    }

    private static void addForceAndCap(SledState s, double fx, double fy, double fz) {
        s.vx += fx;
        s.vy += fy;
        s.vz += fz;
        double h = s.horizontalSpeed();
        if (h > SPEED_CAP) scaleHorizontal(s, SPEED_CAP / h);
    }

    private static void scaleHorizontal(SledState s, double k) {
        s.vx *= k;
        s.vz *= k;
    }

    static double wrapDegrees(double d) {
        d %= 360;
        if (d >= 180) d -= 360;
        if (d < -180) d += 360;
        return d;
    }
}

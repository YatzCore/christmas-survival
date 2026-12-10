package com.christmassurvival.vehicle;

/**
 * Pure 3D flight + ground physics for Santa's Flying Sleigh ("Effortless Sky Cruiser"):
 * - On the ground: glides smoothly on snow/ice/ground with reverse and turn-in-place.
 * - Space (c.brake()): seamless takeoff (vertical rooftop lift or runway climb) and climb in flight.
 * - Left Ctrl (c.jump()): smooth controlled descent and feather landing.
 * - W / S: forward cruise (~22 b/s) / slow & reverse; releasing keys smoothly hovers in mid-air.
 * - Left Shift (c.boost()): Starlight Turbo (~36 b/s) with faster climb/descend response.
 * - Mouse + A/D: weighted hybrid steering with graceful flight banking roll.
 */
public final class SantaSleighPhysics {
    public static final double CRUISE_SPEED = 1.10;          // ~22 b/s
    public static final double TURBO_SPEED = 1.80;           // ~36 b/s
    public static final double GROUND_SPEED = 0.85;          // ~17 b/s on ground
    public static final double GROUND_TURBO_SPEED = 1.35;    // ~27 b/s runway sprint
    public static final double REVERSE_SPEED = 0.24;
    public static final double CLIMB_SPEED = 0.38;
    public static final double TURBO_CLIMB_SPEED = 0.48;
    public static final double DESCEND_SPEED = 0.36;
    public static final double TURBO_DESCEND_SPEED = 0.46;
    public static final double HORIZ_ACCEL = 0.068;
    public static final double TURBO_ACCEL = 0.115;
    public static final double HOVER_DAMP = 0.90;
    public static final double VERT_ACCEL = 0.065;
    public static final double VERT_HOVER_DAMP = 0.78;
    public static final float MAX_BANK_RAD = 0.45f;          // ~26 deg banking into turns
    public static final float MAX_FLIGHT_PITCH_RAD = 0.38f;  // ~22 deg nose-up/down

    private SantaSleighPhysics() {}

    /**
     * Advances {@code s} by one tick.
     *
     * @param hasDriver whether a player is piloting (driverless sleigh settles gently downward onto ground)
     */
    public static void step(SledState s, Ground g, SledControls c, float mouseSteer, boolean hasDriver) {
        VehicleTuning t = VehicleTuning.SANTA_SLEIGH;
        double speed0 = s.horizontalSpeed();

        // Driverless sleigh: gracefully coasts to a stop and floats gently down to the ground
        if (!hasDriver) {
            s.vx *= 0.86;
            s.vz *= 0.86;
            if (Math.hypot(s.vx, s.vz) < 0.008) {
                s.vx = 0;
                s.vz = 0;
            }
            if (!s.onGround) {
                s.vy = Math.max(-0.14, s.vy - 0.025);
            } else {
                s.vy = -0.02;
            }
            s.slipAngle = 0f;
            return;
        }

        // Hybrid steering: explicit A/D or smooth weighted mouse guidance
        float steerInput = c.steer() != 0
                ? (float) c.steer()
                : (float) Math.max(-1.0, Math.min(1.0, mouseSteer)) * 0.85f;
        float turnRate = SledPhysics.yawRate(t, speed0);
        s.yaw += steerInput * turnRate;

        double yawRad = Math.toRadians(s.yaw);
        double fwdX = -Math.sin(yawRad), fwdZ = Math.cos(yawRad);

        boolean climbing = c.brake();   // Space = Takeoff / Climb
        boolean descending = c.jump();  // Left Ctrl = Descend / Land
        boolean turbo = c.boost();      // Left Shift = Starlight Turbo

        // Takeoff from ground (works vertically off a rooftop OR mid-runway sprint!)
        if (s.onGround && climbing && !descending) {
            s.onGround = false;
            s.vy = Math.max(s.vy, 0.22);
        }

        if (!s.onGround) {
            // --- 3D Sky Cruiser Flight ---
            // Gently align existing velocity toward the new heading for silky banked arcs
            if (speed0 > 1e-4) {
                double velYaw = Math.toDegrees(Math.atan2(-s.vx, s.vz));
                double slip = SledPhysics.wrapDegrees(s.yaw - velYaw);
                if (Math.abs(slip) > 90) slip = SledPhysics.wrapDegrees(slip - 180);
                s.slipAngle = (float) slip;
                double turn = Math.toRadians(slip * 0.24);
                double cos = Math.cos(turn), sin = Math.sin(turn);
                double nx = s.vx * cos - s.vz * sin;
                double nz = s.vx * sin + s.vz * cos;
                s.vx = nx;
                s.vz = nz;
            } else {
                s.slipAngle = 0f;
            }

            double fwdSpeed = s.vx * fwdX + s.vz * fwdZ;
            if (c.forward()) {
                double target = turbo ? TURBO_SPEED : CRUISE_SPEED;
                double accel = turbo ? TURBO_ACCEL : HORIZ_ACCEL;
                if (fwdSpeed < target) {
                    double add = Math.min(accel, target - fwdSpeed);
                    s.vx += fwdX * add;
                    s.vz += fwdZ * add;
                } else if (fwdSpeed > target) {
                    double trim = Math.min(0.06, fwdSpeed - target);
                    s.vx -= fwdX * trim;
                    s.vz -= fwdZ * trim;
                }
            } else if (c.back()) {
                if (fwdSpeed > 0.05) {
                    s.vx *= 0.85;
                    s.vz *= 0.85;
                } else if (fwdSpeed > -REVERSE_SPEED) {
                    double add = Math.min(0.05, fwdSpeed + REVERSE_SPEED);
                    s.vx -= fwdX * add;
                    s.vz -= fwdZ * add;
                }
            } else {
                // Smooth effortless mid-air hover!
                s.vx *= HOVER_DAMP;
                s.vz *= HOVER_DAMP;
                if (Math.hypot(s.vx, s.vz) < 0.008) {
                    s.vx = 0;
                    s.vz = 0;
                }
            }

            // Vertical flight control
            if (climbing && !descending) {
                double targetVy = turbo ? TURBO_CLIMB_SPEED : CLIMB_SPEED;
                s.vy = Math.min(targetVy, s.vy + VERT_ACCEL);
            } else if (descending && !climbing) {
                double targetVy = -(turbo ? TURBO_DESCEND_SPEED : DESCEND_SPEED);
                s.vy = Math.max(targetVy, s.vy - VERT_ACCEL);
            } else {
                s.vy *= VERT_HOVER_DAMP;
                if (Math.abs(s.vy) < 0.006) s.vy = 0;
            }
        } else {
            // --- Grounded Royal Sleigh Cruising ---
            if (speed0 > 1e-4) {
                double velYaw = Math.toDegrees(Math.atan2(-s.vx, s.vz));
                double slip = SledPhysics.wrapDegrees(s.yaw - velYaw);
                if (Math.abs(slip) > 90) slip = SledPhysics.wrapDegrees(slip - 180);
                s.slipAngle = (float) slip;
                double grip = Math.min(1.0, g.surface().grip() * t.gripScale());
                double turn = Math.toRadians(slip * grip);
                double cos = Math.cos(turn), sin = Math.sin(turn);
                double nx = s.vx * cos - s.vz * sin;
                double nz = s.vx * sin + s.vz * cos;
                s.vx = nx;
                s.vz = nz;
            } else {
                s.slipAngle = 0f;
            }

            double fwdSpeed = s.vx * fwdX + s.vz * fwdZ;
            if (c.forward()) {
                double target = turbo ? GROUND_TURBO_SPEED : GROUND_SPEED;
                double accel = turbo ? 0.095 : 0.06;
                if (fwdSpeed < target) {
                    double add = Math.min(accel, target - fwdSpeed);
                    s.vx += fwdX * add;
                    s.vz += fwdZ * add;
                } else if (fwdSpeed > target) {
                    double trim = Math.min(0.06, fwdSpeed - target);
                    s.vx -= fwdX * trim;
                    s.vz -= fwdZ * trim;
                }
            } else if (c.back()) {
                if (fwdSpeed > 0.05) {
                    s.vx *= 0.84;
                    s.vz *= 0.84;
                } else if (fwdSpeed > -REVERSE_SPEED) {
                    double add = Math.min(0.05, fwdSpeed + REVERSE_SPEED);
                    s.vx -= fwdX * add;
                    s.vz -= fwdZ * add;
                }
            } else {
                double damp = SledPhysics.isSnowOrIce(g.surface()) ? 0.94 : 0.84;
                s.vx *= damp;
                s.vz *= damp;
                if (Math.hypot(s.vx, s.vz) < 0.008) {
                    s.vx = 0;
                    s.vz = 0;
                }
            }

            // Hug slopes on the ground cleanly
            double pitch = g.pitch();
            double fwdNow = s.vx * fwdX + s.vz * fwdZ;
            double vyHug = Math.abs(pitch) > SledTuning.MAX_HUG_PITCH ? -0.08 : -fwdNow * Math.tan(pitch);
            s.vy = Math.min(vyHug - 0.02, 0.25);
        }

        // Cap total horizontal speed cleanly
        double h = s.horizontalSpeed();
        if (h > TURBO_SPEED) {
            s.vx *= TURBO_SPEED / h;
            s.vz *= TURBO_SPEED / h;
        }
    }

    /**
     * Computes target flight pitch (radians, positive = nose down) from vertical and horizontal motion.
     */
    public static float targetFlightPitch(double horizontalSpeed, double vy) {
        double denom = Math.max(0.45, horizontalSpeed);
        double raw = Math.atan2(-vy, denom) * 0.65;
        return (float) Math.max(-MAX_FLIGHT_PITCH_RAD, Math.min(MAX_FLIGHT_PITCH_RAD, raw));
    }

    /**
     * Computes target flight banking roll (radians) from yaw turn rate (deg/tick) and speed.
     */
    public static float targetBankRoll(float yawDeltaDeg, double horizontalSpeed) {
        double speedWeight = 0.35 + 0.65 * Math.min(1.0, horizontalSpeed / CRUISE_SPEED);
        double raw = -(yawDeltaDeg / 5.0) * MAX_BANK_RAD * speedWeight;
        return (float) Math.max(-MAX_BANK_RAD, Math.min(MAX_BANK_RAD, raw));
    }

    /**
     * Local-space 3D position and orientation of reindeer {@code index} (0..4) in the Royal 5-Reindeer V-Team:
     * 0 = rear-left, 1 = rear-right, 2 = mid-left, 3 = mid-right, 4 = Rudolph (front point).
     * Returns {x, y, z, yawOffsetDeg, pitchRad, scale} in sleigh-local coordinates (+z forward, +y up).
     */
    public static float[] reindeerTransform(int index, float turnArcDeg, float flightPitchRad, float summonProgress) {
        int row = index / 2; // 0 = rear pair, 1 = mid pair, 2 = Rudolph
        float baseZ = switch (row) {
            case 0 -> 3.35f;
            case 1 -> 5.65f;
            default -> 7.95f;
        };
        float baseX = switch (index) {
            case 0 -> 0.88f;
            case 1 -> -0.88f;
            case 2 -> 0.88f;
            case 3 -> -0.88f;
            default -> 0.0f; // Rudolph at the point!
        };

        // Staggered stardust summon from rear pair -> mid pair -> Rudolph
        float stagger = row * 0.18f;
        float localSummon = Math.max(0f, Math.min(1f, (summonProgress - stagger) / (1f - stagger)));
        // Smooth ease-out with slight proud pop
        float scale = localSummon * localSummon * (3f - 2f * localSummon);

        // Curved horizontal arc into turns (Rudolph bends furthest ahead!)
        float rowFactor = (row + 1) * 0.45f;
        float yawOffsetDeg = Math.max(-28f, Math.min(28f, turnArcDeg * rowFactor));
        double arcRad = Math.toRadians(yawOffsetDeg);
        float curvedX = baseX - (float) Math.sin(arcRad) * (baseZ * 0.45f);
        float curvedZ = baseZ * (float) Math.cos(arcRad * 0.5);

        // Graceful climb/dive vertical curve: front reindeer rise ahead on climbs and dip ahead on dives
        float curvedY = (float) (-Math.sin(flightPitchRad) * baseZ * 0.55) + (1f - scale) * 0.45f;
        float pitchRad = flightPitchRad * (0.8f + row * 0.15f) - (1f - scale) * 0.35f;

        return new float[]{curvedX, curvedY, curvedZ, yawOffsetDeg, pitchRad, scale};
    }
}

package com.christmassurvival.sports;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure kinematics & rules for Frozen Lake Pond Hockey Pucks and Curling Stones, shared between
 * server entity physics and unit tests.
 */
public final class IceSportsPhysics {
    public static final double PUCK_ICE_DRAG = 0.988;
    public static final double PUCK_SNOW_DRAG = 0.905;
    public static final double PUCK_GROUND_DRAG = 0.78;
    public static final double PUCK_RESTITUTION = 0.80;
    public static final double PUCK_POST_RESTITUTION = 0.88;
    public static final double PUCK_GRAVITY = 0.048;
    public static final double PUCK_VERTICAL_BOUNCE = 0.42;

    public static final double CURL_ICE_DRAG = 0.986;
    public static final double CURL_SWEPT_DRAG = 0.994;
    public static final double CURL_GROUND_DRAG = 0.72;
    public static final double CURL_WALL_RESTITUTION = 0.55;
    public static final double CURL_HOUSE_RADIUS = 4.8;
    public static final double STOP_EPSILON = 0.004;

    private IceSportsPhysics() {}

    public record Step2D(double vx, double vz, boolean stopped) {}

    public record Step3D(double vx, double vy, double vz, boolean stopped, boolean bouncedVertical) {}

    public record Shot3D(double vx, double vy, double vz, double speed) {}

    public record Collision2D(double ax, double az, double avx, double avz,
                              double bx, double bz, double bvx, double bvz) {}

    public record StoneSample(int team, double distance) {}

    public record CurlingEndScore(int winningTeam, int points) {}

    /** Scales base hockey shot velocity from player skating speed and Ice Skates power carving. */
    public static double hockeyShotSpeed(double baseSpeed, double playerHorizSpeed, boolean powerCarveOrFast) {
        double skaterBoost = Math.min(0.65, Math.max(0.0, playerHorizSpeed) * 0.90);
        double mult = powerCarveOrFast ? 1.25 : 1.0;
        return (baseSpeed + skaterBoost) * mult;
    }

    /**
     * Computes a realistic 3D hockey shot vector (horizontal power + optional saucer/top-shelf loft).
     * Aiming slightly upward during a wrist shot or slapshot lofts the puck cleanly over sticks & goalie pads.
     */
    public static Shot3D hockeyShotVector(double lookX, double lookY, double lookZ,
                                          double charge01, boolean slapshot,
                                          double playerHorizSpeed, boolean skateBonus, boolean gloveBonus) {
        double hLen = Math.hypot(lookX, lookZ);
        double dx = hLen > 1e-4 ? lookX / hLen : 0.0;
        double dz = hLen > 1e-4 ? lookZ / hLen : 1.0;

        double clampedCharge = Math.max(0.0, Math.min(1.0, charge01));
        double base = slapshot
                ? (0.76 + clampedCharge * 0.68) // Charged slapshot rocket: 0.76..1.44 base
                : (0.60 + clampedCharge * 0.28); // Quick crisp wrist shot / pass: 0.60..0.88 base
        double speed = hockeyShotSpeed(base, playerHorizSpeed, skateBonus);
        if (gloveBonus) speed *= 1.10;
        speed = Math.min(1.95, speed);

        // Realistic saucer loft: only rises if player pitches view upward above -0.04 or rips a heavy slapshot
        double loft = 0.0;
        if (lookY > -0.02) {
            double aimUp = Math.min(0.65, Math.max(0.0, lookY + 0.02));
            loft = aimUp * (slapshot ? 0.56 : 0.34) * (0.45 + 0.55 * clampedCharge);
        } else if (slapshot && clampedCharge > 0.70) {
            loft = 0.08 * clampedCharge;
        }
        loft = Math.min(0.36, loft);
        return new Shot3D(dx * speed, loft, dz * speed, speed);
    }

    /**
     * Computes gentle stickhandling/dribbling velocity so skating up to a loose puck with a Hockey Stick
     * smoothly guides it in front of the player's blade instead of knocking it wildly away.
     */
    public static Step2D dribbleVelocity(double puckX, double puckZ,
                                         double targetX, double targetZ,
                                         double playerVx, double playerVz) {
        double dx = targetX - puckX;
        double dz = targetZ - puckZ;
        double vx = playerVx * 1.08 + dx * 0.34;
        double vz = playerVz * 1.08 + dz * 0.34;
        double spd = Math.hypot(vx, vz);
        if (spd > 0.68) {
            double scale = 0.68 / spd;
            vx *= scale;
            vz *= scale;
        }
        return new Step2D(vx, vz, spd < STOP_EPSILON);
    }

    /** Backwards-compatible 2D puck step helper. */
    public static Step2D stepPuck(double vx, double vz, boolean onIce, boolean hitX, boolean hitZ) {
        Step3D s = stepPuck3D(vx, 0.0, vz, onIce, false, true, hitX, hitZ, false);
        return new Step2D(s.vx(), s.vz(), s.stopped());
    }

    /**
     * Full 3D puck step: handles elastic rebounds off boards or metallic goal posts,
     * gravity + vertical ice skip bounce, and surface-aware ice/snow/ground friction.
     */
    public static Step3D stepPuck3D(double vx, double vy, double vz,
                                    boolean onIce, boolean onSnow, boolean onGround,
                                    boolean hitX, boolean hitZ, boolean hitGoalPost) {
        double rest = hitGoalPost ? PUCK_POST_RESTITUTION : PUCK_RESTITUTION;
        double nx = hitX ? -vx * rest : vx;
        double nz = hitZ ? -vz * rest : vz;

        double drag;
        if (!onGround) {
            drag = 0.992; // Minimal air resistance in flight
        } else if (onIce) {
            drag = PUCK_ICE_DRAG;
        } else if (onSnow) {
            drag = PUCK_SNOW_DRAG;
        } else {
            drag = PUCK_GROUND_DRAG;
        }

        nx *= drag;
        nz *= drag;

        double ny = vy;
        boolean bouncedY = false;
        if (onGround) {
            if (vy < -0.11) {
                ny = -vy * (onSnow ? 0.16 : PUCK_VERTICAL_BOUNCE);
                bouncedY = true;
            } else {
                ny = 0.0;
            }
        } else {
            ny = vy - PUCK_GRAVITY;
        }

        boolean stopped = onGround && !bouncedY && Math.hypot(nx, nz) < STOP_EPSILON;
        if (stopped) {
            return new Step3D(0.0, 0.0, 0.0, true, false);
        }
        return new Step3D(nx, ny, nz, false, bouncedY);
    }

    /**
     * Advances 1 tick of curling stone sliding: sweeping reduces friction from 0.986 to 0.994
     * and dampens lateral curl slightly so sweeping holds a straighter line.
     */
    public static Step2D stepCurling(double vx, double vz, boolean onIce, boolean swept, int curlSign) {
        return stepCurlingWithRebound(vx, vz, onIce, swept, curlSign, false, false);
    }

    public static Step2D stepCurlingWithRebound(double vx, double vz, boolean onIce, boolean swept,
                                                int curlSign, boolean hitX, boolean hitZ) {
        double rx = hitX ? -vx * CURL_WALL_RESTITUTION : vx;
        double rz = hitZ ? -vz * CURL_WALL_RESTITUTION : vz;
        double speed = Math.hypot(rx, rz);
        if (speed < STOP_EPSILON) return new Step2D(0, 0, true);

        double drag = !onIce ? CURL_GROUND_DRAG : (swept ? CURL_SWEPT_DRAG : CURL_ICE_DRAG);
        double curlStrength = onIce ? (swept ? 0.0042 : 0.0112) : 0.0;

        double dirX = rx / speed;
        double dirZ = rz / speed;
        double perpX = -dirZ * curlSign;
        double perpZ = dirX * curlSign;

        double nx = (rx + perpX * speed * curlStrength) * drag;
        double nz = (rz + perpZ * speed * curlStrength) * drag;
        if (Math.hypot(nx, nz) < STOP_EPSILON) {
            return new Step2D(0, 0, true);
        }
        return new Step2D(nx, nz, false);
    }

    /** Equal-mass 2D elastic collision between two curling stones of radius {@code radius}. */
    public static Collision2D collideStones(double ax, double az, double avx, double avz,
                                            double bx, double bz, double bvx, double bvz,
                                            double radius) {
        double dx = bx - ax;
        double dz = bz - az;
        double minDist = radius * 2.0;
        double dist = Math.hypot(dx, dz);
        if (dist <= 1e-6 || dist >= minDist) {
            return new Collision2D(ax, az, avx, avz, bx, bz, bvx, bvz);
        }
        double nx = dx / dist;
        double nz = dz / dist;
        double overlap = (minDist - dist) * 0.505;
        double nax = ax - nx * overlap;
        double naz = az - nz * overlap;
        double nbx = bx + nx * overlap;
        double nbz = bz + nz * overlap;

        double rvx = avx - bvx;
        double rvz = avz - bvz;
        double relNormal = rvx * nx + rvz * nz;
        if (relNormal <= 0) {
            return new Collision2D(nax, naz, avx, avz, nbx, nbz, bvx, bvz);
        }
        double impulse = relNormal * 0.94;
        return new Collision2D(
                nax, naz, avx - impulse * nx, avz - impulse * nz,
                nbx, nbz, bvx + impulse * nx, bvz + impulse * nz
        );
    }

    /**
     * Official Olympic Curling End scoring:
     * Only the team with the single closest stone inside {@code maxHouseRadius} scores, earning
     * 1 point for each of its stones closer to the center button than the opponent's closest stone.
     * Returns {@code winningTeam = -1, points = 0} for a blank end or tie.
     */
    public static CurlingEndScore scoreCurlingEnd(List<StoneSample> stones, double maxHouseRadius) {
        List<StoneSample> inHouse = new ArrayList<>();
        for (StoneSample s : stones) {
            if (s.distance() <= maxHouseRadius) inHouse.add(s);
        }
        if (inHouse.isEmpty()) return new CurlingEndScore(-1, 0);
        inHouse.sort(Comparator.comparingDouble(StoneSample::distance));

        int winner = inHouse.get(0).team();
        double closest = inHouse.get(0).distance();
        // Check exact tie between opposite teams for first place
        for (int i = 1; i < inHouse.size(); i++) {
            StoneSample s = inHouse.get(i);
            if (s.team() != winner && Math.abs(s.distance() - closest) < 0.02) {
                return new CurlingEndScore(-1, 0);
            }
        }
        int pts = 0;
        for (StoneSample s : inHouse) {
            if (s.team() == winner) {
                pts++;
            } else {
                break;
            }
        }
        return new CurlingEndScore(winner, pts);
    }
}

package com.christmassurvival.vehicle;

/**
 * The vehicle's motion state: velocity (blocks/tick), heading (MC yaw, degrees), ground contact, push/hop timers,
 * drift charge/boost state, and team sprint energy. Pure data, no Minecraft world dependencies.
 */
public final class SledState {
    public static final float MAX_SPRINT_ENERGY = 60f;

    public double vx, vy, vz;
    public float yaw;
    public boolean onGround;
    public int pushCooldown;

    /** Controlled snow-drift state (sled). */
    public float driftCharge;
    public int driftDir;
    public int driftBoostTicks;
    public float slipAngle;
    /** One-tick cue flags consumed by entity/effects. */
    public boolean driftChargedCue;
    public boolean driftBoostJustFired;
    public boolean justJumped;

    /** Hop/hurdle timers. */
    public int jumpCooldown;
    public int coyoteTicks;

    /** Team sprint energy (Mush / Gallop Spur): drains while boosting, recharges smoothly when released. */
    public float sprintEnergy = MAX_SPRINT_ENERGY;
    public int sprintLockout;

    public void copyFrom(SledState o) {
        vx = o.vx;
        vy = o.vy;
        vz = o.vz;
        yaw = o.yaw;
        onGround = o.onGround;
        pushCooldown = o.pushCooldown;
        driftCharge = o.driftCharge;
        driftDir = o.driftDir;
        driftBoostTicks = o.driftBoostTicks;
        slipAngle = o.slipAngle;
        driftChargedCue = o.driftChargedCue;
        driftBoostJustFired = o.driftBoostJustFired;
        justJumped = o.justJumped;
        jumpCooldown = o.jumpCooldown;
        coyoteTicks = o.coyoteTicks;
        sprintEnergy = o.sprintEnergy;
        sprintLockout = o.sprintLockout;
    }

    public double horizontalSpeed() {
        return Math.sqrt(vx * vx + vz * vz);
    }

    /** Advances team sprint energy for one tick; returns true if the burst is actively firing this tick. */
    public boolean tickSprint(boolean boostHeld, boolean movingForward) {
        if (sprintLockout > 0) sprintLockout--;
        if (boostHeld && movingForward && sprintLockout == 0 && sprintEnergy > 0f) {
            sprintEnergy = Math.max(0f, sprintEnergy - 1.0f);
            if (sprintEnergy <= 0f) sprintLockout = 20;
            return true;
        }
        if (!boostHeld || sprintLockout > 0) {
            sprintEnergy = Math.min(MAX_SPRINT_ENERGY, sprintEnergy + 0.7f);
        }
        return false;
    }
}

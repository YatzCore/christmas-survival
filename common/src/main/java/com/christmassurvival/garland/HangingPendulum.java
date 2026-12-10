package com.christmassurvival.garland;

/**
 * Pure-math 2-axis damped angular pendulum for ceiling-hung decors and strand-clipped ornaments.
 * Driven by outdoor wind gusts, optional rope pivot lateral velocity, and entity/snowball brush kicks.
 */
public final class HangingPendulum {
    private float angleX, angleZ;
    private float prevAngleX, prevAngleZ;
    private float velX, velZ;
    private float prevPivotX, prevPivotZ;
    private boolean hasPivot;
    private int tickCount;
    private final float seed;

    public HangingPendulum(float seed) {
        this.seed = seed;
    }

    public void kick(float impulseX, float impulseZ) {
        this.velX += impulseX;
        this.velZ += impulseZ;
    }

    public void step(float windX, float windZ, float exposure, float pivotX, float pivotZ,
                     float windFactor, float maxAngleRad) {
        tickCount++;
        prevAngleX = angleX;
        prevAngleZ = angleZ;

        float pivotAccelX = 0f;
        float pivotAccelZ = 0f;
        if (hasPivot) {
            pivotAccelX = Math.max(-0.25f, Math.min(0.25f, pivotX - prevPivotX));
            pivotAccelZ = Math.max(-0.25f, Math.min(0.25f, pivotZ - prevPivotZ));
        }
        prevPivotX = pivotX;
        prevPivotZ = pivotZ;
        hasPivot = true;

        float gust = 0.65f + 0.35f * (float) Math.sin(tickCount * 0.16f + seed);
        float targetZ = -windX * windFactor * exposure * 0.42f * gust - pivotAccelX * 1.4f;
        float targetX = windZ * windFactor * exposure * 0.42f * gust + pivotAccelZ * 1.4f;

        float stiffness = 0.13f;
        float damping = 0.86f;
        velX = (velX + (targetX - angleX) * stiffness) * damping;
        velZ = (velZ + (targetZ - angleZ) * stiffness) * damping;

        angleX = clamp(angleX + velX, -maxAngleRad, maxAngleRad);
        angleZ = clamp(angleZ + velZ, -maxAngleRad, maxAngleRad);
    }

    public float angleX(float partialTick) {
        return prevAngleX + (angleX - prevAngleX) * partialTick;
    }

    public float angleZ(float partialTick) {
        return prevAngleZ + (angleZ - prevAngleZ) * partialTick;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}

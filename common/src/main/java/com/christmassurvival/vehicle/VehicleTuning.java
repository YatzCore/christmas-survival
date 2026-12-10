package com.christmassurvival.vehicle;

/**
 * The parameters that differentiate vehicles sharing {@link SledPhysics}: footprint, runner grip, step heights
 * (solo vs team-pulled), turn responsiveness, drift capability, crash ejection policy, hop height, and reverse speed.
 */
public record VehicleTuning(
        double length,
        double width,
        double gripScale,
        float stepUp,
        float stepUpWithTeam,
        float maxYawRate,
        float minYawRate,
        boolean driftCapable,
        boolean canCrashEject,
        double hopVelocity,
        int hopCooldown,
        double reverseSpeed
) {
    public static final VehicleTuning SLED = new VehicleTuning(
            SledTuning.SLED_LENGTH,
            SledTuning.SLED_WIDTH,
            1.0,
            SledTuning.STEP_UP,
            1.25f,
            SledTuning.MAX_YAW_RATE,
            SledTuning.MIN_YAW_RATE,
            true,
            true,
            0.46,
            12,
            0.17
    );

    public static final VehicleTuning SLEIGH = new VehicleTuning(
            2.6,
            1.4,
            1.3,
            0.65f,
            1.375f,
            4.4f,
            2.4f,
            false,
            false,
            0.50,
            20,
            0.16
    );

    public static final VehicleTuning SANTA_SLEIGH = new VehicleTuning(
            3.2,
            1.6,
            1.4,
            1.0f,
            1.25f,
            4.8f,
            3.0f,
            false,
            false,
            0.0,
            0,
            0.22
    );

    public static final VehicleTuning LEDYANKA = new VehicleTuning(
            0.95,
            0.85,
            0.55,
            0.55f,
            0.55f,
            7.5f,
            5.0f,
            true,
            true,
            0.36,
            14,
            0.14
    );
}

package com.christmassurvival.entity.moroz;

/**
 * Pure 3-horse abreast troika geometry in sleigh-local space (+z forward, +y up, +x left).
 * Index 0 = center korennik (trotter), 1 = left pristyazhnaya (galloper), 2 = right pristyazhnaya.
 */
public final class TroikaLayout {
    public static final int HORSE_COUNT = 3;

    private TroikaLayout() {}

    /** Returns {x, y, z, yawOffsetDeg, gallopPhaseOffset}. */
    public static float[] horseTransform(int index, float turnArcDeg, float gallopPhase) {
        float clampedTurn = Math.max(-28f, Math.min(28f, turnArcDeg));
        float baseX = switch (index) {
            case 1 -> 1.15f;
            case 2 -> -1.15f;
            default -> 0.0f;
        };
        float baseZ = index == 0 ? 3.45f : 3.15f;
        float outYaw = switch (index) {
            case 1 -> 12.0f;   // outer horses arch proudly outward!
            case 2 -> -12.0f;
            default -> 0.0f;
        };
        double arcRad = Math.toRadians(clampedTurn);
        float x = (float) (baseX - Math.sin(arcRad) * (baseZ * 0.42f));
        float z = (float) (baseZ * Math.cos(arcRad * 0.45f));
        float phaseOff = index == 0 ? 0.0f : (index == 1 ? 1.1f : 2.1f);
        float y = (float) Math.sin(gallopPhase + phaseOff) * 0.055f;
        float yaw = Math.max(-32f, Math.min(32f, clampedTurn * 0.7f + outYaw));
        return new float[]{x, y, z, yaw, phaseOff};
    }
}

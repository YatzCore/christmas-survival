package com.christmassurvival.client.fishing;

/** Constant-curvature blank, in model pixels. The cork stays rigid and the arc preserves shaft length. */
public record RodCurve(float y, float z, float sin, float cos) {
    public static final float ROOT = 9.6f, TIP = 29.8f, EYE_Z = 6.02f;

    public static RodCurve at(float height, float bend) {
        if (height <= ROOT || Math.abs(bend) < .0001f) return new RodCurve(height, 8, 0, 1);
        double radius = (TIP - ROOT) / bend;
        double angle = (height - ROOT) / radius;
        double sin = Math.sin(angle), cos = Math.cos(angle);
        return new RodCurve((float)(ROOT + radius * sin), (float)(8 + radius * (cos - 1)), (float)sin, (float)cos);
    }

    public float offsetY(float depth) { return y + (depth - 8) * sin; }
    public float offsetZ(float depth) { return z + (depth - 8) * cos; }
}

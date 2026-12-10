package com.christmassurvival.vehicle;

/**
 * Support heights (world Y) under the front and rear of the vehicle's centre line and under its left and right
 * runners at mid-length, plus the surface under its centre and the footprint ({@code length} x {@code width}) the
 * heights were sampled over.
 */
public record Ground(double frontY, double rearY, double leftY, double rightY, Surface surface, double length, double width) {
    /** A ground sampled over the sled's footprint. */
    public Ground(double frontY, double rearY, double leftY, double rightY, Surface surface) {
        this(frontY, rearY, leftY, rightY, surface, SledTuning.SLED_LENGTH, SledTuning.SLED_WIDTH);
    }

    /** Slope along the heading in radians; positive = downhill ahead. */
    public double pitch() {
        return Math.atan2(rearY - frontY, length);
    }

    /** Slope across the vehicle in radians; positive = left side higher (it slides to the right). */
    public double roll() {
        return Math.atan2(leftY - rightY, width);
    }
}

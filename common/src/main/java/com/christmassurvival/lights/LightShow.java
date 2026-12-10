package com.christmassurvival.lights;

import com.christmassurvival.block.LightGlow;

/**
 * Pure animation maths of the garland controller, shared by the garland renderer, the tree renderer
 * and the shader light colour. Time is in ticks (partial ticks allowed); speed 1..10 with 5 = normal.
 */
public final class LightShow {
    private LightShow() {}

    public record BulbState(int rgb, float brightness) {}

    /** Ticks each Combo sub-mode runs before the next one starts. */
    public static final int COMBO_TICKS = 400;
    private static final LightMode[] COMBO_ORDER = {
            LightMode.STEADY, LightMode.TWINKLE, LightMode.CHASE, LightMode.FADE,
            LightMode.WAVES, LightMode.FLASH, LightMode.CYCLE
    };

    public static BulbState bulb(LightMode mode, int[] palette, int speed, float brightness01, boolean power,
                                 float timeTicks, int bulbIndex) {
        if (mode == LightMode.COMBO) mode = comboMode(timeTicks);
        float t = timeTicks * rate(speed);
        int colorIndex = bulbIndex;
        float b;
        switch (mode) {
            case TWINKLE -> {
                float cell = t / 14.0f;
                int step = (int) Math.floor(cell + hash01(bulbIndex, 7) );
                float phase = cell + hash01(bulbIndex, 7) - step;
                float h = hash01(bulbIndex, step);
                float dip = h < 0.35f ? (float) Math.sin(Math.PI * phase) : 0.0f;
                b = 1.0f - 0.85f * dip;
            }
            case CHASE -> {
                int head = (int) Math.floor(t * 0.25f);
                int d = Math.floorMod(bulbIndex - head, 4);
                b = d == 0 ? 1.0f : d == 1 ? 0.35f : 0.1f;
            }
            case FADE -> b = 0.12f + 0.88f * (0.5f + 0.5f * (float) Math.sin(t * 0.06f));
            case WAVES -> b = 0.12f + 0.88f * (0.5f + 0.5f * (float) Math.sin(t * 0.12f - bulbIndex * 0.7f));
            case FLASH -> {
                int half = (int) Math.floorMod((long) Math.floor(t / 10.0f), 2L);
                b = Math.floorMod(bulbIndex, 2) == half ? 1.0f : 0.06f;
            }
            case CYCLE -> {
                colorIndex = bulbIndex + (int) Math.floor(t / 40.0f);
                b = 1.0f;
            }
            default -> b = 1.0f;
        }
        int rgb = palette[Math.floorMod(colorIndex, palette.length)];
        float out = power ? b * clamp01(brightness01) : 0.0f;
        return new BulbState(rgb, out);
    }

    /**
     * Light colour a whole block casts under shader packs, changing at most every 10 ticks.
     * Steady-like modes slowly rotate through the colours of the block's own six bulbs; Chase and
     * Cycle move the colour along the run.
     */
    public static LightGlow blockGlow(LightMode mode, int[] palette, int speed, long gameTime, int chaseIndex,
                                      int firstBulbIndex) {
        long q = gameTime - Math.floorMod(gameTime, 10L);
        if (mode == LightMode.COMBO) mode = comboMode(q);
        int index;
        if (mode == LightMode.CHASE || mode == LightMode.CYCLE) {
            index = firstBulbIndex + (int) Math.floor(q * rate(speed) / 20.0f);
        } else {
            index = firstBulbIndex + (int) Math.floorMod(Math.floorDiv(q, 60L), 6L);
        }
        return LightColors.glowFor(palette[Math.floorMod(index, palette.length)]);
    }

    private static LightMode comboMode(float timeTicks) {
        return COMBO_ORDER[(int) Math.floorMod((long) Math.floor(timeTicks / COMBO_TICKS), (long) COMBO_ORDER.length)];
    }

    private static float rate(int speed) {
        return Math.max(1, Math.min(10, speed)) / 5.0f;
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    private static float hash01(int a, int b) {
        int h = a * 0x27d4eb2d ^ b * 0x165667b1;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}

package com.christmassurvival.sculpt;

import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Ordinals are stored in sculpture NBT. Keep existing entries in order and append new ones. */
public enum Pigment {
    CLEAR(0xEDF7FF),
    CRANBERRY(0xFF334F), TANGERINE(0xFF862E), HONEY(0xFFCC32), LEMON(0xFFF874),
    LIME(0xA9ED40), PINE(0x14995F), MINT(0x58FFC5), LAGOON(0x0CBEBF),
    SKY(0x6EDAFF), COBALT(0x3364FF), VIOLET(0x9353FF), ROSE(0xFF78BC),
    COCOA(0xA8643B), COAL(0x24213B), SILVER(0xA3B4CD), PEARL(0xFFFFFF),
    AURORA(0x52FFD2), PEPPERMINT(0xFF344C), SUNSET(0xFF9066), STARLIGHT(0x7672FF);

    private static final Pigment[] PALETTE = values();
    public final int swatch;

    Pigment(int swatch) {
        this.swatch = swatch;
    }

    public static Pigment read(int id) {
        return id >= 0 && id < PALETTE.length ? PALETTE[id] : CLEAR;
    }

    public Component label() {
        return Component.translatable("paint.christmassurvival." + name().toLowerCase(Locale.ROOT));
    }

    /** Local coordinates make patterns repeatable across strokes, items and re-placement. */
    public int rgb(int x, int y, int z) {
        return switch (this) {
            case AURORA -> {
                int band = y + Math.abs(((x + z) & 15) - 8) / 2 - 2;
                yield gradient(0x7037FA, 0x13C9FF, 0x88FFAA, band);
            }
            case PEPPERMINT -> switch ((x + y + z) & 7) {
                case 0, 1, 2 -> 0xFF2141;
                case 5 -> 0xFF88A3;
                default -> 0xFFFFFF;
            };
            case SUNSET -> gradient(0x9B39DD, 0xFF5265, 0xFFEB70, y);
            case STARLIGHT -> {
                int hash = (x * 37 + y * 67 + z * 17 + x * y * 7 + y * z * 11) & 63;
                yield hash < 3 ? 0xFFDF60 : gradient(0x5940B1, 0x293D99, 0x161447, y);
            }
            default -> swatch;
        };
    }

    private static int gradient(int low, int middle, int high, int level) {
        int a = level < 8 ? low : middle;
        int b = level < 8 ? middle : high;
        int amount = Math.clamp(level, 0, 16) - (level < 8 ? 0 : 8);
        return (((a & 0xFF00FF) * (8 - amount) + (b & 0xFF00FF) * amount) >> 3 & 0xFF00FF)
                | (((a & 0x00FF00) * (8 - amount) + (b & 0x00FF00) * amount) >> 3 & 0x00FF00);
    }
}

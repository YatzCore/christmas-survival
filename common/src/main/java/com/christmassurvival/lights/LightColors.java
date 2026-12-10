package com.christmassurvival.lights;

import com.christmassurvival.block.LightGlow;
import net.minecraft.util.StringRepresentable;

import java.util.List;

/** Colour presets and the custom swatch palette of the garland controller. Colours are packed 0xRRGGBB. */
public final class LightColors {
    private LightColors() {}

    public enum Swatch implements StringRepresentable {
        RED("red", 0xFF242E, LightGlow.RED),
        ORANGE("orange", 0xFF7A14, LightGlow.ORANGE),
        GOLD("gold", 0xFFD61F, LightGlow.GOLD),
        GREEN("green", 0x24FF57, LightGlow.GREEN),
        CYAN("cyan", 0x33E6FF, LightGlow.CYAN),
        BLUE("blue", 0x2E6BFF, LightGlow.BLUE),
        PURPLE("purple", 0x9940FF, LightGlow.PURPLE),
        PINK("pink", 0xFF3DCC, LightGlow.PINK),
        WARM_WHITE("warm_white", 0xFFF09E, LightGlow.GOLD);

        private final String id;
        private final int rgb;
        private final LightGlow glow;

        Swatch(String id, int rgb, LightGlow glow) {
            this.id = id;
            this.rgb = rgb;
            this.glow = glow;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        public int rgb() {
            return rgb;
        }

        public LightGlow glow() {
            return glow;
        }

        public static Swatch byId(String id) {
            for (Swatch s : values()) {
                if (s.id.equals(id)) return s;
            }
            return GOLD;
        }
    }

    public enum Preset implements StringRepresentable {
        CLASSIC("classic", 0xFF242E, 0xFFD61F, 0x24FF57, 0x2EADFF, 0xFF3DCC, 0xFF7A14, 0xFFF09E),
        WARM_WHITE("warm_white", 0xFFF09E),
        COOL_WHITE("cool_white", 0xE6F0FF),
        RED_GREEN("red_green", 0xFF242E, 0x24FF57),
        CANDY_CANE("candy_cane", 0xFF242E, 0xFFFFFF),
        ICY("icy", 0x2EADFF, 0xE6F0FF),
        GOLD("gold", 0xFFD61F, 0xFFF09E),
        RAINBOW("rainbow", 0xFF242E, 0xFF7A14, 0xFFD61F, 0x24FF57, 0x33E6FF, 0x2E6BFF, 0x9940FF),
        CUSTOM("custom");

        private final String id;
        private final int[] colors;

        Preset(String id, int... colors) {
            this.id = id;
            this.colors = colors;
        }

        @Override
        public String getSerializedName() {
            return id;
        }

        public String translationKey() {
            return "gui.christmassurvival.controller.preset." + id;
        }

        public static Preset byId(String id) {
            for (Preset p : values()) {
                if (p.id.equals(id)) return p;
            }
            return CLASSIC;
        }
    }

    /** Colours bulbs take in turn. CUSTOM uses the custom swatches (gold if empty). */
    public static int[] palette(Preset preset, List<Swatch> custom) {
        if (preset != Preset.CUSTOM) return preset.colors.clone();
        if (custom.isEmpty()) return new int[] {Swatch.GOLD.rgb};
        int[] out = new int[custom.size()];
        for (int i = 0; i < out.length; i++) out[i] = custom.get(i).rgb;
        return out;
    }

    /** Closest shader light colour for any bulb colour; near-white goes to gold (warm) or cyan (cool). */
    public static LightGlow glowFor(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max <= 0 || (max - min) / max < 0.3f) return r >= b ? LightGlow.GOLD : LightGlow.CYAN;
        LightGlow best = LightGlow.GOLD;
        float bestD = Float.MAX_VALUE;
        for (Swatch s : Swatch.values()) {
            if (s == Swatch.WARM_WHITE) continue;
            float sr = ((s.rgb >> 16) & 255) / 255f, sg = ((s.rgb >> 8) & 255) / 255f, sb = (s.rgb & 255) / 255f;
            float d = (r - sr) * (r - sr) + (g - sg) * (g - sg) + (b - sb) * (b - sb);
            if (d < bestD) {
                bestD = d;
                best = s.glow;
            }
        }
        return best;
    }
}

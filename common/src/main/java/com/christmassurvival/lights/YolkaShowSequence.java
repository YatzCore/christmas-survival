package com.christmassurvival.lights;

import com.christmassurvival.block.LightGlow;

/**
 * Pure animation timeline for "Yolochka, gori!" flickers and 60-second tree/garland light shows.
 */
public final class YolkaShowSequence {
    private YolkaShowSequence() {}

    public enum Kind {
        FLICKER_1(20),
        FLICKER_2(25),
        SHOW_CLASSIC(1200),
        SHOW_KREMLIN(1200);

        private final int durationTicks;

        Kind(int durationTicks) {
            this.durationTicks = durationTicks;
        }

        public int durationTicks() {
            return durationTicks;
        }

        public boolean isFullShow() {
            return this == SHOW_CLASSIC || this == SHOW_KREMLIN;
        }

        public static Kind byOrdinal(int ord) {
            Kind[] vals = values();
            if (ord < 0 || ord >= vals.length) return SHOW_CLASSIC;
            return vals[ord];
        }
    }

    public static final int BLACKOUT_END = 30;
    public static final int RUNUP_END = 180;
    public static final int COMBO_END = 960;

    private static final int[] CLASSIC_PALETTE = LightColors.palette(LightColors.Preset.CLASSIC, java.util.List.of());
    private static final int[] GOLD_WHITE_PALETTE = {0xFFD700, 0xFFF2D6, 0xE62E2D, 0xFFD700};
    private static final int[] KREMLIN_PALETTE = {0xD4141A, 0xFFD700, 0xE82424, 0xFFCC33};

    public static LightShow.BulbState bulb(Kind kind, float elapsedTicks, int bulbIndex) {
        if (elapsedTicks < 0f || elapsedTicks >= kind.durationTicks()) {
            return new LightShow.BulbState(0xFFFFFF, 0f);
        }

        if (kind == Kind.FLICKER_1 || kind == Kind.FLICKER_2) {
            int pulseLen = kind == Kind.FLICKER_1 ? 5 : 4;
            int step = (int) (elapsedTicks / pulseLen);
            boolean on = (step % 2 == 0) && ((bulbIndex + step) % 2 == 0 || kind == Kind.FLICKER_2);
            int rgb = KREMLIN_PALETTE[Math.floorMod(bulbIndex, KREMLIN_PALETTE.length)];
            return new LightShow.BulbState(rgb, on ? 0.85f : 0.08f);
        }

        if (elapsedTicks < BLACKOUT_END) {
            return new LightShow.BulbState(0xFFF2D6, 0.0f);
        }

        if (elapsedTicks < RUNUP_END) {
            float progress = (elapsedTicks - BLACKOUT_END) / (RUNUP_END - BLACKOUT_END);
            float brightness = 0.25f + 0.75f * progress;
            int speed = Math.min(10, 3 + Math.round(progress * 6));
            return LightShow.bulb(LightMode.CHASE, CLASSIC_PALETTE, speed, brightness, true, elapsedTicks, bulbIndex);
        }

        if (elapsedTicks < COMBO_END) {
            return LightShow.bulb(LightMode.COMBO, CLASSIC_PALETTE, 7, 1.0f, true, elapsedTicks, bulbIndex);
        }

        if (kind == Kind.SHOW_KREMLIN) {
            float finaleElapsed = elapsedTicks - COMBO_END;
            LightMode mode = finaleElapsed < 120f ? LightMode.WAVES : LightMode.FLASH;
            return LightShow.bulb(mode, KREMLIN_PALETTE, 8, 1.0f, true, elapsedTicks, bulbIndex);
        }

        return LightShow.bulb(LightMode.TWINKLE, GOLD_WHITE_PALETTE, 6, 1.0f, true, elapsedTicks, bulbIndex);
    }

    public static LightGlow blockGlow(Kind kind, long elapsedTicks, int chaseIndex, int firstBulbIndex) {
        if (elapsedTicks < 0 || elapsedTicks >= kind.durationTicks()) {
            return LightGlow.GOLD;
        }
        if (kind.isFullShow() && elapsedTicks < BLACKOUT_END) {
            return LightGlow.GOLD;
        }
        LightShow.BulbState st = bulb(kind, (float) elapsedTicks, firstBulbIndex + chaseIndex);
        return LightColors.glowFor(st.rgb());
    }
}

package com.christmassurvival.season;

import java.time.LocalDate;
import java.util.List;

/** Pure visit chance & summoning rules for Ded Moroz. */
public final class MorozVisitRules {
    public static final long SHOUT_WINDOW_TICKS = 600L; // 30s
    public static final int REQUIRED_SHOUTS = 3;

    private MorozVisitRules() {}

    public static float blizzardChance(float baseChance, LocalDate date) {
        float clamped = Math.max(0f, Math.min(1f, baseChance));
        return EasternCalendar.isNewYearsEve(date) ? Math.min(1f, clamped * 2.0f) : clamped;
    }

    public static boolean canSummon(boolean isNight, boolean nearRedStarTree,
                                    long currentDay, long lastVisitDay, int cooldownDays) {
        if (!isNight || !nearRedStarTree) return false;
        if (lastVisitDay < 0) return true;
        return (currentDay - lastVisitDay) >= Math.max(0, cooldownDays);
    }

    public static boolean hasThreeShouts(List<Long> timestamps, long now, long windowTicks) {
        if (timestamps == null) return false;
        int recent = 0;
        for (long t : timestamps) {
            if (now >= t && (now - t) <= windowTicks) recent++;
        }
        return recent >= REQUIRED_SHOUTS;
    }
}

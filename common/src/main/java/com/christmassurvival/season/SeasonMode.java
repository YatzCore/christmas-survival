package com.christmassurvival.season;

import java.time.LocalDate;
import java.time.Month;

/**
 * Controls when Christmas Season is active.
 * Defaults to {@link #ALWAYS_ON} so players who install this holiday mod enjoy
 * winter weather, Northern Lights, Blizzards, and festive perks any month of the year.
 */
public enum SeasonMode {
    ALWAYS_ON("always_on"),
    DECEMBER_ONLY("december_only"),
    WINTER("winter"),
    OFF("off");

    private final String id;

    SeasonMode(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public boolean isActiveOn(LocalDate date) {
        return switch (this) {
            case ALWAYS_ON -> true;
            case DECEMBER_ONLY -> date.getMonth() == Month.DECEMBER;
            case WINTER -> EasternCalendar.isWinterSeason(date);
            case OFF -> false;
        };
    }

    public boolean isActiveNow() {
        return isActiveOn(EasternCalendar.today(null));
    }

    public static SeasonMode byId(String raw) {
        if (raw == null) return ALWAYS_ON;
        String norm = raw.trim().toLowerCase();
        for (SeasonMode mode : values()) {
            if (mode.id.equals(norm) || mode.name().equalsIgnoreCase(norm)) {
                return mode;
            }
        }
        return ALWAYS_ON;
    }
}

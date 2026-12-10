package com.christmassurvival.season;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.time.Month;

/**
 * Pure calendar helpers for Eastern European winter holidays plus an optional,
 * non-persisted server date override for in-game testing.
 */
public final class EasternCalendar {
    private static volatile @Nullable LocalDate dateOverride;

    private EasternCalendar() {}

    public static LocalDate today(@Nullable MinecraftServer server) {
        LocalDate override = dateOverride;
        return override != null ? override : LocalDate.now();
    }

    public static void setDateOverride(@Nullable LocalDate override) {
        dateOverride = override;
    }

    @Nullable
    public static LocalDate getDateOverride() {
        return dateOverride;
    }

    public static void clearOverride() {
        dateOverride = null;
    }

    /** New Year's Eve / Day (Dec 31 - Jan 1). */
    public static boolean isNewYearsEve(LocalDate date) {
        return (date.getMonth() == Month.DECEMBER && date.getDayOfMonth() == 31)
                || (date.getMonth() == Month.JANUARY && date.getDayOfMonth() == 1);
    }

    /** Orthodox Christmas Eve / Sochelnik (Jan 6). */
    public static boolean isOrthodoxChristmasEve(LocalDate date) {
        return date.getMonth() == Month.JANUARY && date.getDayOfMonth() == 6;
    }

    /** Orthodox Christmas Day (Jan 7). */
    public static boolean isOrthodoxChristmas(LocalDate date) {
        return date.getMonth() == Month.JANUARY && date.getDayOfMonth() == 7;
    }

    /** Old New Year / Stary Novy God (Jan 13 - Jan 14). */
    public static boolean isOldNewYear(LocalDate date) {
        return date.getMonth() == Month.JANUARY && (date.getDayOfMonth() == 13 || date.getDayOfMonth() == 14);
    }

    /** Kreshchenie / Epiphany plunge window (Jan 18 - Jan 19). */
    public static boolean isKreshchenie(LocalDate date) {
        return date.getMonth() == Month.JANUARY && (date.getDayOfMonth() == 18 || date.getDayOfMonth() == 19);
    }

    /**
     * Orthodox Easter (Paskha) in the Gregorian calendar: Meeus' Julian computus, then the 13-day Julian-Gregorian
     * offset (valid 1900-2099).
     */
    public static LocalDate orthodoxEaster(int year) {
        int a = year % 4, b = year % 7, c = year % 19;
        int d = (19 * c + 15) % 30;
        int e = (2 * a + 4 * b - d + 34) % 7;
        int month = (d + e + 114) / 31;
        int day = (d + e + 114) % 31 + 1;
        return LocalDate.of(year, month, day).plusDays(13);
    }

    /** Maslenitsa (Butter Week, bliny week): the seven days ending on Forgiveness Sunday, seven weeks before Paskha. */
    public static boolean isMaslenitsa(LocalDate date) {
        LocalDate sunday = orthodoxEaster(date.getYear()).minusDays(49);
        return !date.isBefore(sunday.minusDays(6)) && !date.isAfter(sunday);
    }

    /** Bright Week: Paskha and the six days after it (kulich is blessed and shared). */
    public static boolean isEasterWeek(LocalDate date) {
        LocalDate easter = orthodoxEaster(date.getYear());
        return !date.isBefore(easter) && !date.isAfter(easter.plusDays(6));
    }

    /** Christmas Eve, Western (Dec 24) or Orthodox (Jan 6): the evening of kutia and uzvar. */
    public static boolean isAnyChristmasEve(LocalDate date) {
        return isOrthodoxChristmasEve(date) || (date.getMonth() == Month.DECEMBER && date.getDayOfMonth() == 24);
    }

    /** Full Eastern + Western winter season (Dec 1 - Jan 19). */
    public static boolean isWinterSeason(LocalDate date) {
        return date.getMonth() == Month.DECEMBER
                || (date.getMonth() == Month.JANUARY && date.getDayOfMonth() <= 19);
    }
}

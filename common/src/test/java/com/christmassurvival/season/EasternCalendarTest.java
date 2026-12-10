package com.christmassurvival.season;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EasternCalendarTest {
    @AfterEach
    void tearDown() {
        EasternCalendar.clearOverride();
    }

    @Test
    void holidayPredicatesMatchExactDates() {
        assertTrue(EasternCalendar.isNewYearsEve(LocalDate.of(2026, 12, 31)));
        assertTrue(EasternCalendar.isNewYearsEve(LocalDate.of(2027, 1, 1)));
        assertFalse(EasternCalendar.isNewYearsEve(LocalDate.of(2027, 1, 2)));

        assertTrue(EasternCalendar.isOrthodoxChristmasEve(LocalDate.of(2027, 1, 6)));
        assertFalse(EasternCalendar.isOrthodoxChristmasEve(LocalDate.of(2027, 1, 7)));

        assertTrue(EasternCalendar.isOrthodoxChristmas(LocalDate.of(2027, 1, 7)));
        assertTrue(EasternCalendar.isOldNewYear(LocalDate.of(2027, 1, 13)));
        assertTrue(EasternCalendar.isOldNewYear(LocalDate.of(2027, 1, 14)));
        assertFalse(EasternCalendar.isOldNewYear(LocalDate.of(2027, 1, 15)));

        assertTrue(EasternCalendar.isKreshchenie(LocalDate.of(2027, 1, 18)));
        assertTrue(EasternCalendar.isKreshchenie(LocalDate.of(2027, 1, 19)));
        assertFalse(EasternCalendar.isKreshchenie(LocalDate.of(2027, 1, 20)));
    }

    @Test
    void winterModeCoversDec1ThroughJan19() {
        assertTrue(SeasonMode.WINTER.isActiveOn(LocalDate.of(2026, 12, 1)));
        assertTrue(SeasonMode.WINTER.isActiveOn(LocalDate.of(2027, 1, 19)));
        assertFalse(SeasonMode.WINTER.isActiveOn(LocalDate.of(2027, 1, 20)));
        assertFalse(SeasonMode.DECEMBER_ONLY.isActiveOn(LocalDate.of(2027, 1, 19)));
    }

    @Test
    void dateOverrideTakesPrecedence() {
        LocalDate epiphany = LocalDate.of(2027, 1, 19);
        EasternCalendar.setDateOverride(epiphany);
        assertEquals(epiphany, EasternCalendar.today(null));
        EasternCalendar.clearOverride();
        assertNull(EasternCalendar.getDateOverride());
    }
}

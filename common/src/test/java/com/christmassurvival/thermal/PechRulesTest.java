package com.christmassurvival.thermal;

import com.christmassurvival.season.EasternCalendar;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PechRulesTest {
    @Test
    void orthodoxEasterMatchesPublishedDates() {
        assertEquals(LocalDate.of(2021, 5, 2), EasternCalendar.orthodoxEaster(2021));
        assertEquals(LocalDate.of(2022, 4, 24), EasternCalendar.orthodoxEaster(2022));
        assertEquals(LocalDate.of(2023, 4, 16), EasternCalendar.orthodoxEaster(2023));
        assertEquals(LocalDate.of(2024, 5, 5), EasternCalendar.orthodoxEaster(2024));
        assertEquals(LocalDate.of(2025, 4, 20), EasternCalendar.orthodoxEaster(2025));
        assertEquals(LocalDate.of(2026, 4, 12), EasternCalendar.orthodoxEaster(2026));
        assertEquals(LocalDate.of(2027, 5, 2), EasternCalendar.orthodoxEaster(2027));
    }

    @Test
    void maslenitsaIsTheWeekSevenWeeksBeforeEaster() {
        // 2026: Easter April 12, Maslenitsa February 16-22
        assertFalse(EasternCalendar.isMaslenitsa(LocalDate.of(2026, 2, 15)));
        assertTrue(EasternCalendar.isMaslenitsa(LocalDate.of(2026, 2, 16)));
        assertTrue(EasternCalendar.isMaslenitsa(LocalDate.of(2026, 2, 22)));
        assertFalse(EasternCalendar.isMaslenitsa(LocalDate.of(2026, 2, 23)));
        assertTrue(EasternCalendar.isEasterWeek(LocalDate.of(2026, 4, 12)));
        assertTrue(EasternCalendar.isEasterWeek(LocalDate.of(2026, 4, 18)));
        assertFalse(EasternCalendar.isEasterWeek(LocalDate.of(2026, 4, 19)));
        assertTrue(EasternCalendar.isAnyChristmasEve(LocalDate.of(2026, 12, 24)));
        assertTrue(EasternCalendar.isAnyChristmasEve(LocalDate.of(2027, 1, 6)));
    }

    @Test
    void aClosedRoomWarmsAndAnOpenDoorLetsTheWarmthOut() {
        float c = -15f;
        for (int i = 0; i < 90; i++) {   // 3 minutes of a hot stove in a small closed room
            c = PechRules.stepC(c, PechRules.targetC(-15f, 100, RoomScan.Seal.SEALED, 120), RoomScan.Seal.SEALED, 2f);
        }
        assertTrue(PechRules.warm(c), "warm after a few minutes: " + c);
        assertTrue(c <= PechRules.MAX_C + 0.01f);
        float closed = c, open = c;
        for (int i = 0; i < 15; i++) {   // 30 s after the fire went out and the heat dropped
            closed = PechRules.stepC(closed, PechRules.targetC(-15f, 0, RoomScan.Seal.SEALED, 120), RoomScan.Seal.SEALED, 2f);
            open = PechRules.stepC(open, PechRules.targetC(-15f, 0, RoomScan.Seal.LEAKING, 120), RoomScan.Seal.LEAKING, 2f);
        }
        assertTrue(PechRules.warm(closed), "a closed house keeps warm a while");
        assertTrue(open < closed - 5f, "an open door cools it much faster: " + open + " vs " + closed);
        assertTrue(PechRules.targetC(-15f, 100, RoomScan.Seal.TOO_BIG, 1600) < PechRules.WARM_C, "a barn is too big to heat");
        // The hardest frost (after a blizzard, snowy biome, up a hill): an ordinary house still gets warm
        for (int volume : new int[]{150, 300, 500}) {
            assertTrue(PechRules.warm(PechRules.targetC(-23f, 100, RoomScan.Seal.SEALED, volume)), "house of " + volume);
        }
        assertTrue(PechRules.warm(PechRules.targetC(-12f, 100, RoomScan.Seal.SEALED, 1000)), "a big hall in an ordinary frost");
    }

    @Test
    void aBlackBanyaSmokesWhileBurningAndAirsOutThroughTheDoor() {
        float s = 0f;
        for (int i = 0; i < 15; i++) s = BanyaRules.stepSmoke(s, true, false, RoomScan.Seal.SEALED, 2f);
        assertTrue(s >= BanyaRules.SMOKE_CHOKE);
        assertEquals(0f, BanyaRules.stepSmoke(0f, true, true, RoomScan.Seal.SEALED, 2f), "a chimney takes the smoke away");
        float shut = s, aired = s;
        for (int i = 0; i < 10; i++) {
            shut = BanyaRules.stepSmoke(shut, false, false, RoomScan.Seal.SEALED, 2f);
            aired = BanyaRules.stepSmoke(aired, false, false, RoomScan.Seal.LEAKING, 2f);
        }
        assertTrue(shut > BanyaRules.SMOKE_SPOILS, "a shut black banya stays smoky");
        assertTrue(aired < BanyaRules.SMOKE_CLEAR, "open the door and it airs out");
        assertTrue(BanyaRules.blackBanyaGain(1f, true, aired) > 1f);
        assertEquals(1f, BanyaRules.blackBanyaGain(1f, true, shut));
        assertTrue(BanyaRules.stoneCoolTicks(true) > BanyaRules.stoneCoolTicks(false));
    }

    @Test
    void anOpenDoorKeepsABurningBlackBanyaBreathable() {
        float s = 0f;
        for (int i = 0; i < 60; i++) s = BanyaRules.stepSmoke(s, true, false, RoomScan.Seal.LEAKING, 2f);
        assertTrue(s < BanyaRules.SMOKE_CHOKE, "door open while it burns: smoky but no choking: " + s);
        float opened = 100f;
        opened = BanyaRules.stepSmoke(opened, true, false, RoomScan.Seal.LEAKING, 2f);
        assertTrue(opened < 100f, "opening the door of a full black banya lets smoke out");
    }

    @Test
    void stoveSlotsSitInsideTheInterfaceAndDoNotOverlap() {
        int[][] xy = com.christmassurvival.block.PechMenu.SLOT_XY;
        assertEquals(com.christmassurvival.block.PechBlockEntity.SLOTS, xy.length);
        for (int i = 0; i < xy.length; i++) {
            assertTrue(xy[i][0] >= 4 && xy[i][0] + 16 <= com.christmassurvival.block.PechMenu.WIDTH - 4);
            assertTrue(xy[i][1] >= 4 && xy[i][1] + 18 <= com.christmassurvival.block.PechMenu.PLAYER_INV_Y - 12);
            for (int j = 0; j < i; j++) {
                assertTrue(Math.abs(xy[i][0] - xy[j][0]) >= 18 || Math.abs(xy[i][1] - xy[j][1]) >= 18, "slots " + i + "/" + j);
            }
        }
    }
}

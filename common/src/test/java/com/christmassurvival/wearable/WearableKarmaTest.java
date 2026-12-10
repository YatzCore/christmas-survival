package com.christmassurvival.wearable;

import com.christmassurvival.karma.DeedType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WearableKarmaTest {
    private static final WearableKarma.Flags NONE = new WearableKarma.Flags(false, false, false, 0);
    private static final WearableKarma.Flags BEANIE = new WearableKarma.Flags(true, false, false, 0);
    private static final WearableKarma.Flags BADGE = new WearableKarma.Flags(false, true, false, 0);
    private static final WearableKarma.Flags KRAMPUS = new WearableKarma.Flags(false, false, true, 0);
    private static final WearableKarma.Flags SWEATER3 = new WearableKarma.Flags(false, false, false, 3);

    private static int adjust(int delta, DeedType deed, WearableKarma.Flags flags) {
        return WearableKarma.adjust(delta, deed, flags, 0.5f, 1.25f);
    }

    @Test
    void nothingWornChangesNothing() {
        assertEquals(-30, adjust(-30, DeedType.HARM_VILLAGER, NONE));
        assertEquals(10, adjust(10, DeedType.FEED_ANIMAL, NONE));
    }

    @Test
    void beanieHalvesSinsAndGoodDeeds() {
        assertEquals(-15, adjust(-30, DeedType.HARM_VILLAGER, BEANIE));
        assertEquals(5, adjust(10, DeedType.FEED_ANIMAL, BEANIE));
    }

    @Test
    void badgeRaisesTheStakesBothWays() {
        assertEquals(-50, adjust(-40, DeedType.KILL_BABY_ANIMAL, BADGE));
        assertEquals(13, adjust(10, DeedType.FEED_ANIMAL, BADGE));
    }

    @Test
    void krampusRegaliaOnlyScalesSins() {
        assertEquals(-45, adjust(-30, DeedType.HARM_VILLAGER, KRAMPUS));
        assertEquals(10, adjust(10, DeedType.FEED_ANIMAL, KRAMPUS));
    }

    @Test
    void sweaterLayersBoostGoodDeedsOnly() {
        assertEquals(23, adjust(20, DeedType.LEAVE_TREATS, SWEATER3));
        assertEquals(-20, adjust(-20, DeedType.VANDALIZE_VILLAGE, SWEATER3));
    }

    @Test
    void debtAndAdminDeedsAreNeverScaled() {
        WearableKarma.Flags all = new WearableKarma.Flags(true, true, true, 3);
        assertEquals(40, adjust(40, DeedType.DEBT_PAID_COAL, all));
        assertEquals(80, adjust(80, DeedType.DEBT_PAID_RAID, all));
        assertEquals(120, adjust(120, DeedType.DEBT_PAID_KRAMPUS, all));
        assertEquals(-25, adjust(-25, DeedType.MANUAL_ADJUSTMENT, all));
    }

    @Test
    void wearablePenaltiesKeepTheirFixedValue() {
        WearableKarma.Flags all = new WearableKarma.Flags(true, true, true, 3);
        assertEquals(-10, adjust(-10, DeedType.SUSPICIOUS_BEHAVIOR, all));
        assertEquals(-30, adjust(-30, DeedType.IMPERSONATE_SANTA, all));
    }

    @Test
    void roundingNeverFlipsOrZeroesADelta() {
        assertEquals(-1, adjust(-1, DeedType.TRAMPLE_CROPS, BEANIE));
        assertEquals(1, adjust(1, DeedType.FEED_ANIMAL, BEANIE));
        assertEquals(0, adjust(0, DeedType.FEED_ANIMAL, BADGE));
    }

    @Test
    void effectsCombine() {
        WearableKarma.Flags beanieAndBadge = new WearableKarma.Flags(true, true, false, 0);
        assertEquals(-25, adjust(-40, DeedType.KILL_BABY_ANIMAL, beanieAndBadge)); // x0.625
    }
}

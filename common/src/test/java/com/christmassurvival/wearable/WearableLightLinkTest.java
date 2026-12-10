package com.christmassurvival.wearable;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WearableLightLinkTest {
    private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    @Test
    void linksToTheClickedGroup() {
        assertEquals(A, WearableLightLink.nextLink(null, A));
    }

    @Test
    void clickingTheSameGroupAgainUnlinks() {
        assertNull(WearableLightLink.nextLink(A, A));
    }

    @Test
    void clickingAnotherGroupMovesTheLink() {
        assertEquals(B, WearableLightLink.nextLink(A, B));
    }

    @Test
    void anUnlinkedLightClearsTheLink() {
        assertNull(WearableLightLink.nextLink(A, null));
    }
}

package com.christmassurvival.food;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FortunesTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void tableContainsTwelveDistinctFortunesWithValidEffects() {
        assertEquals(12, Fortunes.ALL.length);
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < Fortunes.ALL.length; i++) {
            Fortunes.Fortune f = Fortunes.pick(i);
            assertTrue(ids.add(f.id()), "Duplicate fortune id: " + f.id());
            assertNotNull(f.effect());
            assertTrue(f.durationTicks() > 0);
            assertTrue(f.translationKey().startsWith("message.christmassurvival.fortune."));
        }
        assertEquals(Fortunes.ALL[0], Fortunes.pick(12));
        assertEquals(Fortunes.ALL[11], Fortunes.pick(-1));
    }
}

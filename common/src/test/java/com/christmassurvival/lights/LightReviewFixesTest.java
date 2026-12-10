package com.christmassurvival.lights;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LightReviewFixesTest {
    private static final UUID A = UUID.randomUUID();
    private static final UUID B = UUID.randomUUID();

    @Test
    void mergedRunAdoptsTheOnlyGroup() {
        assertEquals(A, LightLinker.adoptGroup(Arrays.asList(null, A, A, null)));
    }

    @Test
    void mergedRunWithTwoGroupsAdoptsNone() {
        assertNull(LightLinker.adoptGroup(Arrays.asList(A, null, B)));
    }

    @Test
    void unlinkedRunAdoptsNone() {
        assertNull(LightLinker.adoptGroup(Arrays.asList(null, null)));
    }

    @Test
    void ownerSurvivesSaveLoadButNotThePublicTag() {
        LightGroup g = new LightGroup(A);
        g.owner = B;
        assertEquals(B, LightGroup.load(g.save(true)).owner);
        assertNull(LightGroup.load(g.save(false)).owner);
    }

    @Test
    void lockedGroupIsOwnerOnly() {
        LightGroup g = new LightGroup(A);
        g.owner = B;
        assertTrue(g.mayManage(A)); // no password yet: any holder
        g.salt = "s";
        g.passwordHash = LightPassword.hash("pw", "s");
        assertFalse(g.mayManage(A));
        assertTrue(g.mayManage(B));
        g.owner = null; // groups from before owners existed
        assertTrue(g.mayManage(A));
    }
}

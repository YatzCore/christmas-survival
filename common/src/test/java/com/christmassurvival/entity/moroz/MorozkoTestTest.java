package com.christmassurvival.entity.moroz;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MorozkoTestTest {
    @Test
    void threePoliteAnswersPassTrial() {
        MorozkoTest test = new MorozkoTest();
        assertEquals(1, test.round());
        assertTrue(test.answer(true));
        assertEquals(2, test.round());
        assertTrue(test.answer(true));
        assertEquals(3, test.round());
        assertFalse(test.answer(true));
        assertEquals(MorozkoTest.Phase.PASSED, test.phase());
        assertTrue(test.isFinished());
    }

    @Test
    void rudeAnswerHitFleeOrTimeoutFailsAppropriately() {
        MorozkoTest rude = new MorozkoTest();
        rude.answer(true);
        rude.answer(false);
        assertEquals(MorozkoTest.Phase.FAILED_RUDE, rude.phase());

        MorozkoTest hit = new MorozkoTest();
        hit.onSubjectHit();
        assertEquals(MorozkoTest.Phase.FAILED_HIT, hit.phase());

        MorozkoTest fled = new MorozkoTest();
        assertTrue(fled.tick(12.5));
        assertEquals(MorozkoTest.Phase.FAILED_FLED, fled.phase());

        MorozkoTest timeout = new MorozkoTest();
        for (int i = 0; i < MorozkoTest.ANSWER_TIMEOUT_TICKS - 1; i++) {
            assertFalse(timeout.tick(4.0));
        }
        assertTrue(timeout.tick(4.0));
        assertEquals(MorozkoTest.Phase.TIMED_OUT, timeout.phase());
    }
}

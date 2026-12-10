package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class CatchUpBudgetTest {
    private static final long MS = 1_000_000L;

    @Test
    void stopsAfterBudget() {
        AtomicLong clock = new AtomicLong(1000 * MS);
        CatchUpBudget budget = new CatchUpBudget(3 * MS, clock::get);
        for (int i = 0; i < 3; i++) {
            long start = budget.tryBegin();
            assertTrue(start >= 0, "job " + i + " should fit in the budget");
            clock.addAndGet(MS);
            budget.end(start);
        }
        assertEquals(-1L, budget.tryBegin());
        budget.resetTick();
        assertTrue(budget.tryBegin() >= 0);
    }

    @Test
    void overflowDrainsFifoWithoutDuplicates() {
        CatchUpBudget budget = new CatchUpBudget(3 * MS, () -> 0L);
        budget.defer(5);
        budget.defer(7);
        budget.defer(5);
        assertEquals(2, budget.deferredCount());
        assertEquals(5, budget.pollDeferred());
        assertEquals(7, budget.pollDeferred());
        assertEquals(Long.MIN_VALUE, budget.pollDeferred());
    }

    @Test
    void clearDropsDeferred() {
        CatchUpBudget budget = new CatchUpBudget(3 * MS, () -> 0L);
        budget.defer(1);
        budget.defer(2);
        budget.clear();
        assertEquals(0, budget.deferredCount());
        assertEquals(Long.MIN_VALUE, budget.pollDeferred());
    }
}

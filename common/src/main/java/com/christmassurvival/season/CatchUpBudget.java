package com.christmassurvival.season;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.function.LongSupplier;

/**
 * Per-tick time budget for bringing freshly sent chunks up to date, plus the FIFO list of chunks
 * that arrived after the budget ran out (caught up first thing on the following ticks).
 */
public final class CatchUpBudget {
    private final long budgetNanos;
    private final LongSupplier clock;
    private final LinkedHashSet<Long> deferred = new LinkedHashSet<>();
    private long spentNanos = 0L;

    public CatchUpBudget(long budgetNanos, LongSupplier nanoClock) {
        this.budgetNanos = budgetNanos;
        this.clock = nanoClock;
    }

    public void resetTick() {
        spentNanos = 0L;
    }

    /** Start time of a catch-up job, or -1 once this tick's budget is spent. */
    public long tryBegin() {
        if (spentNanos >= budgetNanos) return -1L;
        return clock.getAsLong();
    }

    public void end(long startNanos) {
        spentNanos += Math.max(0L, clock.getAsLong() - startNanos);
    }

    public void defer(long key) {
        deferred.add(key);
    }

    /** Next deferred chunk key in arrival order, or {@link Long#MIN_VALUE} when none are left. */
    public long pollDeferred() {
        Iterator<Long> it = deferred.iterator();
        if (!it.hasNext()) return Long.MIN_VALUE;
        long key = it.next();
        it.remove();
        return key;
    }

    public int deferredCount() {
        return deferred.size();
    }

    public void clear() {
        deferred.clear();
        spentNanos = 0L;
    }
}

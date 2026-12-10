package com.christmassurvival.season;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SnowChunkRingTest {
    private static long key(int x, int z) {
        return (x & 0xffffffffL) | ((z & 0xffffffffL) << 32);
    }

    @Test
    void permutationVisitsEveryColumnOnce() {
        for (long k : new long[]{key(0, 0), key(-7, 13), key(1234, -5678)}) {
            Set<Integer> cols = new HashSet<>();
            for (int step = 0; step < 256; step++) {
                int c = SnowChunkRing.columnIndex(k, step);
                assertTrue(c >= 0 && c < 256);
                cols.add(c);
            }
            assertEquals(256, cols.size());
        }
    }

    @Test
    void neighbourChunksStartAtDifferentColumns() {
        assertNotEquals(SnowChunkRing.columnIndex(key(0, 0), 0), SnowChunkRing.columnIndex(key(1, 0), 0));
    }

    @Test
    void lapVisitsEveryEntryOnce() {
        SnowChunkRing ring = new SnowChunkRing();
        Random rng = new Random(1);
        for (int i = 0; i < 50; i++) ring.add(key(i, 0), 0, rng);
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < 50; i++) seen.add(ring.next().key);
        assertEquals(50, seen.size());
    }

    @Test
    void insertionOrderIsShuffled() {
        SnowChunkRing ring = new SnowChunkRing();
        Random rng = new Random(42);
        for (int i = 0; i < 100; i++) ring.add(i, 0, rng);
        List<Long> lap = new ArrayList<>();
        for (int i = 0; i < 100; i++) lap.add(ring.next().key);
        List<Long> sorted = new ArrayList<>(lap);
        sorted.sort(Long::compare);
        assertNotEquals(sorted, lap);
    }

    @Test
    void addIsIdempotent() {
        SnowChunkRing ring = new SnowChunkRing();
        Random rng = new Random(3);
        assertTrue(ring.add(9L, 0, rng));
        assertFalse(ring.add(9L, 5, rng));
        assertEquals(1, ring.size());
        assertTrue(ring.contains(9L));
    }

    @Test
    void removeLastDoesNotSkip() {
        SnowChunkRing ring = new SnowChunkRing();
        Random rng = new Random(7);
        for (int i = 0; i < 10; i++) ring.add(i, 0, rng);
        // One lap, removing every 3rd entry returned
        Set<Long> removed = new HashSet<>();
        for (int i = 1; i <= 10; i++) {
            SnowChunkRing.Entry e = ring.next();
            if (i % 3 == 0) {
                removed.add(e.key);
                ring.removeLast();
            }
        }
        assertEquals(10 - removed.size(), ring.size());
        // Every following lap returns each survivor exactly once
        for (int lap = 0; lap < 3; lap++) {
            Map<Long, Integer> counts = new HashMap<>();
            for (int i = 0; i < ring.size(); i++) counts.merge(ring.next().key, 1, Integer::sum);
            assertEquals(ring.size(), counts.size());
            counts.forEach((k, n) -> {
                assertEquals(1, n);
                assertFalse(removed.contains(k));
            });
        }
    }

    @Test
    void removeLastMidLapStillVisitsEveryoneThatLap() {
        SnowChunkRing ring = new SnowChunkRing();
        Random rng = new Random(11);
        for (int i = 0; i < 6; i++) ring.add(i, 0, rng);
        Set<Long> seen = new HashSet<>();
        SnowChunkRing.Entry first = ring.next();
        seen.add(first.key);
        ring.removeLast();
        for (int i = 0; i < 5; i++) seen.add(ring.next().key);
        assertEquals(6, seen.size());
    }

    @Test
    void clearEmptiesRing() {
        SnowChunkRing ring = new SnowChunkRing();
        ring.add(1L, 0, new Random(0));
        ring.clear();
        assertEquals(0, ring.size());
        assertNull(ring.next());
        assertFalse(ring.contains(1L));
    }

    @Test
    void inAnyViewChecksEveryPlayer() {
        int[] xs = {0, 100};
        int[] zs = {0, 0};
        assertTrue(SnowChunkRing.inAnyView(95, 0, xs, zs, 10));
        assertFalse(SnowChunkRing.inAnyView(50, 0, xs, zs, 10));
        assertTrue(SnowChunkRing.inAnyView(7, 7, xs, zs, 10));
        assertFalse(SnowChunkRing.inAnyView(8, 8, xs, zs, 10));
    }

    @Test
    void addRecordsIceStartEpoch() {
        SnowChunkRing ring = new SnowChunkRing();
        assertTrue(ring.add(key(3, 4), 105, 17, new Random(1)));
        SnowChunkRing.Entry e = ring.next();
        assertEquals(105, e.startEpoch);
        assertEquals(17, e.iceStartEpoch);
        assertFalse(e.snowSkipped);
        assertFalse(ring.add(key(3, 4), 1, 2, new Random(1)));
    }
}

package com.christmassurvival.season;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * Shuffled ring of in-view chunk keys for the world-wide snow scheduler. Chunks are inserted at
 * random positions so there is no centre-outward front, and every chunk is visited once per lap.
 * Each entry walks its 256 columns in a permutation started at a per-chunk hashed offset, so
 * neighbouring chunks are never in step.
 */
public final class SnowChunkRing {
    public static final class Entry {
        public final long key;
        /** Next permutation step, 0..256 (256 = cycle complete). */
        public int cursor;
        /** Global target epoch when the current 256-column cycle started. */
        public int startEpoch;
        /** Global target ice epoch when the current 256-column cycle started. */
        public int iceStartEpoch;
        /** Some step of the current cycle visited columns for ice only (no snow work). */
        public boolean snowSkipped;
        /** Some step of the current cycle met an ice cell that could still advance. */
        public boolean icePending;
        /** Some step of the current cycle saw engine ice that may still retreat (season off). */
        public boolean iceSeen;

        Entry(long key, int startEpoch, int iceStartEpoch) {
            this.key = key;
            this.startEpoch = startEpoch;
            this.iceStartEpoch = iceStartEpoch;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Map<Long, Entry> byKey = new HashMap<>();
    private int pos = 0;
    private int last = -1;

    public boolean add(long key, int startEpoch, RandomGenerator rng) {
        return add(key, startEpoch, 0, rng);
    }

    public boolean add(long key, int startEpoch, int iceStartEpoch, RandomGenerator rng) {
        if (byKey.containsKey(key)) return false;
        Entry e = new Entry(key, startEpoch, iceStartEpoch);
        byKey.put(key, e);
        entries.add(e);
        int j = rng.nextInt(entries.size());
        int end = entries.size() - 1;
        if (j != end) {
            entries.set(end, entries.get(j));
            entries.set(j, e);
        }
        return true;
    }

    /** Returns the next entry, wrapping around; null when empty. */
    public Entry next() {
        if (entries.isEmpty()) return null;
        if (pos >= entries.size()) pos = 0;
        last = pos;
        return entries.get(pos++);
    }

    /** Removes the entry most recently returned by {@link #next()} without skipping any other entry. */
    public void removeLast() {
        if (last < 0 || last >= entries.size()) return;
        Entry removed = entries.get(last);
        byKey.remove(removed.key);
        int end = entries.size() - 1;
        if (last != end) {
            entries.set(last, entries.get(end));
        }
        entries.remove(end);
        // The moved tail entry has not been visited this lap yet: return it next.
        pos = last;
        last = -1;
    }

    public int size() {
        return entries.size();
    }

    public boolean contains(long key) {
        return byKey.containsKey(key);
    }

    public void clear() {
        entries.clear();
        byKey.clear();
        pos = 0;
        last = -1;
    }

    /** Column (lz * 16 + lx) for a chunk's permutation step; visits all 256 columns once per 256 steps. */
    public static int columnIndex(long key, int step) {
        return ((step + offset(key)) * 73 + 19) & 255;
    }

    private static int offset(long key) {
        long h = key;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (int) (h & 255);
    }

    /** True if chunk (cx, cz) is within {@code radius} chunks (circular) of any player. */
    public static boolean inAnyView(int cx, int cz, int[] playerChunkXs, int[] playerChunkZs, int radius) {
        int r2 = radius * radius;
        for (int i = 0; i < playerChunkXs.length; i++) {
            int dx = cx - playerChunkXs[i];
            int dz = cz - playerChunkZs[i];
            if (dx * dx + dz * dz <= r2) return true;
        }
        return false;
    }
}

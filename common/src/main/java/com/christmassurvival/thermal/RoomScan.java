package com.christmassurvival.thermal;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the air a banya stove heats: a bounded flood fill from the stove through every cell steam can pass
 * (air, open doors, banya furniture...). If the fill closes up inside its box the room is sealed; if it reaches the
 * edge of the box (a hole, an open door to the outside) the room leaks; if it fills more than the cap before closing,
 * the room is too big to hold steam. Pure: the world is read through {@link Cells}, so it is unit-tested.
 */
public final class RoomScan {
    /** Furthest a banya room may reach from its stove, across and down / up. */
    public static final int RADIUS = 8, DOWN = 3, UP = 6;
    /** Most air cells a sealed room may hold (about 8 x 8 x 8). */
    public static final int CAP = 512;
    private static final int[][] DIRS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int MAX_LEAKS = 24;

    private RoomScan() {}

    public enum Seal { SEALED, LEAKING, TOO_BIG }

    /** How the scan sees the world. */
    public interface Cells {
        /** False for cells in unloaded chunks: those are never read and count as an opening. */
        boolean loaded(int x, int y, int z);

        /** Steam can pass through this cell (air, an open door, a bench...). */
        boolean conducts(int x, int y, int z);

        /** An open door, trapdoor or gate: where steam pours out when the room leaks. Only asked of room cells. */
        default boolean opening(int x, int y, int z) {
            return false;
        }
    }

    /** One way out of the room: the room cell and the direction the steam escapes in. */
    public record Leak(int x, int y, int z, int dx, int dy, int dz) {}

    public static final class Result {
        public final Seal seal;
        private final LongOpenHashSet cells;
        /** The same cells in fill order (nearest the stove first), for picking random spots. */
        public final long[] order;
        /** Cells with no room cell above them: the ceiling, where steam gathers and condensation drips. */
        public final long[] ceiling;
        public final List<Leak> leaks;
        /** Open doors, trapdoors and gates inside the room. */
        public final long[] openings;
        public final int topY;
        public final int minX, maxX, minY, maxY, minZ, maxZ;

        Result(Seal seal, LongOpenHashSet cells, LongArrayList order, List<Leak> leaks, LongArrayList openings) {
            this.seal = seal;
            this.openings = openings.toLongArray();
            this.cells = cells;
            this.order = order.toLongArray();
            this.leaks = List.copyOf(leaks);
            LongArrayList top = new LongArrayList();
            int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
            for (long c : this.order) {
                int x = x(c), y = y(c), z = z(c);
                if (x < minX) minX = x;
                if (x > maxX) maxX = x;
                if (y < minY) minY = y;
                if (y > maxY) maxY = y;
                if (z < minZ) minZ = z;
                if (z > maxZ) maxZ = z;
                if (!cells.contains(pack(x, y + 1, z))) top.add(c);
            }
            this.ceiling = top.toLongArray();
            this.minX = minX;
            this.maxX = maxX;
            this.minY = minY;
            this.maxY = maxY;
            this.minZ = minZ;
            this.maxZ = maxZ;
            this.topY = maxY;
        }

        public boolean contains(int x, int y, int z) {
            return cells.contains(pack(x, y, z));
        }

        public int volume() {
            return order.length;
        }

        public boolean sealed() {
            return seal == Seal.SEALED;
        }
    }

    public static Result scan(int sx, int sy, int sz, Cells world) {
        return scan(sx, sy, sz, world, RADIUS, DOWN, UP, CAP);
    }

    public static Result scan(int sx, int sy, int sz, Cells world, int radius, int down, int up, int cap) {
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayList order = new LongArrayList();
        List<Leak> leaks = new ArrayList<>();
        LongArrayList openings = new LongArrayList();
        boolean leaking = false, tooBig = false;
        long start = pack(sx, sy, sz);
        seen.add(start);
        order.add(start);
        for (int i = 0; i < order.size(); i++) {
            long c = order.getLong(i);
            int x = x(c), y = y(c), z = z(c);
            for (int[] d : DIRS) {
                int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                long n = pack(nx, ny, nz);
                if (seen.contains(n)) continue;
                boolean inBox = Math.abs(nx - sx) <= radius && Math.abs(nz - sz) <= radius && ny >= sy - down && ny <= sy + up;
                boolean loaded = world.loaded(nx, ny, nz);
                if (loaded && !world.conducts(nx, ny, nz)) continue;   // a wall
                if (!inBox || !loaded) {                                // open to the world beyond
                    leaking = true;
                    if (leaks.size() < MAX_LEAKS) leaks.add(new Leak(x, y, z, d[0], d[1], d[2]));
                    continue;
                }
                seen.add(n);
                order.add(n);
                if (openings.size() < MAX_LEAKS && world.opening(nx, ny, nz)) openings.add(n);
                if (order.size() > cap) {
                    tooBig = true;
                    break;
                }
            }
            if (tooBig) break;
        }
        Seal seal = leaking ? Seal.LEAKING : tooBig ? Seal.TOO_BIG : Seal.SEALED;
        return new Result(seal, seen, order, leaks, openings);
    }

    /**
     * Where a sealed room broke open: the first cell of the new fill that the sealed room did not have (the fill runs
     * outward from the stove, so that is the opened door, the broken wall block or the hole in the roof), with the
     * direction out of the old room. Null if the new fill has nothing new.
     */
    public static Leak breach(Result sealedBefore, Result now) {
        for (long c : now.order) {
            if (sealedBefore.cells.contains(c)) continue;
            int x = x(c), y = y(c), z = z(c);
            for (int[] d : DIRS) {
                if (sealedBefore.contains(x - d[0], y - d[1], z - d[2])) return new Leak(x, y, z, d[0], d[1], d[2]);
            }
            return new Leak(x, y, z, 0, 1, 0);
        }
        return null;
    }

    // 26 bits x, 12 bits y, 26 bits z: same ranges as BlockPos
    public static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFFL);
    }

    public static int x(long p) {
        return (int) (p >> 38);
    }

    public static int y(long p) {
        return (int) (p << 26 >> 52);
    }

    public static int z(long p) {
        return (int) (p << 38 >> 38);
    }
}

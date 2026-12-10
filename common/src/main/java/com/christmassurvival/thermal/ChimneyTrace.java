package com.christmassurvival.thermal;

/**
 * Where a stove's smoke goes (pure, so it is unit-tested). It follows the chimney blocks standing on the flue: straight
 * up, or sideways where the chimney turns, until the chimney ends. The smoke leaves at the top if that is open; a
 * capped chimney or a block laid right on the flue sends it back into the room, and so does a flue under a roof with
 * no chimney at all.
 */
public final class ChimneyTrace {
    private ChimneyTrace() {}

    /** Longest chimney followed, and the most sideways steps in it. */
    public static final int MAX_LENGTH = 48, MAX_SIDEWAYS = 8;

    public interface Cells {
        boolean loaded(int x, int y, int z);

        boolean chimney(int x, int y, int z);

        /** Smoke passes (not a full block). */
        boolean open(int x, int y, int z);

        /** Open to the sky (no roof above). */
        boolean sky(int x, int y, int z);
    }

    public enum Draught {
        /** No chimney, but the flue is under the open sky: smoke rises straight away. */
        OUTDOORS(true),
        /** Up a chimney and out of its open top. */
        CHIMNEY(true),
        /** No chimney under a roof: the stove smokes into the room. */
        NONE(false),
        /** The chimney or the flue is capped: smoke comes back out of the mouth. */
        BLOCKED(false);

        public final boolean good;

        Draught(boolean good) {
            this.good = good;
        }
    }

    /**
     * {@code exit} is the last cell the smoke is in (the flue itself without a chimney); it leaves above it.
     * {@code path} holds the chimney cells it went through, from the flue up, as x, y, z triples.
     */
    public record Result(Draught draught, int exitX, int exitY, int exitZ, int length, int[] path) {
        public Result(Draught draught, int exitX, int exitY, int exitZ, int length) {
            this(draught, exitX, exitY, exitZ, length, new int[0]);
        }

        public int cells() {
            return path.length / 3;
        }
    }

    public static Result trace(int fx, int fy, int fz, Cells c) {
        int x = fx, y = fy + 1, z = fz;
        if (!c.loaded(x, y, z)) return new Result(Draught.OUTDOORS, fx, fy, fz, 0);
        if (!c.chimney(x, y, z)) {
            if (!c.open(x, y, z)) return new Result(Draught.BLOCKED, fx, fy, fz, 0);
            return new Result(c.sky(x, y, z) ? Draught.OUTDOORS : Draught.NONE, fx, fy, fz, 0);
        }
        int length = 1, sideways = 0;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        seen.add(key(x, y, z));
        java.util.List<int[]> path = new java.util.ArrayList<>();
        path.add(new int[]{x, y, z});
        int[][] around = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        while (length < MAX_LENGTH) {
            if (c.loaded(x, y + 1, z) && c.chimney(x, y + 1, z)) {
                y++;
            } else {
                boolean moved = false;
                if (sideways < MAX_SIDEWAYS) {
                    for (int[] d : around) {
                        int nx = x + d[0], nz = z + d[1];
                        if (seen.contains(key(nx, y, nz)) || !c.loaded(nx, y, nz) || !c.chimney(nx, y, nz)) continue;
                        x = nx;
                        z = nz;
                        sideways++;
                        moved = true;
                        break;
                    }
                }
                if (!moved) break;
            }
            seen.add(key(x, y, z));
            path.add(new int[]{x, y, z});
            length++;
        }
        boolean open = !c.loaded(x, y + 1, z) || (!c.chimney(x, y + 1, z) && c.open(x, y + 1, z));
        int[] flat = new int[path.size() * 3];
        for (int i = 0; i < path.size(); i++) System.arraycopy(path.get(i), 0, flat, i * 3, 3);
        return new Result(open ? Draught.CHIMNEY : Draught.BLOCKED, x, y, z, length, flat);
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
    }
}

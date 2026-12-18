package com.christmassurvival.sculpt;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Pure 16x16x16 voxel grid (512 bytes as {@code long[64]}) supporting 3D DDA pixel raycasting,
 * brush masks, exact collision shapes and greedy face meshing.
 */
public final class VoxelGrid {
    public static final int SIZE = 16;
    public static final int TOTAL_VOXELS = SIZE * SIZE * SIZE;
    public static final int WORDS = TOTAL_VOXELS / 64; // 64 longs

    public record Hit(int x, int y, int z, Direction face) {}

    /**
     * One axis-aligned exposed face rectangle merged via greedy meshing.
     * In each face's local frame (u0..u1, v0..v1 in [0..16]) and orthogonal coordinate slice in [0..16]:
     * <ul>
     *     <li>DOWN/UP:   u=X, v=Z, slice=Y (0..16, quad lies at y=slice)</li>
     *     <li>NORTH/SOUTH: u=X, v=Y, slice=Z (0..16, quad lies at z=slice)</li>
     *     <li>WEST/EAST: u=Z, v=Y, slice=X (0..16, quad lies at x=slice)</li>
     * </ul>
     */
    public record FaceQuad(Direction face, int u0, int v0, int u1, int v1, int slice, int surface) {
        public FaceQuad(Direction face, int u0, int v0, int u1, int v1, int slice) {
            this(face, u0, v0, u1, v1, slice, -1);
        }

        public boolean glowing() {
            return surface > 0xFFFFFF;
        }

        // X cross Z points down, X cross Y south, Z cross Y west. Reverse the other three faces.
        private int corner(int index) {
            return switch (face) {
                case DOWN, SOUTH, WEST -> index;
                default -> (4 - index) & 3;
            };
        }

        public int u(int vertex) {
            int i = corner(vertex);
            return i == 1 || i == 2 ? u1 : u0;
        }

        public int v(int vertex) {
            return corner(vertex) >= 2 ? v1 : v0;
        }
    }

    private final long[] words = new long[WORDS];

    public VoxelGrid(boolean filled) {
        if (filled) {
            Arrays.fill(words, -1L);
        }
    }

    public static VoxelGrid fromRaw(@Nullable long[] data) {
        VoxelGrid g = new VoxelGrid(false);
        if (data != null) {
            System.arraycopy(data, 0, g.words, 0, Math.min(data.length, WORDS));
        }
        return g;
    }

    public long[] rawCopy() {
        return words.clone();
    }

    public VoxelGrid copy() {
        return fromRaw(words);
    }

    static int index(int x, int y, int z) {
        return (y << 8) | (z << 4) | x;
    }

    public static boolean inBounds(int x, int y, int z) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE && z >= 0 && z < SIZE;
    }

    public boolean get(int x, int y, int z) {
        if (!inBounds(x, y, z)) return false;
        return getIndex(index(x, y, z));
    }

    boolean getIndex(int idx) {
        return ((words[idx >>> 6] >>> (idx & 63)) & 1L) != 0L;
    }

    public boolean set(int x, int y, int z, boolean value) {
        if (!inBounds(x, y, z)) return false;
        int idx = index(x, y, z);
        int w = idx >>> 6;
        long bit = 1L << (idx & 63);
        boolean was = (words[w] & bit) != 0L;
        if (was == value) return false;
        if (value) words[w] |= bit;
        else words[w] &= ~bit;
        return true;
    }

    public boolean isEmpty() {
        for (long w : words) {
            if (w != 0L) return false;
        }
        return true;
    }

    public boolean isFull() {
        for (long w : words) {
            if (w != -1L) return false;
        }
        return true;
    }

    public int filledCount() {
        int count = 0;
        for (long w : words) count += Long.bitCount(w);
        return count;
    }

    /** A stamp contains only changed cells, so the same mask can also undo the stroke. */
    public VoxelGrid toggled(VoxelGrid stamp) {
        VoxelGrid next = new VoxelGrid(false);
        for (int i = 0; i < WORDS; i++) next.words[i] = words[i] ^ stamp.words[i];
        return next;
    }

    public boolean applyBrush(int cx, int cy, int cz, int brushSize, boolean fill) {
        int size = (brushSize == 2 || brushSize == 4) ? brushSize : 1;
        int lo = -(size / 2);
        int hi = lo + size;
        boolean changed = false;
        for (int dy = lo; dy < hi; dy++) {
            for (int dz = lo; dz < hi; dz++) {
                for (int dx = lo; dx < hi; dx++) {
                    if (set(cx + dx, cy + dy, cz + dz, fill)) {
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    /**
     * Exact 3D DDA raycast in block-local coordinates {@code [0..1]}.
     * Tests the segment starting slightly before entry or inside the unit cube up to {@code maxLocalDist}.
     */
    @Nullable
    public Hit raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxLocalDist) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-8) return null;
        double ndx = dx / len, ndy = dy / len, ndz = dz / len;

        // Move ray into [0..16] voxel coordinates
        double px = ox * SIZE, py = oy * SIZE, pz = oz * SIZE;
        double maxV = maxLocalDist * SIZE;

        // Intersect ray with [0, 16]^3 AABB so starting outside finds exact entry face
        double tMin = 0.0;
        double tMax = maxV;
        Direction entryFace = Direction.UP;

        double[][] axes = {{px, ndx}, {py, ndy}, {pz, ndz}};
        Direction[] negFaces = {Direction.WEST, Direction.DOWN, Direction.NORTH};
        Direction[] posFaces = {Direction.EAST, Direction.UP, Direction.SOUTH};
        for (int a = 0; a < 3; a++) {
            double p = axes[a][0], d = axes[a][1];
            if (Math.abs(d) < 1e-9) {
                if (p < 0.0 || p > SIZE) return null;
            } else {
                double t1 = (0.0 - p) / d;
                double t2 = (SIZE - p) / d;
                Direction f1 = negFaces[a];
                Direction f2 = posFaces[a];
                if (t1 > t2) {
                    double tmp = t1; t1 = t2; t2 = tmp;
                    Direction tf = f1; f1 = f2; f2 = tf;
                }
                if (t1 > tMin) {
                    tMin = t1;
                    entryFace = f1;
                }
                if (t2 < tMax) {
                    tMax = t2;
                }
                if (tMin > tMax) return null;
            }
        }

        double eps = 1e-4;
        double startT = Math.max(0.0, tMin) + eps;
        if (startT > tMax) return null;

        double sx = px + ndx * startT;
        double sy = py + ndy * startT;
        double sz = pz + ndz * startT;

        int vx = clampVoxel((int) Math.floor(sx));
        int vy = clampVoxel((int) Math.floor(sy));
        int vz = clampVoxel((int) Math.floor(sz));

        if (get(vx, vy, vz)) {
            return new Hit(vx, vy, vz, tMin > 0.0 ? entryFace : nearestFaceFromDir(ndx, ndy, ndz));
        }

        int stepX = ndx > 0 ? 1 : (ndx < 0 ? -1 : 0);
        int stepY = ndy > 0 ? 1 : (ndy < 0 ? -1 : 0);
        int stepZ = ndz > 0 ? 1 : (ndz < 0 ? -1 : 0);

        double tDeltaX = stepX != 0 ? Math.abs(1.0 / ndx) : Double.POSITIVE_INFINITY;
        double tDeltaY = stepY != 0 ? Math.abs(1.0 / ndy) : Double.POSITIVE_INFINITY;
        double tDeltaZ = stepZ != 0 ? Math.abs(1.0 / ndz) : Double.POSITIVE_INFINITY;

        double tMaxX = stepX > 0 ? (vx + 1 - sx) / ndx : (stepX < 0 ? (vx - sx) / ndx : Double.POSITIVE_INFINITY);
        double tMaxY = stepY > 0 ? (vy + 1 - sy) / ndy : (stepY < 0 ? (vy - sy) / ndy : Double.POSITIVE_INFINITY);
        double tMaxZ = stepZ > 0 ? (vz + 1 - sz) / ndz : (stepZ < 0 ? (vz - sz) / ndz : Double.POSITIVE_INFINITY);

        double limit = tMax - startT;
        for (int iter = 0; iter < 64; iter++) {
            // Cross tied axes together. A ray on a shared edge must not hit a cell it only grazes.
            double time = Math.min(tMaxX, Math.min(tMaxY, tMaxZ));
            if (time > limit) break;
            Direction hitFace = tMaxX == time ? (stepX > 0 ? Direction.WEST : Direction.EAST)
                    : tMaxY == time ? (stepY > 0 ? Direction.DOWN : Direction.UP)
                    : (stepZ > 0 ? Direction.NORTH : Direction.SOUTH);
            if (tMaxX <= time + 1e-9) { vx += stepX; tMaxX += tDeltaX; }
            if (tMaxY <= time + 1e-9) { vy += stepY; tMaxY += tDeltaY; }
            if (tMaxZ <= time + 1e-9) { vz += stepZ; tMaxZ += tDeltaZ; }
            if (!inBounds(vx, vy, vz)) break;
            if (get(vx, vy, vz)) {
                return new Hit(vx, vy, vz, hitFace);
            }
        }
        return null;
    }

    private static int clampVoxel(int v) {
        return Math.max(0, Math.min(SIZE - 1, v));
    }

    private static Direction nearestFaceFromDir(double dx, double dy, double dz) {
        double ax = Math.abs(dx), ay = Math.abs(dy), az = Math.abs(dz);
        if (ay >= ax && ay >= az) return dy > 0 ? Direction.DOWN : Direction.UP;
        if (ax >= az) return dx > 0 ? Direction.WEST : Direction.EAST;
        return dz > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    /** Greedy face mesher merging coplanar exposed 1/16 pixel faces into minimal quads. */
    public List<FaceQuad> buildGreedyQuads() {
        return buildGreedyQuads(null);
    }

    public List<FaceQuad> buildGreedyQuads(@Nullable VoxelGrid[] neighbors) {
        return buildGreedyQuads(neighbors, SculpturePaint.EMPTY);
    }

    public List<FaceQuad> buildGreedyQuads(@Nullable VoxelGrid[] neighbors, SculpturePaint paint) {
        List<FaceQuad> quads = new ArrayList<>();
        int[] mask = new int[SIZE * SIZE];

        for (Direction face : Direction.values()) {
            for (int depth = 0; depth < SIZE; depth++) {
                Arrays.fill(mask, 0);
                for (int v = 0; v < SIZE; v++) {
                    for (int u = 0; u < SIZE; u++) {
                        int x, y, z;
                        switch (face) {
                            case DOWN, UP -> { x = u; y = depth; z = v; }
                            case NORTH, SOUTH -> { x = u; y = v; z = depth; }
                            default -> { x = depth; y = v; z = u; } // WEST, EAST
                        }
                        if (!get(x, y, z)) continue;
                        int nx = x + face.getStepX();
                        int ny = y + face.getStepY();
                        int nz = z + face.getStepZ();
                        if (!inBounds(nx, ny, nz) && neighbors != null) {
                            VoxelGrid adjacent = neighbors[face.ordinal()];
                            if (adjacent != null && adjacent.get(nx & 15, ny & 15, nz & 15)) continue;
                        }
                        if (!get(nx, ny, nz)) {
                            mask[v * SIZE + u] = paint.surface(x, y, z);
                        }
                    }
                }

                int sliceCoord = (face.getAxisDirection() == Direction.AxisDirection.POSITIVE) ? depth + 1 : depth;
                for (int v = 0; v < SIZE; v++) {
                    for (int u = 0; u < SIZE; ) {
                        int i = v * SIZE + u;
                        int surface = mask[i];
                        if (surface == 0) {
                            u++;
                            continue;
                        }
                        int w = 1;
                        while (u + w < SIZE && mask[v * SIZE + (u + w)] == surface) {
                            w++;
                        }
                        int h = 1;
                        outer:
                        while (v + h < SIZE) {
                            for (int k = 0; k < w; k++) {
                                if (mask[(v + h) * SIZE + (u + k)] != surface) break outer;
                            }
                            h++;
                        }
                        for (int dy = 0; dy < h; dy++) {
                            for (int dx = 0; dx < w; dx++) {
                                mask[(v + dy) * SIZE + (u + dx)] = 0;
                            }
                        }
                        quads.add(new FaceQuad(face, u, v, u + w, v + h, sliceCoord, surface));
                        u += w;
                    }
                }
            }
        }
        return quads;
    }
}

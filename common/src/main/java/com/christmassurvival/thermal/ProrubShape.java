package com.christmassurvival.thermal;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * Pure detector for a '+' cross-shaped ice-hole (prorub) cut into lake/thin/gorka ice.
 */
public final class ProrubShape {
    public static final int MAX_ARM = 4;
    private static final int GRID_RADIUS = 5;
    private static final int GRID_SIZE = GRID_RADIUS * 2 + 1;

    private ProrubShape() {}

    /**
     * Grid cell values: 'W' = open water, 'I' = ice, anything else = land/other.
     * Checks whether (cx, cy) sits inside a valid cross-shaped water opening surrounded by ice.
     */
    public static boolean isCrossProrub(char[][] grid, int cx, int cy) {
        if (grid == null || cy < 0 || cy >= grid.length || cx < 0 || cx >= grid[cy].length) return false;
        if (grid[cy][cx] != 'W') return false;

        // Try each cell in a 3x3 neighborhood around (cx, cy) as potential cross center so plunging
        // into any arm of the cross still counts.
        for (int dy = -MAX_ARM; dy <= MAX_ARM; dy++) {
            for (int dx = -MAX_ARM; dx <= MAX_ARM; dx++) {
                if (dx != 0 && dy != 0) continue; // must lie on a cardinal axis from center
                int ox = cx + dx;
                int oy = cy + dy;
                if (isCrossCenteredAt(grid, ox, oy)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isCrossCenteredAt(char[][] grid, int ox, int oy) {
        int h = grid.length;
        if (oy < 1 || oy >= h - 1) return false;
        int w = grid[oy].length;
        if (ox < 1 || ox >= w - 1) return false;
        if (grid[oy][ox] != 'W') return false;

        // Four diagonal corners around center must be ice so a 3x3 square pond doesn't pass as a cross
        if (cell(grid, ox - 1, oy - 1) != 'I'
                || cell(grid, ox + 1, oy - 1) != 'I'
                || cell(grid, ox - 1, oy + 1) != 'I'
                || cell(grid, ox + 1, oy + 1) != 'I') {
            return false;
        }

        int totalWater = 1;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int arm = 0;
            for (int step = 1; step <= MAX_ARM; step++) {
                char c = cell(grid, ox + d[0] * step, oy + d[1] * step);
                if (c == 'W') {
                    arm++;
                    // Side cells along extended arm must also be ice (not an open ocean/lake)
                    int sx = -d[1], sy = d[0];
                    if (cell(grid, ox + d[0] * step + sx, oy + d[1] * step + sy) != 'I'
                            || cell(grid, ox + d[0] * step - sx, oy + d[1] * step - sy) != 'I') {
                        return false;
                    }
                } else {
                    break;
                }
            }
            if (arm < 1) return false;
            // Arm tip beyond water must be bounded by ice
            if (cell(grid, ox + d[0] * (arm + 1), oy + d[1] * (arm + 1)) != 'I') {
                return false;
            }
            totalWater += arm;
        }
        return totalWater >= 5;
    }

    private static char cell(char[][] grid, int x, int y) {
        if (y < 0 || y >= grid.length || x < 0 || x >= grid[y].length) return ' ';
        return grid[y][x];
    }

    public static boolean isCrossProrub(Level level, BlockPos playerPos) {
        // Check water level at player feet or 1 block below (in case waist-deep)
        for (int yOff : new int[]{0, 1, -1}) {
            BlockPos probe = playerPos.offset(0, yOff, 0);
            if (!isWaterCell(level, probe)) continue;
            // Ensure this is the surface of the water (air/snow/empty above)
            if (isWaterCell(level, probe.above())) continue;

            char[][] grid = new char[GRID_SIZE][GRID_SIZE];
            for (int dz = -GRID_RADIUS; dz <= GRID_RADIUS; dz++) {
                for (int dx = -GRID_RADIUS; dx <= GRID_RADIUS; dx++) {
                    BlockPos p = probe.offset(dx, 0, dz);
                    if (isWaterCell(level, p)) {
                        grid[dz + GRID_RADIUS][dx + GRID_RADIUS] = 'W';
                    } else if (isIceCell(level.getBlockState(p))) {
                        grid[dz + GRID_RADIUS][dx + GRID_RADIUS] = 'I';
                    } else {
                        grid[dz + GRID_RADIUS][dx + GRID_RADIUS] = ' ';
                    }
                }
            }
            if (isCrossProrub(grid, GRID_RADIUS, GRID_RADIUS)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWaterCell(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        return st.is(Blocks.WATER) || st.getFluidState().is(Fluids.WATER);
    }

    public static boolean isIceCell(BlockState state) {
        return state.is(BlockTags.ICE) || state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
    }
}

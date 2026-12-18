package com.christmassurvival.sculpt;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum PaintBrush {
    POINT, SQUARE, ROUND, FILL, ALL;

    public Component label() {
        return Component.translatable("brush.christmassurvival." + name().toLowerCase(Locale.ROOT));
    }

    public PaintBrush cycle(int step) {
        return values()[Math.floorMod(ordinal() + step, values().length)];
    }

    /** Local brushes touch exposed pixels on the picked plane. Fill stays inside a connected colour region. */
    public VoxelGrid mask(VoxelGrid grid, SculpturePaint paint, VoxelGrid.Hit hit) {
        var mask = new VoxelGrid(false);
        int x = hit.x(), y = hit.y(), z = hit.z();
        Direction face = hit.face();
        if (!exposed(grid, face, x, y, z)) return mask;
        if (this == ALL) return grid;
        if (this == FILL) {
            int[] queue = new int[256];
            int count = 1;
            queue[0] = VoxelGrid.index(x, y, z);
            mask.set(x, y, z, true);
            Pigment target = paint.get(x, y, z);
            var sides = Direction.values();
            for (int i = 0; i < count; i++) {
                int cell = queue[i];
                for (Direction side : sides) {
                    if (side.getAxis() == face.getAxis()) continue;
                    int a = (cell & 15) + side.getStepX();
                    int b = (cell >> 8) + side.getStepY();
                    int c = (cell >> 4 & 15) + side.getStepZ();
                    if (!mask.get(a, b, c) && exposed(grid, face, a, b, c) && paint.get(a, b, c) == target) {
                        mask.set(a, b, c, true);
                        queue[count++] = VoxelGrid.index(a, b, c);
                    }
                }
            }
            return mask;
        }
        int radius = this == POINT ? 0 : this == SQUARE ? 1 : 2;
        for (int u = -radius; u <= radius; u++) for (int v = -radius; v <= radius; v++) {
            if (this == ROUND && u * u + v * v > 5) continue;
            int a = x + (face.getAxis() == Direction.Axis.X ? 0 : u);
            int b = y + (face.getAxis() == Direction.Axis.Y ? 0 : v);
            int c = z + switch (face.getAxis()) {
                case X -> u;
                case Y -> v;
                case Z -> 0;
            };
            if (exposed(grid, face, a, b, c)) mask.set(a, b, c, true);
        }
        return mask;
    }

    private static boolean exposed(VoxelGrid grid, Direction face, int x, int y, int z) {
        return grid.get(x, y, z) && !grid.get(x + face.getStepX(), y + face.getStepY(), z + face.getStepZ());
    }
}

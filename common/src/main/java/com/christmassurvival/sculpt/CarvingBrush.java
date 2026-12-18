package com.christmassurvival.sculpt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Each stamp starts on the selected face. Cuts go inward and repairs start in the adjacent empty layer. */
public enum CarvingBrush {
    PIXEL(1, 1, false), SMALL(2, 2, false), FLAT(3, 1, false),
    LARGE(4, 4, false), ROUND(5, 1, true);

    public final int width;
    private final int depth;
    private final boolean round;

    CarvingBrush(int width, int depth, boolean round) {
        this.width = width;
        this.depth = depth;
        this.round = round;
    }

    public static CarvingBrush fromWidth(int width) {
        for (var brush : values()) if (brush.width == width) return brush;
        return PIXEL;
    }

    public CarvingBrush cycle(int step) {
        return values()[Math.floorMod(ordinal() + step, values().length)];
    }

    public String key() {
        return "tooltip.christmassurvival.brush." + width;
    }

    /** Use the actual picked point, including interpolation, instead of a second ray from the previous tick. */
    public static VoxelGrid.Hit hit(BlockPos pos, Vec3 point, Direction face) {
        Vec3 p = point.subtract(Vec3.atLowerCornerOf(pos)).relative(face, -0.0001);
        return new VoxelGrid.Hit(pixel(p.x), pixel(p.y), pixel(p.z), face);
    }

    private static int pixel(double n) {
        return Math.clamp((int) Math.floor(n * VoxelGrid.SIZE), 0, VoxelGrid.SIZE - 1);
    }

    /** Sparse mask of precisely what will change. Also used to draw the cursor. */
    public VoxelGrid changes(VoxelGrid source, VoxelGrid.Hit hit, boolean add) {
        VoxelGrid mask = new VoxelGrid(false);
        if (!source.get(hit.x(), hit.y(), hit.z())) return mask;
        Direction face = hit.face();
        int radius = width / 2;
        for (int u = -radius; u < width - radius; u++) {
            for (int v = -radius; v < width - radius; v++) {
                if (round && u * u + v * v > radius * radius + 1) continue;
                for (int k = 0; k < depth; k++) {
                    int offset = add ? k + 1 : -k;
                    int x = hit.x() + (face.getAxis() == Direction.Axis.X ? face.getStepX() * offset : u);
                    int y = hit.y() + (face.getAxis() == Direction.Axis.Y ? face.getStepY() * offset : v);
                    int z = hit.z() + (face.getAxis() == Direction.Axis.Z ? face.getStepZ() * offset
                            : face.getAxis() == Direction.Axis.X ? u : v);
                    if (source.get(x, y, z) != add) mask.set(x, y, z, true);
                }
            }
        }
        return mask;
    }
}

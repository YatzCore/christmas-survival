package com.christmassurvival.sculpt;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.CubePointRange;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** One bit per pixel for collision and outline. DDA avoids expanding a complex carving into boxes every frame. */
public final class CarvedShape extends VoxelShape {
    private static final DoubleList POINTS = new CubePointRange(16);
    private final VoxelGrid grid;

    private CarvedShape(VoxelGrid grid) {
        super(new BitSetDiscreteVoxelShape(16, 16, 16));
        this.grid = grid;
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
            if (grid.get(x, y, z)) shape.fill(x, y, z);
        }
    }

    public static VoxelShape of(VoxelGrid grid) {
        return grid.isFull() ? Shapes.block() : grid.isEmpty() ? Shapes.empty() : new CarvedShape(grid);
    }

    @Override
    public DoubleList getCoords(Direction.Axis axis) {
        return POINTS;
    }

    @Override
    @Nullable
    public BlockHitResult clip(Vec3 start, Vec3 end, BlockPos pos) {
        Vec3 origin = start.subtract(Vec3.atLowerCornerOf(pos));
        Vec3 delta = end.subtract(start);
        var hit = grid.raycast(origin.x, origin.y, origin.z, delta.x, delta.y, delta.z, delta.length());
        if (hit == null) return null;
        Direction face = hit.face();
        Direction.Axis axis = face.getAxis();
        int plane = axis.choose(hit.x(), hit.y(), hit.z()) + (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
        double t = (plane / 16.0 - origin.get(axis)) / delta.get(axis);
        // Edge hits must survive the float precision of the vanilla use-on packet. Keep the
        // face coordinate exact and nudge the two tangent coordinates inside the DDA cell.
        Vec3 point = origin.add(delta.scale(Math.max(0, t)));
        return new BlockHitResult(new Vec3(
                pos.getX() + (axis == Direction.Axis.X ? point.x : inset(point.x, hit.x())),
                pos.getY() + (axis == Direction.Axis.Y ? point.y : inset(point.y, hit.y())),
                pos.getZ() + (axis == Direction.Axis.Z ? point.z : inset(point.z, hit.z()))), face, pos, t < 0);
    }

    private static double inset(double coordinate, int cell) {
        return Math.clamp(coordinate, cell / 16.0 + 1e-6, (cell + 1) / 16.0 - 1e-6);
    }
}

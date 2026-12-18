package com.christmassurvival.sculpt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CarvingBrushTest {
    @Test
    void everyBrushCutsAndRestoresExactlyTheSamePixelsOnAllSixFaces() {
        var full = new VoxelGrid(true);
        for (Direction f : Direction.values()) {
            Vec3 normal = Vec3.atLowerCornerOf(f.getNormal());
            Vec3 surface = new Vec3(0.5, 0.5, 0.5).add(normal.scale(0.5));
            var hit = CarvingBrush.hit(BlockPos.ZERO, surface, f);
            for (CarvingBrush brush : CarvingBrush.values()) {
                int size = switch (brush) {
                    case PIXEL -> 1;
                    case SMALL -> 8;
                    case LARGE -> 64;
                    case FLAT -> 9;
                    case ROUND -> 21;
                };
                var cut = brush.changes(full, hit, false);
                assertEquals(size, cut.filledCount(), brush + " " + f);
                var carved = full.toggled(cut);
                var pick = CarvedShape.of(carved).clip(surface.add(normal), surface.subtract(normal), BlockPos.ZERO);
                assertNotNull(pick);
                assertEquals(f, pick.getDirection());
                var fill = brush.changes(carved, CarvingBrush.hit(BlockPos.ZERO, pick.getLocation(), f), true);
                assertArrayEquals(cut.rawCopy(), fill.rawCopy());
                assertTrue(carved.toggled(fill).isFull());
                assertTrue(brush.changes(full, hit, true).isEmpty());
            }
        }
    }

    @Test
    void raysThroughTunnelsIgnoreEdgesAndRespectReach() {
        VoxelGrid grid = new VoxelGrid(true);
        for (int z = 0; z < 16; z++) grid.set(3, 4, z, false);
        Vec3 start = new Vec3(3.5 / 16, 4.5 / 16, -1);
        assertNull(CarvedShape.of(grid).clip(start, start.add(0, 0, 4), BlockPos.ZERO));
        grid.set(3, 4, 15, true);
        assertNull(CarvedShape.of(grid).clip(start, start.add(0, 0, 1.5), BlockPos.ZERO));
        var hit = CarvedShape.of(grid).clip(start, start.add(0, 0, 3), BlockPos.ZERO);
        assertNotNull(hit);
        assertEquals(15.0 / 16, hit.getLocation().z, 1e-9);
        VoxelGrid edge = new VoxelGrid(false);
        edge.set(0, 1, 0, true);
        assertNull(edge.raycast(-1, -1, 0.03, 1, 1, 0, 4));
    }

    @Test
    void meshWindsOutwardsAndHidesOnlySharedPixels() {
        VoxelGrid full = new VoxelGrid(true);
        VoxelGrid[] neighbors = new VoxelGrid[6];
        for (var face : full.buildGreedyQuads()) {
            int du = face.u(1) - face.u(0), dv = face.v(1) - face.v(0);
            int winding = du * (face.v(2) - face.v(0)) - dv * (face.u(2) - face.u(0));
            Direction positive = switch (face.face().getAxis()) {
                case X -> Direction.WEST;
                case Y -> Direction.DOWN;
                case Z -> Direction.SOUTH;
            };
            assertEquals(face.face(), winding > 0 ? positive : positive.getOpposite());
            neighbors[face.face().ordinal()] = full;
        }
        assertTrue(full.buildGreedyQuads(neighbors).isEmpty());
        VoxelGrid east = full.copy();
        east.set(0, 3, 5, false);
        neighbors[Direction.EAST.ordinal()] = east;
        assertEquals(java.util.List.of(new VoxelGrid.FaceQuad(Direction.EAST, 5, 3, 6, 4, 16)),
                full.buildGreedyQuads(neighbors));
    }
}

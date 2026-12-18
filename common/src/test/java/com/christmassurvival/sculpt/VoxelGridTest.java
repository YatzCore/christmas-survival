package com.christmassurvival.sculpt;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VoxelGridTest {
    @Test
    void brushAndSerializationPreserveVoxels() {
        VoxelGrid grid = new VoxelGrid(true);
        assertEquals(VoxelGrid.TOTAL_VOXELS, grid.filledCount());

        assertTrue(grid.applyBrush(8, 8, 8, 2, false));
        assertEquals(VoxelGrid.TOTAL_VOXELS - 8, grid.filledCount());
        assertFalse(grid.get(8, 8, 8));

        VoxelGrid restored = VoxelGrid.fromRaw(grid.rawCopy());
        assertEquals(grid.filledCount(), restored.filledCount());
        assertFalse(restored.get(8, 8, 8));

        assertTrue(restored.applyBrush(8, 8, 8, 2, true));
        assertTrue(restored.isFull());
    }

    @Test
    void ddaRaycastHitsExactFrontFaceVoxel() {
        VoxelGrid grid = new VoxelGrid(false);
        grid.set(5, 7, 4, true);

        VoxelGrid.Hit hit = grid.raycast(5.5 / 16.0, 7.5 / 16.0, -0.5, 0.0, 0.0, 1.0, 3.0);
        assertNotNull(hit);
        assertEquals(5, hit.x());
        assertEquals(7, hit.y());
        assertEquals(4, hit.z());
        assertEquals(Direction.NORTH, hit.face());
    }

    @Test
    void greedyMesherCollapsesFullCubeIntoSixQuads() {
        VoxelGrid full = new VoxelGrid(true);
        List<VoxelGrid.FaceQuad> quads = full.buildGreedyQuads();
        assertEquals(6, quads.size());

        VoxelGrid single = new VoxelGrid(false);
        single.set(3, 4, 5, true);
        assertEquals(6, single.buildGreedyQuads().size());
    }
}

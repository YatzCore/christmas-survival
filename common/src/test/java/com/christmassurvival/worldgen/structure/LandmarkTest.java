package com.christmassurvival.worldgen.structure;

import com.christmassurvival.block.PechPart;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.world.VillageTreeRestoration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;

import static com.christmassurvival.tree.TreeDecorationSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class LandmarkTest {
    @Test
    void terrainRejectsCliffsAndSubmergedSites() {
        assertEquals(68, Landmark.floorHeight(63, 70, 65, 69, 68, 67).orElseThrow());
        assertTrue(Landmark.floorHeight(63, 71, 71, 71, 71, 66).isEmpty());
        assertTrue(Landmark.floorHeight(63, 71, 71, 71, 71, 75).isEmpty());
        assertTrue(Landmark.floorHeight(63, 61, 62, 62, 62, 62).isEmpty());
    }

    @Test
    void everyPieceAndRotatedStoveFitInOneChunkEvenAtNegativeCoordinates() {
        for (ChunkPos chunk : new ChunkPos[]{new ChunkPos(0, 0), new ChunkPos(-10, -1), new ChunkPos(3, -5)}) {
            BlockPos center = chunk.getMiddleBlockPosition(80);
            for (Landmark landmark : Landmark.values()) {
                var box = landmark.bounds(center);
                assertEquals(chunk, new ChunkPos(new BlockPos(box.minX(), box.minY(), box.minZ())));
                assertEquals(chunk, new ChunkPos(new BlockPos(box.maxX(), box.maxY(), box.maxZ())));
                assertEquals(center, box.getCenter().atY(box.minY() + Landmark.FOUNDATION));
            }
            for (Rotation turn : Rotation.values()) {
                Direction face = turn.rotate(Direction.SOUTH);
                BlockPos stove = center.offset(new BlockPos(-5, 1, -2).rotate(turn));
                var cells = new HashSet<BlockPos>();
                for (PechPart part : PechPart.values()) {
                    int[] step = part.offset(face.getStepX(), face.getStepZ());
                    BlockPos cell = stove.offset(step[0], step[1], step[2]);
                    assertTrue(cells.add(cell));
                    assertTrue(Landmark.TAIGA_IZBA.bounds(center).isInside(cell));
                    if (part == PechPart.FLUE) assertEquals(center.offset(new BlockPos(-4, 3, -2).rotate(turn)), cell.above());
                }
                assertEquals(8, cells.size());
            }
        }
    }

    @Test
    void onlyAnUnfinishedVillageTreeWithWorkingLightsAStarAndEitherDecorationQualifies() {
        for (var decoration : new TreeDecorationSlot[]{BAUBLES, ORNAMENTS}) {
            var slots = EnumSet.of(STAR, LIGHTS, decoration);
            assertTrue(VillageTreeRestoration.ready(true, true, slots::contains));
            assertFalse(VillageTreeRestoration.ready(false, true, slots::contains)); // ordinary or already restored
            assertFalse(VillageTreeRestoration.ready(true, false, slots::contains));
            for (var missing : slots) {
                var incomplete = slots.clone();
                incomplete.remove(missing);
                incomplete.add(TINSEL);
                assertFalse(VillageTreeRestoration.ready(true, true, incomplete::contains));
            }
        }
    }
}

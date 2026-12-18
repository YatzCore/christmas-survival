package com.christmassurvival.sculpt;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static com.christmassurvival.sculpt.SculpturePaint.EMPTY;
import static org.junit.jupiter.api.Assertions.*;

class SculpturePaintTest {
    private final VoxelGrid block = new VoxelGrid(true);
    private final VoxelGrid.Hit front = new VoxelGrid.Hit(8, 8, 0, Direction.NORTH);

    @Test
    void brushesFollowEveryFaceWithoutWrapping() {
        for (var face : Direction.values()) {
            int edge = face.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 0 : 15;
            var hit = new VoxelGrid.Hit(face.getStepX() == 0 ? 8 : edge, face.getStepY() == 0 ? 8 : edge,
                    face.getStepZ() == 0 ? 8 : edge, face);
            assertEquals(1, PaintBrush.POINT.mask(block, EMPTY, hit).filledCount());
            assertEquals(9, PaintBrush.SQUARE.mask(block, EMPTY, hit).filledCount());
            assertEquals(21, PaintBrush.ROUND.mask(block, EMPTY, hit).filledCount());
            assertEquals(256, PaintBrush.FILL.mask(block, EMPTY, hit).filledCount());
            assertEquals(4096, PaintBrush.ALL.mask(block, EMPTY, hit).filledCount());
        }
        var corner = new VoxelGrid.Hit(0, 0, 0, Direction.NORTH);
        assertEquals(4, PaintBrush.SQUARE.mask(block, EMPTY, corner).filledCount());
        for (var brush : PaintBrush.values()) {
            assertTrue(brush.mask(block, EMPTY, new VoxelGrid.Hit(5, 5, 5, Direction.UP)).isEmpty());
            assertTrue(brush.mask(new VoxelGrid(false), EMPTY, front).isEmpty());
        }
    }

    @Test
    void fillStopsAtHolesDifferentColoursAndRaisedEdges() {
        var stripe = new VoxelGrid(false);
        for (int y = 0; y < 16; y++) {
            stripe.set(9, y, 0, true);
            block.set(6, y, 0, false);
        }
        var colors = EMPTY.apply(stripe, Pigment.PEPPERMINT);
        assertEquals(32, PaintBrush.FILL.mask(block, colors, front).filledCount());
        var recess = new VoxelGrid.Hit(6, 8, 1, Direction.NORTH);
        assertEquals(16, PaintBrush.FILL.mask(block, colors, recess).filledCount());
        var stripeHit = new VoxelGrid.Hit(9, 8, 0, Direction.NORTH);
        assertEquals(16, PaintBrush.FILL.mask(block, colors, stripeHit).filledCount());
    }

    @Test
    void paintRoundTripsWithoutStainingAirOrChangingOldSaves() {
        var tag = new CompoundTag();
        assertSame(EMPTY, SculpturePaint.read(tag, block));
        tag.putByteArray("VoxelPaint", new byte[]{1, 2});
        assertSame(EMPTY, SculpturePaint.read(tag, block));
        var mask = PaintBrush.SQUARE.mask(block, EMPTY, front);
        var paint = EMPTY.apply(mask, Pigment.AURORA);
        assertSame(paint, paint.apply(mask, Pigment.AURORA));
        paint.save(tag);
        tag.getByteArray("VoxelPaint")[VoxelGrid.index(7, 8, 0)] = -1;
        block.set(8, 8, 0, false);
        var loaded = SculpturePaint.read(tag, block);
        assertEquals(Pigment.CLEAR, loaded.get(7, 8, 0));
        assertEquals(Pigment.CLEAR, loaded.get(8, 8, 0));
        assertEquals(Pigment.AURORA, loaded.get(9, 8, 0));
        assertEquals(Pigment.AURORA, paint.get(7, 8, 0));
        assertSame(EMPTY, loaded.apply(mask, Pigment.CLEAR));
        EMPTY.save(tag);
        assertFalse(tag.contains("VoxelPaint"));
    }

    @Test
    void mesherMergesEqualColoursAndCullsEvenBetweenDifferentPaints() {
        var red = EMPTY.apply(block, Pigment.CRANBERRY);
        assertEquals(6, block.buildGreedyQuads(null, red).size());
        var spot = red.apply(PaintBrush.POINT.mask(block, red, front), Pigment.MINT);
        var mesh = block.buildGreedyQuads(null, spot);
        assertEquals(1, mesh.stream().filter(q -> q.surface() == Pigment.MINT.swatch).count());
        assertEquals(6 * 256, mesh.stream().mapToInt(q -> (q.u1()-q.u0())*(q.v1()-q.v0())).sum());
        var neighbors = new VoxelGrid[6];
        neighbors[Direction.NORTH.ordinal()] = block;
        assertEquals(5, block.buildGreedyQuads(neighbors, spot).size());
        assertTrue(block.buildGreedyQuads(null, EMPTY.apply(block, Pigment.STARLIGHT)).stream()
                .anyMatch(VoxelGrid.FaceQuad::glowing));
        assertFalse(block.buildGreedyQuads().stream().anyMatch(VoxelGrid.FaceQuad::glowing));
    }
}

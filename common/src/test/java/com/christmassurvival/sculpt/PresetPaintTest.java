package com.christmassurvival.sculpt;

import com.christmassurvival.block.WinterSculptureBlock.Part;
import com.christmassurvival.sculpt.SculptingRecipes.Motif;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PresetPaintTest {
    @Test
    void everyModelMapsToTheSameSurfaceThroughAllScalesAndRotations() {
        for (var motif : Motif.values()) {
            var surface = PresetSurface.of(motif);
            for (var panel : surface.panels()) {
                int cell = panel.cell(panel.u(),panel.v());
                for (var size : Size.values()) {
                    int bits = PresetSurface.x(cell)/16 + 2*(PresetSurface.y(cell)/16) + 4*(PresetSurface.z(cell)/16);
                    Part part = size == Size.LARGE ? Part.values()[Part.LARGE.ordinal()+bits] : Part.base(size);
                    double scale = PresetSurface.scale(size);
                    var point = new Vec3(PresetSurface.x(cell)+.5, PresetSurface.y(cell)+.5, PresetSurface.z(cell)+.5)
                            .subtract(Vec3.atLowerCornerOf(PresetSurface.origin(part))).relative(panel.face(),.5).scale(scale);
                    if (part == Part.SMALL) point = point.add(.25,0,.25);
                    var side = panel.face();
                    for (var facing : List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST)) {
                        assertEquals(new PresetSurface.Hit(cell,panel.face()), surface.hit(part,facing,point,side));
                        point = new Vec3(1-point.z,point.y,point.x);
                        if (side.getAxis().isHorizontal()) side = side.getClockWise();
                    }
                }
            }
        }
    }

    @Test
    void fullPaintRoundTripsAndErasesForAllMotifs() {
        for (var motif : Motif.values()) {
            var model = PresetSurface.of(motif);
            var tag = new CompoundTag();
            var paint = PresetPaint.EMPTY.apply(model, model.all(), Pigment.AURORA);
            assertNotSame(PresetPaint.EMPTY,paint);
            paint.save(tag);
            var restored = PresetPaint.read(tag,motif);
            assertSame(restored,restored.apply(model,model.all(),Pigment.AURORA));
            assertSame(PresetPaint.EMPTY,restored.apply(model,model.all(),Pigment.CLEAR));
            tag.putByteArray("PresetPaint",new byte[]{-1});
            assertSame(PresetPaint.EMPTY,PresetPaint.read(tag,motif));
        }
    }

    @Test
    void fillCrossesLargePartBoundariesWithoutPaintingOverDetails() {
        var model = PresetSurface.of(Motif.FIR);
        var panel = model.panels().stream().filter(p -> p.face() == Direction.DOWN && p.u() < 15
                && p.endU() > 16 && p.v() < 15 && p.endV() > 16).findFirst().orElseThrow();
        var hit = new PresetSurface.Hit(panel.cell(15,15),Direction.DOWN);
        assertEquals(1, model.mask(hit, PaintBrush.POINT,PresetPaint.EMPTY).cardinality());
        assertEquals(9, model.mask(hit, PaintBrush.SQUARE,PresetPaint.EMPTY).cardinality());
        assertEquals(21, model.mask(hit, PaintBrush.ROUND,PresetPaint.EMPTY).cardinality());
        var spot = model.mask(hit, PaintBrush.POINT,PresetPaint.EMPTY);
        var marked = PresetPaint.EMPTY.apply(model,spot,Pigment.COCOA);
        var region = model.mask(new PresetSurface.Hit(panel.cell(16,16),Direction.DOWN),PaintBrush.FILL,marked);
        assertFalse(region.get(hit.cell()));
        assertTrue(region.get(panel.cell(14,14)));
    }
}

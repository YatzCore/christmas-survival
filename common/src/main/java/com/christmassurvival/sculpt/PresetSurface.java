package com.christmassurvival.sculpt;

import com.christmassurvival.block.WinterSculptureBlock.Part;
import com.christmassurvival.sculpt.SculptingRecipes.Motif;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/** All three sizes share one 32³ design. Read its exposed faces directly from the bundled
 * medium model on both sides, so painting follows the antlers, eyes, ribbons and cutouts. */
public final class PresetSurface {
    private static final Map<Motif, PresetSurface> CACHE = new ConcurrentHashMap<>();
    private final Map<Orientation, VoxelShape> shapes = new ConcurrentHashMap<>();
    private final byte[] faces = new byte[32768];
    private final int[] slots = new int[32768];
    private final BitSet skin = new BitSet();
    private final List<Panel> panels = new ArrayList<>();

    public record Panel(Direction face, int u, int v, int endU, int endV, int depth, String material) {
        public int cell(int a, int b) {
            return switch (face.getAxis()) {
                case X -> index(depth, b, a);
                case Y -> index(a, depth, b);
                case Z -> index(a, b, depth);
            };
        }
    }

    private record Orientation(Part part, Direction facing) {}
    public record Hit(int cell, Direction face) {}

    public static PresetSurface of(Motif motif) {
        return CACHE.computeIfAbsent(motif, PresetSurface::new);
    }

    private static int coord(JsonArray xyz, int axis) {
        return Math.round(xyz.get(axis).getAsFloat() * 2);
    }

    private PresetSurface(Motif motif) {
        String path = "/assets/christmassurvival/models/block/sculpture/" + motif.id + ".json";
        try (var reader = new InputStreamReader(Objects.requireNonNull(PresetSurface.class.getResourceAsStream(path), path),
                StandardCharsets.UTF_8)) {
            for (var element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements")) {
                var box = element.getAsJsonObject();
                var lo = box.getAsJsonArray("from");
                var hi = box.getAsJsonArray("to");
                for (var side : box.getAsJsonObject("faces").entrySet()) {
                    Direction face = Objects.requireNonNull(Direction.byName(side.getKey()));
                    int axis = face.getAxis().choose(0, 1, 2);
                    int u = axis == 0 ? 2 : 0, v = axis == 1 ? 2 : 1;
                    String mat = side.getValue().getAsJsonObject().get("texture").getAsString().substring(1);
                    var panel = new Panel(face, coord(lo,u), coord(lo,v), coord(hi,u), coord(hi,v), coord(lo,axis), mat);
                    panels.add(panel);
                    for (int a = panel.u; a < panel.endU; a++) for (int b = panel.v; b < panel.endV; b++) {
                        int i = panel.cell(a, b);
                        faces[i] |= (byte) (1 << face.ordinal());
                        skin.set(i);
                    }
                }
            }
        } catch (IOException failure) {
            throw new IllegalStateException(path, failure);
        }
        int slot = 0;
        for (int i = skin.nextSetBit(0); i >= 0; i = skin.nextSetBit(i + 1)) slots[i] = slot++;
    }

    public List<Panel> panels() { return panels; }
    public BitSet all() { return (BitSet) skin.clone(); }
    public int count() { return skin.cardinality(); }
    public int slot(int i) { return slots[i]; }
    public static int x(int i) { return i & 31; }
    public static int y(int i) { return i >> 10; }
    public static int z(int i) { return i >> 5 & 31; }

    private static int index(int x, int y, int z) {
        if (x < 0 || x > 31 || y < 0 || y > 31 || z < 0 || z > 31) return -1;
        return x | z << 5 | y << 10;
    }

    private boolean exposed(int i, Direction face) {
        return i >= 0 && (faces[i] & (1 << face.ordinal())) != 0;
    }

    public static int turns(Direction facing) {
        return switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    public static BlockPos origin(Part part) {
        return part.size() == Size.LARGE ? part.offset(Direction.NORTH).multiply(16) : BlockPos.ZERO;
    }

    public static double scale(Size size) {
        return switch (size) { case SMALL -> 1./64; case MEDIUM -> 1./32; case LARGE -> 1./16; };
    }

    /** Invert the blockstate rotation about this cell's centre before joining the eight octants. */
    public Hit hit(Part part, Direction facing, Vec3 local, Direction side) {
        Vec3 point = local.relative(side, -.0001);
        double x = point.x, z = point.z;
        for (int k = 0; k < turns(facing); k++) {
            double old = x;
            x = z;
            z = 1 - old;
            if (side.getAxis().isHorizontal()) side = side.getCounterClockWise();
        }
        double inset = part == Part.SMALL ? .25 : 0;
        double s = scale(part.size());
        var offset = origin(part);
        int cell = index((int)Math.floor((x-inset)/s) + offset.getX(), (int)Math.floor(point.y/s) + offset.getY(),
                (int)Math.floor((z-inset)/s) + offset.getZ());
        return exposed(cell, side) ? new Hit(cell, side) : null;
    }

    public BitSet mask(Hit hit, PaintBrush brush, PresetPaint paint) {
        BitSet cells = new BitSet();
        if (hit == null || !exposed(hit.cell, hit.face)) return cells;
        if (brush == PaintBrush.ALL) return (BitSet) skin.clone();
        int first = hit.cell;
        cells.set(first);
        if (brush == PaintBrush.POINT) return cells;
        var axis = hit.face.getAxis();
        if (brush == PaintBrush.FILL) {
            int[] queue = new int[32 * 32];
            queue[0] = first;
            int count = 1;
            var sides = Direction.values();
            for (int k = 0; k < count; k++) {
                int i = queue[k];
                for (Direction side : sides) {
                    if (side.getAxis() == axis) continue;
                    int next = index(x(i)+side.getStepX(), y(i)+side.getStepY(), z(i)+side.getStepZ());
                    if (exposed(next, hit.face) && !cells.get(next) && paint.at(slot(next)) == paint.at(slot(first))) {
                        cells.set(next);
                        queue[count++] = next;
                    }
                }
            }
            return cells;
        }
        int radius = brush == PaintBrush.ROUND ? 2 : 1;
        for (int u = -radius; u <= radius; u++) for (int v = -radius; v <= radius; v++) {
            if (u*u + v*v > 5) continue;
            int i = index(x(first) + (axis == Direction.Axis.X ? 0 : u), y(first) + (axis == Direction.Axis.Y ? 0 : v),
                    z(first) + (axis == Direction.Axis.X ? u : axis == Direction.Axis.Y ? v : 0));
            if (exposed(i, hit.face)) cells.set(i);
        }
        return cells;
    }

    public VoxelShape shape(Part part, Direction facing) {
        return shapes.computeIfAbsent(new Orientation(part, facing), key -> new SurfaceShape(skin, part, facing));
    }

    public VoxelShape outline(BitSet cells, Part part, Direction facing) {
        return new SurfaceShape(cells, part, facing);
    }

    /** Used only for brush picking. Collision and mining keep their original forgiving boxes. */
    private static final class SurfaceShape extends VoxelShape {
        private final DoubleList horizontal = new DoubleArrayList();
        private final DoubleList vertical = new DoubleArrayList();

        SurfaceShape(BitSet cells, Part part, Direction facing) {
            super(new BitSetDiscreteVoxelShape(32,32,32));
            var offset = origin(part);
            int size = part.size() == Size.LARGE ? 16 : 32;
            for (int i = 0; i <= 32; i++) {
                horizontal.add(i * scale(part.size()) + (part == Part.SMALL ? .25 : 0));
                vertical.add(i * scale(part.size()));
            }
            for (int i = cells.nextSetBit(0); i >= 0; i = cells.nextSetBit(i+1)) {
                int x = x(i)-offset.getX(), y = y(i)-offset.getY(), z = z(i)-offset.getZ();
                if (x<0 || y<0 || z<0 || x>=size || y>=size || z>=size) continue;
                for (int k=0; k<turns(facing); k++) {
                    int old = x;
                    x = size-1-z;
                    z = old;
                }
                shape.fill(x,y,z);
            }
        }

        @Override public DoubleList getCoords(Direction.Axis axis) {
            return axis == Direction.Axis.Y ? vertical : horizontal;
        }
    }
}

package com.christmassurvival.client.thermal;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.registry.ModParticles;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ColdClimate;
import com.christmassurvival.season.WinterWeatherPhase;
import com.christmassurvival.thermal.BanyaRoom;
import com.christmassurvival.thermal.FrostPattern;
import com.christmassurvival.thermal.FrostRules;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Frost patterns on windows (cosmetic, client only). In the cold, both faces of every real window (glass with the
 * open outdoors on one side and a roofed room on the other) grow frost ferns, each its own pattern. Connected glass in one plane freezes as
 * one window: the ferns start in the window's bottom corners and creep along its sill and up its sides, the colder the
 * further, until a blizzard frosts the whole window (see {@link FrostPattern}). A burning stove, fire or furnace nearby
 * melts it, so a heated house has clear windows near the stove and frosted ones in the cold corners. Right-click a
 * frosted window with an empty hand to breathe a peephole into the frost; it slowly freezes over again.
 *
 * <p>A steamy banya in the cold fogs up on the inside (see {@link GlassFog}) and grows an icy crust on the outside.
 */
public final class WindowFrost {
    private WindowFrost() {}

    /** The scan box around the player; one pass is spread over many ticks, a few columns at a time. */
    private static final int RADIUS = 24, DOWN = 6, UP = 8, SCAN_EVERY = 40, COLUMNS_PER_TICK = 4;
    private static final double VIEW_SQR = 48 * 48;
    /** Big glass walls are split into windows of at most this many blocks across and up. */
    private static final int MAX_SPAN = 12;
    /** Most windows with a texture at once (each frosted window has its own). */
    private static final int MAX_TEXTURES = 128;
    /** Frost amount steps the texture is redrawn at. */
    private static final int LEVELS = 64;
    private static final int MAX_HOLES = 3;
    private static final float HOLE_RADIUS = 0.26f, LIFT = 0.005f;
    private static final Direction[] OUTWARD = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};

    private record Key(long pos, int dir) {}

    /** One frosted glass face: where it is, which way it looks, and its place in its window's grid. */
    private static final class Face {
        BlockPos glass;
        Direction facing;
        /** Corners relative to the glass block: bottom-left, bottom-right, top-right, top-left as seen from the front. */
        final float[] q = new float[12];
        BlockPos lightAt;
        float target;
        int col, row, plane;
    }

    private record GroupKey(int facing, int plane, int colBlock, int rowBlock) {}

    private record WinKey(int facing, int plane, int minCol, int minRow, int cols, int rows, long cells) {}

    private static final class Hole {
        float x, y;
        long born;
    }

    private static final class Window {
        WinKey key;
        int minCol, maxRow, cols, rows;
        final List<Face> faces = new ArrayList<>();
        FrostPattern pattern;
        float amount, target;
        final List<Hole> holes = new ArrayList<>(2);
        DynamicTexture texture;
        ResourceLocation location;
        int drawnLevel = -1;
        boolean drawnWithHoles;
    }

    private static final Map<Key, Face> FACES = new HashMap<>();
    private static final Map<WinKey, Window> WINDOWS = new HashMap<>();
    private static final Map<Key, Window> WINDOW_OF = new HashMap<>();
    private static final ArrayDeque<ResourceLocation> FREE_LOCATIONS = new ArrayDeque<>();
    private static int locationsMade;

    private static Level lastLevel;
    private static long lastScan = Long.MIN_VALUE / 2;
    private static float coldness;
    /** The scan pass in progress: its centre, the next column (x offset), what it found and the heat it knows of. */
    private static BlockPos passCenter;
    private static int passX = Integer.MAX_VALUE;
    private static final Set<Key> passFound = new HashSet<>();
    private static List<BlockPos> passHeat = List.of();

    /** How cold it is outdoors around the player, 0..1 (as of the last scan). */
    public static float outsideColdness() {
        return coldness;
    }

    // ---- ticking -------------------------------------------------------------------------------------------

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            if (!FACES.isEmpty() || !WINDOWS.isEmpty() || lastLevel != null) clear();
            return;
        }
        if (mc.isPaused()) return;
        if (mc.level != lastLevel) {
            clear();
            lastLevel = mc.level;
        }
        long now = mc.level.getGameTime();
        if (passX > RADIUS && (now - lastScan >= SCAN_EVERY || now < lastScan)) {
            beginPass(mc.level, mc.player.blockPosition());
            lastScan = now;
        }
        if (passX <= RADIUS) continuePass(mc.level);

        Vec3 eye = mc.player.position();
        boolean lost = FACES.values().removeIf(f -> f.glass.distToCenterSqr(eye) > VIEW_SQR * 1.3);
        if (lost) regroup();
        for (Window w : WINDOWS.values()) {
            w.amount = FrostRules.approach(w.amount, w.target);
            w.holes.removeIf(h -> now < h.born || FrostRules.holeRadius(HOLE_RADIUS * FrostPattern.PX, now - h.born, coldness) <= 0.3f);
            redraw(w, now);
        }
    }

    private static void beginPass(Level level, BlockPos center) {
        coldness = coldnessAt(level, center);
        passCenter = center;
        passFound.clear();
        if (coldness <= 0f) {
            for (Face f : FACES.values()) f.target = 0f;   // a thaw: everything clears
            retarget();
            passX = Integer.MAX_VALUE;
            return;
        }
        passHeat = heatSources(level, center);
        passX = -RADIUS;
    }

    private static void continuePass(Level level) {
        BlockPos center = passCenter;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int n = 0; n < COLUMNS_PER_TICK && passX <= RADIUS; n++, passX++) {
            int dx = passX;
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                for (int dy = -DOWN; dy <= UP; dy++) {
                    p.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(p);
                    if (!GlassFog.isGlass(st) || BanyaRoom.isOpening(st)) continue;
                    VoxelShape shape = st.getShape(level, p);
                    if (shape.isEmpty()) continue;
                    AABB b = shape.bounds();
                    for (Direction out : OUTWARD) {
                        if (!coversFace(b, out.getAxis())) continue;
                        BlockPos in = p.relative(out.getOpposite());
                        if (!airy(level, in) || !roofed(level, in) || !opensOutdoors(level, p, out)) continue;
                        float fog = GlassFog.steamFogAt(level, in.getX(), in.getY(), in.getZ());
                        if (fog > 0.05f) {
                            // A steamy banya: fogged inside, and an icy crust grows on the outside
                            put(p.immutable(), out, b, p.relative(out), coldness * fog);
                            continue;
                        }
                        // Ferns on both faces, the inner one as in a real cold house; a stove inside warms the glass clear
                        float frost = coldness * FrostRules.heatFactor(nearest(passHeat, in));
                        put(p.immutable(), out.getOpposite(), b, in, frost);
                        put(p.immutable(), out, b, p.relative(out), frost);
                    }
                }
            }
        }
        if (passX > RADIUS) {
            // Pass done: faces in the scanned box that are no longer windows (opened, broken, walled up) are gone
            FACES.entrySet().removeIf(e -> {
                BlockPos g = e.getValue().glass;
                boolean inBox = Math.abs(g.getX() - center.getX()) <= RADIUS && Math.abs(g.getZ() - center.getZ()) <= RADIUS
                        && g.getY() >= center.getY() - DOWN && g.getY() <= center.getY() + UP;
                return inBox && !passFound.contains(e.getKey());
            });
            passFound.clear();
            regroup();
        }
    }

    private static void put(BlockPos glass, Direction facing, AABB b, BlockPos lightAt, float target) {
        Key key = new Key(glass.asLong(), facing.get3DDataValue());
        Face f = FACES.get(key);
        if (f == null) {
            f = new Face();
            f.glass = glass;
            f.facing = facing;
            f.lightAt = lightAt;
            corners(f.q, b, facing);
            place(f);
            FACES.put(key, f);
        }
        f.target = passFound.add(key) ? target : Math.max(f.target, target);
    }

    /** The face's column and row in its plane (columns run left to right, rows bottom to top, seen from the front). */
    private static void place(Face f) {
        BlockPos g = f.glass;
        switch (f.facing) {
            case UP -> { f.col = g.getX(); f.row = -g.getZ(); f.plane = g.getY(); }
            case DOWN -> { f.col = g.getX(); f.row = g.getZ(); f.plane = g.getY(); }
            default -> {
                Direction right = f.facing.getCounterClockWise();
                f.col = g.getX() * right.getStepX() + g.getZ() * right.getStepZ();
                f.row = g.getY();
                f.plane = f.facing.getAxis() == Direction.Axis.X ? g.getX() : g.getZ();
            }
        }
    }

    // ---- windows -------------------------------------------------------------------------------------------

    /** Groups the faces into windows: connected faces looking the same way in the same plane, split if huge. */
    private static void regroup() {
        Map<GroupKey, List<Face>> groups = new HashMap<>();
        for (Face f : FACES.values()) {
            GroupKey g = new GroupKey(f.facing.get3DDataValue(), f.plane, Math.floorDiv(f.col, MAX_SPAN), Math.floorDiv(f.row, MAX_SPAN));
            groups.computeIfAbsent(g, k -> new ArrayList<>()).add(f);
        }
        Map<WinKey, Window> next = new HashMap<>();
        WINDOW_OF.clear();
        for (List<Face> group : groups.values()) {
            Map<Long, Face> byCell = new HashMap<>();
            for (Face f : group) byCell.put(cell(f.col, f.row), f);
            Set<Long> done = new HashSet<>();
            for (Face start : group) {
                if (!done.add(cell(start.col, start.row))) continue;
                List<Face> comp = new ArrayList<>();
                ArrayDeque<Face> queue = new ArrayDeque<>();
                queue.add(start);
                while (!queue.isEmpty()) {
                    Face f = queue.poll();
                    comp.add(f);
                    int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] d : around) {
                        long c = cell(f.col + d[0], f.row + d[1]);
                        Face n = byCell.get(c);
                        if (n != null && done.add(c)) queue.add(n);
                    }
                }
                Window w = window(comp);
                next.put(w.key, w);
                for (Face f : comp) WINDOW_OF.put(new Key(f.glass.asLong(), f.facing.get3DDataValue()), w);
            }
        }
        for (Map.Entry<WinKey, Window> e : WINDOWS.entrySet()) {
            if (next.get(e.getKey()) != e.getValue()) releaseTexture(e.getValue());
        }
        WINDOWS.clear();
        WINDOWS.putAll(next);
        retarget();
    }

    private static long cell(int col, int row) {
        return ((long) col << 32) | (row & 0xFFFFFFFFL);
    }

    /** The window for these faces: the same one as before if its shape is unchanged (keeping its frost and holes). */
    private static Window window(List<Face> comp) {
        int minCol = Integer.MAX_VALUE, maxCol = Integer.MIN_VALUE, minRow = Integer.MAX_VALUE, maxRow = Integer.MIN_VALUE;
        for (Face f : comp) {
            minCol = Math.min(minCol, f.col);
            maxCol = Math.max(maxCol, f.col);
            minRow = Math.min(minRow, f.row);
            maxRow = Math.max(maxRow, f.row);
        }
        int cols = maxCol - minCol + 1, rows = maxRow - minRow + 1;
        boolean[][] cells = new boolean[cols][rows];
        long hash = 1469598103934665603L;
        for (Face f : comp) cells[f.col - minCol][f.row - minRow] = true;
        for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) hash = (hash ^ (cells[c][r] ? 1 : 0)) * 1099511628211L;
        Face first = comp.get(0);
        WinKey key = new WinKey(first.facing.get3DDataValue(), first.plane, minCol, minRow, cols, rows, hash);
        Window w = WINDOWS.get(key);
        if (w == null) {
            w = new Window();
            w.key = key;
            w.minCol = minCol;
            w.maxRow = maxRow;
            w.cols = cols;
            w.rows = rows;
            long seed = Mth.getSeed(first.glass) ^ (key.hashCode() * 31L);
            w.pattern = FrostPattern.grow(cells, seed);
            w.amount = -1f;   // set to its target below: a window first seen has been frosted all along
        }
        w.faces.clear();
        w.faces.addAll(comp);
        return w;
    }

    /** A window frosts as one: as much as its faces on average (so a stove at one end thaws it partly). */
    private static void retarget() {
        for (Window w : WINDOWS.values()) {
            float sum = 0f;
            for (Face f : w.faces) sum += f.target;
            w.target = w.faces.isEmpty() ? 0f : sum / w.faces.size();
            if (w.amount < 0f) w.amount = w.target;
        }
    }

    /** Redraws the window's frost texture when the frost has grown or thawed a step, or while a peephole closes. */
    private static void redraw(Window w, long now) {
        if (w.amount < 0.02f) {
            releaseTexture(w);
            return;
        }
        int level = Math.round(w.amount * LEVELS);
        boolean holes = !w.holes.isEmpty();
        boolean due = level != w.drawnLevel || (holes && now % 4L == 0L) || (w.drawnWithHoles && !holes);
        if (w.texture != null && !due) return;
        if (w.texture == null) {
            ResourceLocation loc = FREE_LOCATIONS.poll();
            if (loc == null) {
                if (locationsMade >= MAX_TEXTURES) return;
                loc = ChristmasSurvival.id("dynamic/window_frost_" + locationsMade++);
            }
            w.location = loc;
            w.texture = new DynamicTexture(w.pattern.width, w.pattern.height, false);
            Minecraft.getInstance().getTextureManager().register(loc, w.texture);
        }
        NativeImage img = w.texture.getPixels();
        if (img == null) return;
        float[] radii = new float[w.holes.size()];
        for (int i = 0; i < radii.length; i++) radii[i] = FrostRules.holeRadius(HOLE_RADIUS * FrostPattern.PX, now - w.holes.get(i).born, coldness);
        float amount = level / (float) LEVELS;
        for (int y = 0; y < w.pattern.height; y++) {
            for (int x = 0; x < w.pattern.width; x++) {
                float mask = 1f;
                for (int i = 0; i < radii.length; i++) {
                    Hole h = w.holes.get(i);
                    float d = Mth.sqrt((x - h.x) * (x - h.x) + (y - h.y) * (y - h.y));
                    float t = Mth.clamp((d - radii[i] * 0.55f) / Math.max(0.5f, radii[i] * 0.45f), 0f, 1f);
                    mask *= t * t * (3f - 2f * t);
                }
                int argb = w.pattern.argb(x, y, amount, mask);
                // NativeImage stores ABGR
                img.setPixelRGBA(x, y, (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16));
            }
        }
        w.texture.upload();
        w.drawnLevel = level;
        w.drawnWithHoles = holes;
    }

    private static void releaseTexture(Window w) {
        if (w.texture == null) return;
        Minecraft.getInstance().getTextureManager().release(w.location);
        FREE_LOCATIONS.add(w.location);
        w.texture = null;
        w.location = null;
        w.drawnLevel = -1;
    }

    // ---- window finding ------------------------------------------------------------------------------------

    /** The face of the glass's shape that looks toward {@code facing}, lifted a hair off the surface. */
    private static void corners(float[] q, AABB b, Direction facing) {
        float x0 = (float) b.minX, x1 = (float) b.maxX, y0 = (float) b.minY, y1 = (float) b.maxY, z0 = (float) b.minZ, z1 = (float) b.maxZ;
        float[] c = switch (facing) {
            case EAST -> { float x = x1 + LIFT; yield new float[]{x, y0, z1, x, y0, z0, x, y1, z0, x, y1, z1}; }
            case WEST -> { float x = x0 - LIFT; yield new float[]{x, y0, z0, x, y0, z1, x, y1, z1, x, y1, z0}; }
            case SOUTH -> { float z = z1 + LIFT; yield new float[]{x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z}; }
            case NORTH -> { float z = z0 - LIFT; yield new float[]{x1, y0, z, x0, y0, z, x0, y1, z, x1, y1, z}; }
            case UP -> { float y = y1 + LIFT; yield new float[]{x0, y, z1, x1, y, z1, x1, y, z0, x0, y, z0}; }
            default -> { float y = y0 - LIFT; yield new float[]{x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1}; }
        };
        System.arraycopy(c, 0, q, 0, 12);
    }

    /** A real pane across this axis (a glass block, a straight pane, a door), not a pane seen edge-on or a lone post. */
    private static boolean coversFace(AABB b, Direction.Axis axis) {
        double sx = b.maxX - b.minX, sy = b.maxY - b.minY, sz = b.maxZ - b.minZ;
        return switch (axis) {
            case X -> sy >= 0.75 && sz >= 0.75;
            case Y -> sx >= 0.75 && sz >= 0.75;
            case Z -> sx >= 0.75 && sy >= 0.75;
        };
    }

    /** Room for air: anything but a full block (so snow layers, carpet and slabs under a window don't hide it). */
    private static boolean airy(Level level, BlockPos pos) {
        return !level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
    }

    /** Under a roof (or a floor above). */
    private static boolean roofed(Level level, BlockPos pos) {
        return pos.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }

    /** Open sky within three blocks outward of the glass (so windows under an overhanging roof count too). */
    private static boolean opensOutdoors(Level level, BlockPos glass, Direction out) {
        BlockPos.MutableBlockPos c = glass.mutable();
        for (int k = 0; k < 3; k++) {
            c.move(out);
            if (!airy(level, c)) return false;
            if (c.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ())) return true;
        }
        return false;
    }

    private static float coldnessAt(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().ultraWarm()) return 0f;
        WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
        if (phase == null) phase = WinterWeatherPhase.CLEAR;
        float base = level.getBiome(pos).value().getBaseTemperature();
        float air = ColdClimate.airC(phase, ChristmasSeason.isClientSnowAndIceActive(), level.getDayTime(), base, pos.getY());
        return FrostRules.coldness(air);
    }

    /** Burning fires and stoves (campfires, furnaces, a lit pech, a hot kamenka) in the loaded chunks around the player. */
    private static List<BlockPos> heatSources(Level level, BlockPos center) {
        List<BlockPos> out = new ArrayList<>();
        int cx = center.getX() >> 4, cz = center.getZ() >> 4, r = (RADIUS >> 4) + 2;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                LevelChunk chunk = level.getChunkSource().getChunk(x, z, false);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (meltsFrost(be.getBlockState())) out.add(be.getBlockPos());
                }
            }
        }
        return out;
    }

    private static boolean meltsFrost(BlockState st) {
        Block b = st.getBlock();
        if (b instanceof KamenkaBlock) return st.getValue(KamenkaBlock.LIT) || st.getValue(KamenkaBlock.STEAMING);
        boolean stove = b instanceof CampfireBlock || b instanceof AbstractFurnaceBlock || b instanceof PechBlock;
        return stove && (!st.hasProperty(BlockStateProperties.LIT) || st.getValue(BlockStateProperties.LIT));
    }

    private static float nearest(List<BlockPos> heat, BlockPos pos) {
        double best = Double.MAX_VALUE;
        for (BlockPos h : heat) best = Math.min(best, h.distSqr(pos));
        return best == Double.MAX_VALUE ? Float.MAX_VALUE : (float) Math.sqrt(best);
    }

    // ---- breathing a peephole ------------------------------------------------------------------------------

    /** Right-click with an empty hand on frosted glass: breathe a round hole into the frost. True if it did. */
    public static boolean breathe(Level level, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) return false;
        BlockPos glass = hit.getBlockPos();
        if (level.getBlockState(glass).getBlock() instanceof DoorBlock) return false;   // a click on a door opens it
        Key key = new Key(glass.asLong(), hit.getDirection().get3DDataValue());
        Face f = FACES.get(key);
        Window w = WINDOW_OF.get(key);
        if (f == null || w == null || w.amount < 0.15f) return false;
        Vec3 h = hit.getLocation();
        float hx = (float) (h.x - glass.getX()), hy = (float) (h.y - glass.getY()), hz = (float) (h.z - glass.getZ());
        float[] q = f.q;
        // u along top-left -> top-right, v along top-left -> bottom-left
        float ux = q[6] - q[9], uy = q[7] - q[10], uz = q[8] - q[11];
        float vx = q[0] - q[9], vy = q[1] - q[10], vz = q[2] - q[11];
        float px = hx - q[9], py = hy - q[10], pz = hz - q[11];
        float u = Mth.clamp((px * ux + py * uy + pz * uz) / Math.max(1e-4f, ux * ux + uy * uy + uz * uz), 0f, 1f);
        float v = Mth.clamp((px * vx + py * vy + pz * vz) / Math.max(1e-4f, vx * vx + vy * vy + vz * vz), 0f, 1f);
        Hole hole = new Hole();
        hole.x = (f.col - w.minCol + u) * FrostPattern.PX;
        hole.y = (w.maxRow - f.row + v) * FrostPattern.PX;
        hole.born = level.getGameTime();
        if (w.holes.size() >= MAX_HOLES) w.holes.remove(0);
        w.holes.add(hole);

        double sx = h.x + f.facing.getStepX() * 0.12, sy = h.y + f.facing.getStepY() * 0.12, sz = h.z + f.facing.getStepZ() * 0.12;
        for (int i = 0; i < 3; i++) {
            level.addParticle(ModParticles.BANYA_STEAM != null ? ModParticles.BANYA_STEAM.get() : ParticleTypes.CLOUD,
                    sx, sy - 0.1, sz, f.facing.getStepX() * 0.01, 0.005, f.facing.getStepZ() * 0.01);
        }
        level.playLocalSound(sx, sy, sz, SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.35f, 1.6f, false);
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    // ---- drawing -------------------------------------------------------------------------------------------

    public static void render(PoseStack ps, Camera camera, MultiBufferSource buffers) {
        if (WINDOWS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != lastLevel) return;
        Vec3 cam = camera.getPosition();
        for (Window w : WINDOWS.values()) {
            if (w.texture == null || w.amount < 0.02f || w.faces.isEmpty()) continue;
            if (w.faces.get(0).glass.distToCenterSqr(cam) > VIEW_SQR * 1.2) continue;
            // Colour only, no depth: steam, clouds and snow behind the glass must still draw
            RenderType type = RenderType.entityNoOutline(w.location);
            VertexConsumer vc = buffers.getBuffer(type);
            for (Face f : w.faces) {
                BlockState gs = mc.level.getBlockState(f.glass);
                if (!GlassFog.isGlass(gs) || BanyaRoom.isOpening(gs)) continue;   // broken or opened since the last scan
                int light = LevelRenderer.getLightColor(mc.level, f.lightAt);
                ps.pushPose();
                ps.translate(f.glass.getX() - cam.x, f.glass.getY() - cam.y, f.glass.getZ() - cam.z);
                PoseStack.Pose pose = ps.last();
                Matrix4f mat = pose.pose();
                float u0 = (f.col - w.minCol) / (float) w.cols, u1 = (f.col - w.minCol + 1) / (float) w.cols;
                float v0 = (w.maxRow - f.row) / (float) w.rows, v1 = (w.maxRow - f.row + 1) / (float) w.rows;
                float nx = f.facing.getStepX(), ny = f.facing.getStepY(), nz = f.facing.getStepZ();
                float[] q = f.q;
                vertex(vc, mat, pose, q, 0, u0, v1, light, nx, ny, nz);
                vertex(vc, mat, pose, q, 1, u1, v1, light, nx, ny, nz);
                vertex(vc, mat, pose, q, 2, u1, v0, light, nx, ny, nz);
                vertex(vc, mat, pose, q, 3, u0, v0, light, nx, ny, nz);
                ps.popPose();
            }
            if (buffers instanceof MultiBufferSource.BufferSource source) source.endBatch(type);
        }
    }

    private static void vertex(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, float[] q, int corner, float u, float v,
                               int light, float nx, float ny, float nz) {
        vc.addVertex(mat, q[corner * 3], q[corner * 3 + 1], q[corner * 3 + 2]).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    public static void clear() {
        for (Window w : WINDOWS.values()) releaseTexture(w);
        WINDOWS.clear();
        WINDOW_OF.clear();
        FACES.clear();
        lastLevel = null;
        lastScan = Long.MIN_VALUE / 2;
        coldness = 0f;
        passCenter = null;
        passX = Integer.MAX_VALUE;
        passFound.clear();
        passHeat = List.of();
    }
}

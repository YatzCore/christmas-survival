package com.christmassurvival.client.thermal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.BanyaDoorBlock;
import com.christmassurvival.thermal.RoomScan;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Fogged-up glass in a steamy banya (purely cosmetic, client only): every glass block, pane, stained or tinted glass
 * and banya door bordering a steaming room gets a frosted film of condensation on its room side. It mists over
 * within seconds of good steam and slowly clears once the steam is gone (faster when the room leaks).
 */
public final class GlassFog {
    private GlassFog() {}

    private static final ResourceLocation TEX = ChristmasSurvival.id("textures/misc/banya_glass_fog.png");
    private static final TagKey<Block> C_GLASS_BLOCKS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "glass_blocks"));
    private static final TagKey<Block> C_GLASS_PANES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "glass_panes"));
    private static final int MAX_FACES = 384;
    /** Floats per face, all relative to the stove: four corners (x, y, z), the normal, and the room cell in front. */
    private static final int STRIDE = 12 + 3 + 3;
    private static final float LIFT = 0.004f;

    private static final class Entry {
        Level level;
        RoomScan.Result room;
        float[] faces = new float[0];
        int count;
        float fog;
        long lastTick;
    }

    private static final Map<BlockPos, Entry> ENTRIES = new HashMap<>();

    public static boolean isGlass(BlockState st) {
        Block b = st.getBlock();
        if (b instanceof BanyaDoorBlock) return true;
        if (b instanceof TransparentBlock && !(b instanceof net.minecraft.world.level.block.WaterloggedTransparentBlock)) return true;
        if (b instanceof IronBarsBlock && b != Blocks.IRON_BARS) return true;   // glass panes (iron bars share the class)
        return st.is(C_GLASS_BLOCKS) || st.is(C_GLASS_PANES);
    }

    /** Re-collects the glass faces around a freshly scanned room. */
    public static void setRoom(Level level, BlockPos stove, RoomScan.Result room) {
        Entry e = ENTRIES.computeIfAbsent(stove.immutable(), k -> new Entry());
        e.level = level;
        e.room = room;
        float[] out = new float[64 * STRIDE];
        int n = 0;
        BlockPos.MutableBlockPos glass = new BlockPos.MutableBlockPos();
        for (long c : room.order) {
            int cx = RoomScan.x(c), cy = RoomScan.y(c), cz = RoomScan.z(c);
            for (Direction d : Direction.values()) {
                glass.set(cx + d.getStepX(), cy + d.getStepY(), cz + d.getStepZ());
                if (room.contains(glass.getX(), glass.getY(), glass.getZ())) continue;
                BlockState st = level.getBlockState(glass);
                if (!isGlass(st)) continue;
                VoxelShape shape = st.getShape(level, glass);
                if (shape.isEmpty()) continue;
                if (n >= MAX_FACES) break;
                if ((n + 1) * STRIDE > out.length) out = java.util.Arrays.copyOf(out, out.length * 2);
                writeFace(out, n * STRIDE, glass, shape.bounds(), d.getOpposite(), cx, cy, cz, stove);
                n++;
            }
        }
        e.faces = out;
        e.count = n;
    }

    /**
     * The face of the glass's shape that looks into the room (toward {@code facing}), lifted a hair off the surface.
     */
    private static void writeFace(float[] out, int o, BlockPos p, AABB b, Direction facing, int cx, int cy, int cz, BlockPos origin) {
        int px = p.getX() - origin.getX(), py = p.getY() - origin.getY(), pz = p.getZ() - origin.getZ();
        double x0 = px + b.minX, x1 = px + b.maxX;
        double y0 = py + b.minY, y1 = py + b.maxY;
        double z0 = pz + b.minZ, z1 = pz + b.maxZ;
        float[][] q;
        switch (facing) {
            case EAST -> { double x = x1 + LIFT; q = quad(x, y0, z1, x, y0, z0, x, y1, z0, x, y1, z1); }
            case WEST -> { double x = x0 - LIFT; q = quad(x, y0, z0, x, y0, z1, x, y1, z1, x, y1, z0); }
            case SOUTH -> { double z = z1 + LIFT; q = quad(x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z); }
            case NORTH -> { double z = z0 - LIFT; q = quad(x1, y0, z, x0, y0, z, x0, y1, z, x1, y1, z); }
            case UP -> { double y = y1 + LIFT; q = quad(x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0); }
            default -> { double y = y0 - LIFT; q = quad(x0, y, z1, x0, y, z0, x1, y, z0, x1, y, z1); }
        }
        for (int i = 0; i < 4; i++) {
            out[o + i * 3] = q[i][0];
            out[o + i * 3 + 1] = q[i][1];
            out[o + i * 3 + 2] = q[i][2];
        }
        out[o + 12] = facing.getStepX();
        out[o + 13] = facing.getStepY();
        out[o + 14] = facing.getStepZ();
        out[o + 15] = cx - origin.getX();
        out[o + 16] = cy - origin.getY();
        out[o + 17] = cz - origin.getZ();
    }

    private static float[][] quad(double... v) {
        return new float[][]{{(float) v[0], (float) v[1], (float) v[2]}, {(float) v[3], (float) v[4], (float) v[5]},
                {(float) v[6], (float) v[7], (float) v[8]}, {(float) v[9], (float) v[10], (float) v[11]}};
    }

    /**
     * Mists up with steam (stronger steam, faster), clears slowly without it, and quickly while the room leaks.
     * Called every tick by each kamenka on the client.
     */
    public static void tick(BlockPos stove, int steam, boolean sealed, long now) {
        Entry e = ENTRIES.get(stove);
        if (e == null) return;
        e.lastTick = now;
        if (steam > 0 && sealed) {
            e.fog = Math.min(1f, e.fog + steam / 360f);
        } else {
            e.fog = Math.max(0f, e.fog - (sealed ? 1f / 1200f : 1f / 160f));
        }
    }

    public static void render(PoseStack ps, Camera camera, MultiBufferSource buffers) {
        if (ENTRIES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ENTRIES.clear();
            return;
        }
        long now = mc.level.getGameTime();
        Vec3 cam = camera.getPosition();
        // Colour only, no depth: steam, clouds and snow behind the glass must still draw
        RenderType type = RenderType.entityNoOutline(TEX);
        VertexConsumer vc = null;
        BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();
        for (Iterator<Map.Entry<BlockPos, Entry>> it = ENTRIES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Entry> me = it.next();
            Entry e = me.getValue();
            // Gone: another world, a broken or unloaded stove, or fully cleared glass
            if (e.level != mc.level || now - e.lastTick > 40L || now < e.lastTick - 40L || (e.fog <= 0f && now - e.lastTick > 1L)) {
                it.remove();
                continue;
            }
            if (e.fog < 0.02f || e.count == 0 || me.getKey().distToCenterSqr(cam) > 56.0 * 56.0) continue;
            if (vc == null) vc = buffers.getBuffer(type);
            BlockPos origin = me.getKey();
            ps.pushPose();
            ps.translate(origin.getX() - cam.x, origin.getY() - cam.y, origin.getZ() - cam.z);
            PoseStack.Pose pose = ps.last();
            Matrix4f mat = pose.pose();
            // Eases in so the first film is barely there
            float a = 0.62f * e.fog * e.fog * (3f - 2f * e.fog);
            int alpha = Math.round(a * 255f);
            for (int i = 0; i < e.count; i++) {
                int o = i * STRIDE;
                float nx = e.faces[o + 12], ny = e.faces[o + 13], nz = e.faces[o + 14];
                int cx = origin.getX() + (int) e.faces[o + 15], cy = origin.getY() + (int) e.faces[o + 16],
                        cz = origin.getZ() + (int) e.faces[o + 17];
                // The glass may have been broken since the room was scanned
                BlockState gs = mc.level.getBlockState(lightPos.set(cx - (int) nx, cy - (int) ny, cz - (int) nz));
                if (!isGlass(gs) || com.christmassurvival.thermal.BanyaRoom.isOpening(gs)) continue;
                int light = LevelRenderer.getLightColor(mc.level, lightPos.set(cx, cy, cz));
                // Texture by world position so neighbouring panes join up
                for (int k = 0; k < 4; k++) {
                    float x = e.faces[o + k * 3], y = e.faces[o + k * 3 + 1], z = e.faces[o + k * 3 + 2];
                    float wx = x + origin.getX(), wy = y + origin.getY(), wz = z + origin.getZ();
                    float u = ny != 0f ? wx : nx != 0f ? wz : wx;
                    float v = ny != 0f ? wz : -wy;
                    vc.addVertex(mat, x, y, z).setColor(236, 242, 245, alpha).setUv(u * 0.5f, v * 0.5f)
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
                }
            }
            ps.popPose();
        }
        if (vc != null && buffers instanceof MultiBufferSource.BufferSource source) source.endBatch(type);
    }

    /** How fogged-up the banya room holding this cell is (0 outside every steamy room). */
    public static float steamFogAt(Level level, int x, int y, int z) {
        float best = 0f;
        for (Entry e : ENTRIES.values()) {
            if (e.level == level && e.fog > best && e.room != null && e.room.contains(x, y, z)) best = e.fog;
        }
        return best;
    }

    public static void forget(BlockPos stove) {
        ENTRIES.remove(stove);
    }

    public static void clear() {
        ENTRIES.clear();
    }
}

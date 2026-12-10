package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;

/**
 * A Christmas tree mesh baked once in tree-local space, then streamed out every frame with only the pose
 * transform applied. World light, overlay and the few animated parts (twinkling bulbs, glinting tinsel) are
 * filled in at emit time, so one bake serves every tree of the same stage, decorations and detail level.
 */
final class TreeMesh {
    /** Floats per vertex: x, y, z, u, v, nx, ny, nz, shade. */
    private static final int STRIDE = 9;

    static final int TAG_NONE = 0;
    static final int TAG_TWINKLE = 1 << 24;
    static final int TAG_GLINT = 2 << 24;
    private static final int TAG_KIND = 0xFF << 24;
    private static final int TAG_VALUE = 0x00FFFFFF;
    /** Per-vertex flag: the part glows (drawn full-bright whatever the world light). */
    private static final int FULL_BRIGHT_FLAG = 1;

    private final float[] data;
    /** Per vertex: bit 0 full-bright, the rest unused. */
    private final byte[] flags;
    private final int[] tags;
    final int vertexCount;

    private TreeMesh(float[] data, byte[] flags, int[] tags, int vertexCount) {
        this.data = data;
        this.flags = flags;
        this.tags = tags;
        this.vertexCount = vertexCount;
    }

    int quadCount() {
        return vertexCount / 4;
    }

    long byteSize() {
        return (long) data.length * 4 + flags.length + (long) tags.length * 4;
    }

    /** Colour of a controller-driven bulb (by its phase index) at a given time; null when the tree is unlinked. */
    interface BulbTint {
        com.christmassurvival.lights.LightShow.BulbState at(int index, float animTime);
    }

    /** The near-white bulb tile linked bulbs are redrawn with, so any tint shows true. */
    private static final int[] TINT_TILE = ChristmasTreeModel.BULBS[4];

    void emit(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, float animTime) {
        emit(pose, vc, light, overlay, animTime, null);
    }

    void emit(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, float animTime, BulbTint tint) {
        Matrix4f mat = pose.pose();
        Vector3f p = new Vector3f();
        Vector3f n = new Vector3f();
        int lastTag = -1;
        float glow = 1.0f;
        boolean glint = false;
        boolean tinted = false;
        float tr = 1.0f, tg = 1.0f, tb = 1.0f, du = 0.0f, dv = 0.0f;
        boolean dark = false;
        for (int i = 0, o = 0; i < vertexCount; i++, o += STRIDE) {
            int tag = tags[i];
            if (tag != lastTag) {
                lastTag = tag;
                int kind = tag & TAG_KIND;
                glow = kind == TAG_TWINKLE ? ChristmasTreeModel.twinkle(animTime, tag & TAG_VALUE) : 1.0f;
                glint = kind == TAG_GLINT && ChristmasTreeModel.glint(animTime, tag & TAG_VALUE);
                tinted = tint != null && kind == TAG_TWINKLE;
                if (tinted) {
                    int phase = tag & TAG_VALUE;
                    com.christmassurvival.lights.LightShow.BulbState st = tint.at(phase, animTime);
                    float level = 0.25f + 0.75f * st.brightness();
                    tr = ((st.rgb() >> 16) & 255) / 255.0f * level;
                    tg = ((st.rgb() >> 8) & 255) / 255.0f * level;
                    tb = (st.rgb() & 255) / 255.0f * level;
                    dark = st.brightness() < 0.05f;
                    int[] from = ChristmasTreeModel.BULBS[phase % ChristmasTreeModel.BULBS.length];
                    du = (TINT_TILE[0] - from[0]) * ChristmasTreeModel.TILE;
                    dv = (TINT_TILE[1] - from[1]) * ChristmasTreeModel.TILE;
                    glow = 1.0f;
                }
            }
            float shade = data[o + 8] * glow;
            int color;
            if (tinted) {
                int r = Math.max(0, Math.min(255, (int) (255 * shade * tr)));
                int g = Math.max(0, Math.min(255, (int) (255 * shade * tg)));
                int b = Math.max(0, Math.min(255, (int) (255 * shade * tb)));
                color = 0xFF000000 | r << 16 | g << 8 | b;
            } else {
                int c = Math.max(0, Math.min(255, (int) (255 * shade)));
                color = 0xFF000000 | c << 16 | c << 8 | c;
            }
            boolean fullBright = ((flags[i] & FULL_BRIGHT_FLAG) != 0 && !(tinted && dark)) || glint;
            int vLight = fullBright ? ChristmasTreeModel.FULL_BRIGHT : light;
            mat.transformPosition(data[o], data[o + 1], data[o + 2], p);
            pose.transformNormal(data[o + 5], data[o + 6], data[o + 7], n);
            float u = data[o + 3], v = data[o + 4];
            if (tinted) {
                u += du;
                v += dv;
            }
            vc.addVertex(p.x, p.y, p.z, color, u, v, overlay, vLight, n.x, n.y, n.z);
        }
    }

    /**
     * Records the vertices the model draws into it. The model reports each quad's exact (unrounded) shade and
     * tags animated parts, so emitting the bake reproduces the direct path bit for bit.
     */
    static final class Builder implements VertexConsumer {
        /** A light value the model never uses, so full-bright parts can be told apart from world-lit ones. */
        static final int BAKE_LIGHT = 0x00700070;

        private float[] data = new float[4096 * STRIDE];
        private byte[] flags = new byte[4096];
        private int[] tags = new int[4096];
        private int count = -1;
        /** Tag applied to the vertices that follow (set by the model around animated parts). */
        int tag = TAG_NONE;
        /** Unrounded shade of the quad being drawn (set by the model before its four vertices). */
        float shade = 1.0f;

        private int base() {
            return count * STRIDE;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            count++;
            if (count >= flags.length) {
                int cap = flags.length * 2;
                data = Arrays.copyOf(data, cap * STRIDE);
                flags = Arrays.copyOf(flags, cap);
                tags = Arrays.copyOf(tags, cap);
            }
            int o = base();
            data[o] = x;
            data[o + 1] = y;
            data[o + 2] = z;
            data[o + 8] = shade;
            flags[count] = 0;
            tags[count] = tag;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int o = base();
            data[o + 3] = u;
            data[o + 4] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            int packed = (u & 0xFFFF) | (v & 0xFFFF) << 16;
            if (packed == ChristmasTreeModel.FULL_BRIGHT) flags[count] |= FULL_BRIGHT_FLAG;
            else if (packed != BAKE_LIGHT) throw new IllegalStateException("unexpected light while baking: " + Integer.toHexString(packed));
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int o = base();
            data[o + 5] = x;
            data[o + 6] = y;
            data[o + 7] = z;
            return this;
        }

        TreeMesh build() {
            int n = count + 1;
            return new TreeMesh(Arrays.copyOf(data, n * STRIDE), Arrays.copyOf(flags, n), Arrays.copyOf(tags, n), n);
        }
    }
}

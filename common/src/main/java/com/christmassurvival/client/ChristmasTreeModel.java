package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.tree.OrnamentStyle;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure geometry for the Christmas Tree: builds every quad of the tree, its decorations and star
 * into a {@link VertexConsumer}. It has no dependency on the block entity or the render pipeline, so the
 * exact same code is exercised by the offline preview / geometry tests.
 *
 * <p>Decorations are modelled at a fixed texel density (one atlas pixel per decoration texel on every face,
 * like vanilla models), so their textures are never stretched. Every decoration is anchored on a real surface
 * of the bough it belongs to: hanging ornaments hang plumb from the underside of the bough tip, bows are pinned
 * to the front of the upper tuft, bulbs sit on the tuft and side sprigs, and garland / tinsel swags are draped
 * from the top of one bough tip to the next.</p>
 */
public final class ChristmasTreeModel {
    public static final int FULL_BRIGHT = 0xF000F0;

    static final float TILE = 1.0f / 8.0f;
    static final float UV_PAD = 0.002f;
    static final float ATLAS_PX = 1.0f / 128.0f;

    // ---- Tree tiles (unchanged atlas rows 0..3) ----
    static final int[] T_PINE = {0, 0};
    static final int[] T_PINE_DARK = {1, 0};
    static final int[] T_PINE_LIGHT = {2, 0};
    static final int[] T_BARK = {3, 0};
    static final int[] T_STAND = {4, 0};
    static final int[] T_POT_BODY = {5, 0};
    static final int[] T_POT_RIM = {6, 0};
    static final int[] T_SOIL = {7, 0};
    static final int[] T_POT_BAND = {1, 3};

    // ---- Phase 1 Eastern swatches (atlas row 1, free in vanilla tree) ----
    static final int[] T_STAR_RUBY = {0, 1};
    static final int[] T_STAR_RUBY_CORE = {1, 1};
    static final int[] T_STAR_FILIGREE = {2, 1};
    static final int[] T_COSMO_SUIT = {3, 1};
    static final int[] T_COSMO_VISOR = {4, 1};
    static final int[] T_CUCUMBER = {5, 1};
    static final int[] T_PINECONE_GOLD = {6, 1};
    static final int[] T_CLOCK_FACE = {7, 1};
    // Row 2: faceted Kremlin-star glass and the corn-cob kernels
    static final int[] T_STAR_RUBY_LIGHT = {0, 2};
    static final int[] T_STAR_RUBY_DARK = {1, 2};
    static final int[] T_CORN = {2, 2};

    // ---- Decoration material swatches (atlas rows 4..7), sampled at fixed texel density ----
    static final int[] T_BAUBLE_RED = {0, 4};
    static final int[] T_BAUBLE_GOLD = {1, 4};
    static final int[] T_BAUBLE_BLUE = {2, 4};
    static final int[] T_BAUBLE_SILVER = {3, 4};
    static final int[] T_BAUBLE_PURPLE = {4, 4};
    static final int[] T_SHINE = {5, 4};
    static final int[] T_CAP_GOLD = {6, 4};
    static final int[] T_WIRE = {7, 4};

    static final int[] T_BELL = {0, 5};
    static final int[] T_CLAPPER = {1, 5};
    static final int[] T_ICE = {2, 5};
    static final int[] T_ICE_TIP = {3, 5};
    static final int[] T_RIBBON = {4, 5};
    static final int[] T_RIBBON_DARK = {5, 5};
    static final int[] T_KNOT = {6, 5};
    static final int[] T_SOCKET = {7, 5};

    static final int[] T_HOLLY = {0, 6};
    static final int[] T_BERRY = {1, 6};
    static final int[] T_BEAD_GOLD = {2, 6};
    static final int[] T_TINSEL_SILVER = {3, 6};
    static final int[] T_TINSEL_GOLD = {4, 6};
    // Star topper swatches (texel-density mapped like the decorations)
    static final int[] T_STAR_BRASS = {5, 6};
    static final int[] T_STAR_GOLD = {6, 6};
    static final int[] T_STAR_AMBER = {7, 6};
    static final int[] T_STAR_CRYSTAL = {6, 7};
    static final int[] T_STAR_DIAMOND = {7, 7};

    static final int[][] BULBS = {{0, 7}, {1, 7}, {2, 7}, {3, 7}, {4, 7}, {5, 7}};
    static final int[][] BAUBLES = {T_BAUBLE_RED, T_BAUBLE_GOLD, T_BAUBLE_BLUE, T_BAUBLE_SILVER, T_BAUBLE_PURPLE};

    /** Atlas row from which tiles are decoration swatches (fixed texel density). */
    public static final int FIRST_DECORATION_ROW = 4;

    /** Box faces, for {@link #drawBoxPx} hidden-face masks. */
    static final int FACE_TOP = 1, FACE_BOTTOM = 2;

    private ChristmasTreeModel() {}

    /** Everything the model needs to know about one tree. */
    public record State(TreeStage stage, Set<TreeDecorationSlot> decorations, @Nullable StarTier star,
                        OrnamentStyle ornamentStyle, float animTime) {
        public State(TreeStage stage, Set<TreeDecorationSlot> decorations, @Nullable StarTier star, float animTime) {
            this(stage, decorations, star, OrnamentStyle.FESTIVE, animTime);
        }

        public boolean has(TreeDecorationSlot slot) {
            return decorations.contains(slot);
        }
    }

    /**
     * Optional geometry listener used by tests: receives every foliage box and the attachment point of every
     * decoration, both in the space of the PoseStack that {@link #render} was called with.
     */
    public interface Probe {
        void foliageBox(Matrix4f pose, float x0, float y0, float z0, float x1, float y1, float z1);

        void attachment(String kind, Vector3f point);

        /** A point of a decoration that must be in view (not buried inside foliage). */
        default void visible(String kind, Vector3f point) {}
    }

    /** An axis-aligned box in its own frame, kept with the inverse of that frame for point tests. */
    private record FoliageBox(Matrix4f inverse, float x0, float y0, float z0, float x1, float y1, float z1) {
        static FoliageBox of(Matrix4f frame, float x0, float y0, float z0, float x1, float y1, float z1) {
            return new FoliageBox(new Matrix4f(frame).invert(), x0, y0, z0, x1, y1, z1);
        }

        boolean contains(Vector3f p) {
            Vector3f l = inverse.transformPosition(new Vector3f(p));
            return l.x > x0 && l.x < x1 && l.y > y0 && l.y < y1 && l.z > z0 && l.z < z1;
        }
    }

    /** One pine bough: pivot height on the trunk, yaw around the trunk, downward pitch and its size. */
    private static final class Bough {
        private final float pivotY, yaw, pitch, len, width, height;
        private final Matrix4f frame;
        final List<FoliageBox> boxes = new ArrayList<>();

        Bough(float pivotY, float yaw, float pitch, float len, float width, float height) {
            this.pivotY = pivotY;
            this.yaw = yaw;
            this.pitch = pitch;
            this.len = len;
            this.width = width;
            this.height = height;
            this.frame = new Matrix4f().translate(0.0f, pivotY, 0.0f)
                    .rotateY((float) Math.toRadians(yaw))
                    .rotateX((float) Math.toRadians(pitch));
            // Same boxes as drawn in render(): frond, tuft, tip, then the side sprigs
            boxes.add(FoliageBox.of(frame, -width * 0.68f, -height * 0.45f, 0.0f, width * 0.68f, height * 0.45f, len * 0.74f));
            boxes.add(FoliageBox.of(frame, -width * 0.52f, 0.0f, len * 0.15f, width * 0.52f, height * 0.64f, len * 0.86f));
            boxes.add(FoliageBox.of(frame, -width * 0.32f, -height * 0.34f, len * 0.68f, width * 0.32f, height * 0.28f, len * 1.02f));
            if (hasSprigs()) {
                for (int side = -1; side <= 1; side += 2) {
                    boxes.add(FoliageBox.of(sprigFrame(side), -width * 0.28f, -height * 0.28f, 0.0f, width * 0.28f, height * 0.28f, len * 0.44f));
                }
            }
        }

        float yaw() { return yaw; }
        float len() { return len; }
        float width() { return width; }
        float height() { return height; }

        Matrix4f frame() {
            return new Matrix4f(frame);
        }

        Matrix4f sprigFrame(int side) {
            return new Matrix4f(frame).translate(side * width * 0.42f, -height * 0.08f, len * 0.48f)
                    .rotateY((float) Math.toRadians(side * 34.0f));
        }

        Vector3f point(float x, float y, float z) {
            return frame.transformPosition(new Vector3f(x, y, z));
        }

        void apply(PoseStack ps) {
            ps.translate(0.0f, pivotY, 0.0f);
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
        }

        boolean hasSprigs() {
            return len > 0.32f;
        }
    }

    /** Where a hanging ornament hangs: its anchor point on a bough underside and the direction it faces. */
    private record HangSpot(Vector3f anchor, float yaw) {}

    /**
     * Static shape of one tree stage plus the decoration spots that were checked to be in the open (not inside
     * any foliage of this or the neighbouring whorls, not under the ground). Built once per stage and cached.
     */
    private static final class Layout {
        final TreeStage stage;
        final int whorls;
        final float baseY, topY, trunkRadius, stepY, maxRadius;
        /** Decoration texel size of the stage, in blocks. */
        final float stageTexel;
        final float[] rWhorl, texel, coreR, coreYaw;
        final Bough[][] boughs;
        final List<List<FoliageBox>> whorlBoxes = new ArrayList<>();
        /** Per whorl: every clear hanging spot, spread around the whorl (any bough may host any of them). */
        final List<List<HangSpot>> hangs = new ArrayList<>();
        final Matrix4f[][] bows;
        final Matrix4f[][][] lights;

        Layout(TreeStage stage) {
            this.stage = stage;
            switch (stage) {
                case POTTED -> { whorls = 6; baseY = 0.66f; topY = 1.38f; trunkRadius = 0.046f; stageTexel = 1.0f / 44.0f; }
                case SMALL -> { whorls = 7; baseY = 0.30f; topY = 1.92f; trunkRadius = 0.095f; stageTexel = 1.0f / 26.0f; }
                case MEDIUM -> { whorls = 10; baseY = 0.38f; topY = 3.05f; trunkRadius = 0.135f; stageTexel = 1.0f / 21.0f; }
                case BIG -> { whorls = 13; baseY = 0.52f; topY = 4.55f; trunkRadius = 0.19f; stageTexel = 1.0f / 18.0f; }
                default -> { whorls = 17; baseY = 0.68f; topY = 6.45f; trunkRadius = 0.26f; stageTexel = 1.0f / 16.0f; }
            }
            maxRadius = stage.getCanopyRadius();
            stepY = (topY - baseY) / whorls;
            rWhorl = new float[whorls];
            texel = new float[whorls];
            coreR = new float[whorls];
            coreYaw = new float[whorls];
            boughs = new Bough[whorls][];
            bows = new Matrix4f[whorls][];
            lights = new Matrix4f[whorls][][];

            for (int w = 0; w < whorls; w++) {
                float prog = (float) w / (float) whorls;
                float r = maxRadius * (float) Math.pow(1.0f - prog * 0.90f, 0.94f);
                float wy = baseY + w * stepY;
                rWhorl[w] = r;
                // Decorations shrink a little on the narrower upper whorls
                texel[w] = stageTexel * (0.62f + 0.38f * r / maxRadius);
                coreR[w] = r * 0.46f;
                coreYaw[w] = (w * 37) % 90;

                List<FoliageBox> boxes = new ArrayList<>();
                Matrix4f coreFrame = new Matrix4f().rotateY((float) Math.toRadians(coreYaw[w]));
                boxes.add(FoliageBox.of(coreFrame, -coreR[w], wy, -coreR[w], coreR[w], wy + stepY * 1.18f, coreR[w]));

                int count = r > 0.75f ? 8 : (r > 0.32f ? 6 : 5);
                float angleOffset = (w * 29.0f) % 360.0f;
                float pitchDeg = 16.0f - prog * 10.0f;
                boughs[w] = new Bough[count];
                for (int b = 0; b < count; b++) {
                    float yaw = angleOffset + b * (360.0f / count);
                    float jitter = 0.92f + 0.16f * (((w * 7 + b * 13) % 5) / 4.0f);
                    float bLen = r * jitter;
                    Bough bough = new Bough(wy + stepY * 0.55f, yaw, pitchDeg,
                            bLen, Math.max(0.055f, bLen * 0.30f), Math.max(0.055f, stepY * 0.62f));
                    boughs[w][b] = bough;
                    boxes.addAll(bough.boxes);
                }
                whorlBoxes.add(boxes);
            }

            for (int w = 0; w < whorls - 1; w++) {
                int count = boughs[w].length;
                bows[w] = new Matrix4f[count];
                lights[w] = new Matrix4f[count][];
                List<Vector3f> taken = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    if ((w * 3 + i) % 5 == 3) {
                        bows[w][i] = findBowSpot(w, boughs[w][i]);
                    }
                }
                hangs.add(findHangSpots(w, taken));
                for (int i = 0; i < count; i++) {
                    lights[w][i] = findLightSpots(w, boughs[w][i], bows[w][i] != null, taken);
                }
            }
            hangs.add(List.of()); // the crown whorl is left bare
        }

        /** True when none of the points is inside foliage of whorls w-2..w+2. */
        boolean clear(int w, Vector3f... points) {
            for (int k = Math.max(0, w - 2); k <= Math.min(whorls - 1, w + 2); k++) {
                for (FoliageBox box : whorlBoxes.get(k)) {
                    for (Vector3f p : points) {
                        if (box.contains(p)) return false;
                    }
                }
            }
            return true;
        }

        private static boolean farFrom(List<Vector3f> taken, Vector3f p, float min) {
            for (Vector3f q : taken) {
                if (q.distanceSquared(p) < min * min) return false;
            }
            return true;
        }

        /** Hanging-spot candidates of one bough, best first: under the tip, under each sprig, further in. */
        private static List<HangSpot> hangCandidates(Bough b) {
            List<HangSpot> c = new ArrayList<>();
            c.add(new HangSpot(b.point(0.0f, -b.height() * 0.34f, b.len() * 0.92f), b.yaw()));
            c.add(new HangSpot(b.point(0.0f, -b.height() * 0.34f, b.len() * 0.84f), b.yaw()));
            if (b.hasSprigs()) {
                for (int side = 1; side >= -1; side -= 2) {
                    Vector3f a = b.sprigFrame(side).transformPosition(new Vector3f(0.0f, -b.height() * 0.28f, b.len() * 0.36f));
                    c.add(new HangSpot(a, b.yaw() + side * 34.0f));
                }
            }
            c.add(new HangSpot(b.point(0.0f, -b.height() * 0.34f, b.len() * 0.75f), b.yaw()));
            return c;
        }

        /**
         * All clear hanging spots of a whorl. Candidates are taken rank by rank across the boughs (every bough's
         * best spot first), so the spots spread evenly around the tree and keep apart from each other.
         */
        private List<HangSpot> findHangSpots(int w, List<Vector3f> taken) {
            float t = texel[w];
            List<List<HangSpot>> perBough = new ArrayList<>();
            int ranks = 0;
            for (Bough b : boughs[w]) {
                List<HangSpot> c = hangCandidates(b);
                perBough.add(c);
                ranks = Math.max(ranks, c.size());
            }
            List<HangSpot> out = new ArrayList<>();
            for (int rank = 0; rank < ranks; rank++) {
                for (List<HangSpot> c : perBough) {
                    if (rank >= c.size()) continue;
                    HangSpot spot = c.get(rank);
                    Vector3f a = spot.anchor();
                    if (a.y - 8.0f * t < GROUND_CLEARANCE) continue;
                    double yr = Math.toRadians(spot.yaw());
                    Vector3f outward = new Vector3f((float) Math.sin(yr), 0.0f, (float) Math.cos(yr));
                    // The ornament's centre, outward face and bottom must be in the open (its back may rest on a bough)
                    Vector3f centre = new Vector3f(a).add(0.0f, -5.0f * t, 0.0f);
                    Vector3f[] pts = {
                            centre,
                            new Vector3f(centre).fma(2.2f * t, outward),
                            new Vector3f(a).add(0.0f, -6.5f * t, 0.0f).fma(1.5f * t, outward),
                            new Vector3f(a).add(0.0f, -7.5f * t, 0.0f)
                    };
                    if (clear(w, pts) && farFrom(taken, centre, 6.0f * t) && farFromBows(w, centre, 5.0f * t)) {
                        taken.add(centre);
                        out.add(spot);
                    }
                }
            }
            return out;
        }

        private boolean farFromBows(int w, Vector3f p, float min) {
            for (Matrix4f bow : bows[w]) {
                if (bow != null && bow.transformPosition(new Vector3f()).distanceSquared(p) < min * min) return false;
            }
            return true;
        }

        @Nullable
        private Matrix4f findBowSpot(int w, Bough b) {
            float t = texel[w] * 0.85f;
            Matrix4f[] candidates = {
                    b.frame().translate(0.0f, -b.height() * 0.03f, b.len() * 1.02f),
                    b.frame().translate(0.0f, b.height() * 0.32f, b.len() * 0.86f)
            };
            for (Matrix4f m : candidates) {
                Vector3f[] pts = {
                        m.transformPosition(new Vector3f(0.0f, 0.0f, 1.2f * t)),
                        m.transformPosition(new Vector3f(-3.0f * t, 0.0f, 1.0f * t)),
                        m.transformPosition(new Vector3f(3.0f * t, 0.0f, 1.0f * t)),
                        m.transformPosition(new Vector3f(-1.5f * t, -3.5f * t, 0.5f * t)),
                        m.transformPosition(new Vector3f(1.5f * t, -3.5f * t, 0.5f * t))
                };
                if (pts[3].y >= GROUND_CLEARANCE && clear(w, pts)) return m;
            }
            return null;
        }

        private Matrix4f[] findLightSpots(int w, Bough b, boolean hasBow, List<Vector3f> taken) {
            float t = texel[w];
            List<Matrix4f> candidates = new ArrayList<>();
            if (!hasBow) {
                // Clipped to the end of the bough, angled up and out
                candidates.add(b.frame().translate(0.0f, 0.0f, b.len() * 1.02f).rotateX((float) Math.toRadians(50.0f)));
            }
            candidates.add(b.frame().translate(0.0f, b.height() * 0.64f, b.len() * 0.74f));
            if (b.hasSprigs()) {
                candidates.add(b.sprigFrame(1).translate(0.0f, b.height() * 0.28f, b.len() * 0.30f));
                candidates.add(b.sprigFrame(-1).translate(0.0f, b.height() * 0.28f, b.len() * 0.30f));
            }
            List<Matrix4f> out = new ArrayList<>();
            for (Matrix4f m : candidates) {
                Vector3f mid = m.transformPosition(new Vector3f(0.0f, 1.2f * t, 0.0f));
                Vector3f tip = m.transformPosition(new Vector3f(0.0f, 3.3f * t, 0.0f));
                if (clear(w, mid, tip) && farFrom(taken, mid, 3.5f * t)) {
                    out.add(m);
                    taken.add(mid);
                    if (out.size() == 2) break;
                }
            }
            return out.toArray(new Matrix4f[0]);
        }
    }

    private static final Map<TreeStage, Layout> LAYOUTS = new EnumMap<>(TreeStage.class);

    private static synchronized Layout layout(TreeStage stage) {
        return LAYOUTS.computeIfAbsent(stage, Layout::new);
    }

    /** Hangers must end at least this far above the block the tree stands on. */
    private static final float GROUND_CLEARANCE = 0.05f;

    // =====================================================================================================
    // Tree
    // =====================================================================================================

    /** Detail levels: full, mid (sub-pixel trims dropped) and far (simplified decorations). */
    public static final int LOD_FULL = 0, LOD_MID = 1, LOD_FAR = 2;
    /** Distances (in decoration texels of the stage) where the mid and far detail levels start. */
    private static final float LOD_MID_TEXELS = 500.0f, LOD_FAR_TEXELS = 1000.0f;

    /**
     * Skips box faces that are completely covered by a touching box (a socket under a bulb, a cap on a ball...).
     * Package-visible so tests can switch it off and prove the trimmed faces were never visible.
     */
    static boolean trimHiddenFaces = true;

    /** Detail level for a tree of {@code stage} seen from {@code distance} blocks away. */
    public static int lodFor(TreeStage stage, double distance) {
        float t = layout(stage).stageTexel;
        if (distance >= LOD_FAR_TEXELS * t) return LOD_FAR;
        if (distance >= LOD_MID_TEXELS * t) return LOD_MID;
        return LOD_FULL;
    }

    /** Draws the tree directly at full detail (used by tests; in game prefer {@link #renderCached}). */
    public static void render(State s, PoseStack ps, VertexConsumer vc, int light, int overlay, @Nullable Probe probe) {
        renderDirect(s, ps, vc, light, overlay, probe, LOD_FULL);
    }

    private static final int MESH_CACHE_SIZE = 48;
    private static final Map<Integer, TreeMesh> MESHES = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, TreeMesh> eldest) {
            return size() > MESH_CACHE_SIZE;
        }
    };

    /**
     * Draws the tree from a mesh baked once per (stage, decorations, detail level): only the pose transform,
     * light and the twinkle/glint animation are applied per frame. The rotating star is drawn live on top.
     */
    public static void renderCached(State s, PoseStack ps, VertexConsumer vc, int light, int overlay, int lod) {
        renderCached(s, ps, vc, light, overlay, lod, null);
    }

    /** As above; a non-null tint recolours the bulbs for a tree linked to a Garland Controller. */
    static void renderCached(State s, PoseStack ps, VertexConsumer vc, int light, int overlay, int lod, @Nullable TreeMesh.BulbTint tint) {
        mesh(s.stage(), s.decorations(), s.ornamentStyle(), lod).emit(ps.last(), vc, light, overlay, s.animTime(), tint);
        if (s.star() != null) {
            Layout L = layout(s.stage());
            ps.pushPose();
            ps.translate(0.5f, 0.0f, 0.5f);
            renderTaperedStar(ps, vc, s.star(), s.stage(), starBaseY(L), s.animTime(), worldLight(light), overlay);
            ps.popPose();
        }
    }

    static TreeMesh mesh(TreeStage stage, Set<TreeDecorationSlot> decorations, int lod) {
        return mesh(stage, decorations, OrnamentStyle.FESTIVE, lod);
    }

    static TreeMesh mesh(TreeStage stage, Set<TreeDecorationSlot> decorations, OrnamentStyle ornamentStyle, int lod) {
        int mask = 0;
        for (TreeDecorationSlot slot : decorations) {
            if (slot != TreeDecorationSlot.STAR) mask |= 1 << slot.ordinal();
        }
        int key = stage.ordinal() << 20 | (ornamentStyle.ordinal() & 1) << 11 | mask << 4 | lod;
        synchronized (MESHES) {
            TreeMesh mesh = MESHES.get(key);
            if (mesh == null) {
                mesh = bake(stage, decorations, ornamentStyle, lod);
                MESHES.put(key, mesh);
            }
            return mesh;
        }
    }

    static TreeMesh bake(TreeStage stage, Set<TreeDecorationSlot> decorations, int lod) {
        return bake(stage, decorations, OrnamentStyle.FESTIVE, lod);
    }

    static TreeMesh bake(TreeStage stage, Set<TreeDecorationSlot> decorations, OrnamentStyle ornamentStyle, int lod) {
        java.util.EnumSet<TreeDecorationSlot> deco = java.util.EnumSet.noneOf(TreeDecorationSlot.class);
        deco.addAll(decorations);
        deco.remove(TreeDecorationSlot.STAR);
        TreeMesh.Builder builder = new TreeMesh.Builder();
        renderDirect(new State(stage, deco, null, ornamentStyle, 0.0f), new PoseStack(), builder, TreeMesh.Builder.BAKE_LIGHT, 0, null, lod);
        return builder.build();
    }

    /**
     * World light as the model sees it. The model shades glowing parts by comparing their light to
     * {@link #FULL_BRIGHT}; a world light of exactly that value (block and sky light 15) is nudged one unit, which
     * samples the same lightmap texel, so the whole tree does not switch to glow shading.
     */
    private static int worldLight(int light) {
        return light == FULL_BRIGHT ? FULL_BRIGHT + 1 : light;
    }

    private static float spireRadius(Layout L) {
        return Math.max(0.055f, L.maxRadius * 0.085f);
    }

    private static float starBaseY(Layout L) {
        return L.topY + spireRadius(L) * 1.6f;
    }

    static void renderDirect(State s, PoseStack ps, VertexConsumer vc, int light, int overlay, @Nullable Probe probe, int lod) {
        TreeStage stage = s.stage();
        Layout L = layout(stage);
        light = worldLight(light);
        boolean baking = vc instanceof TreeMesh.Builder;
        boolean hasBaubles = s.has(TreeDecorationSlot.BAUBLES);
        boolean hasOrnaments = s.has(TreeDecorationSlot.ORNAMENTS);
        boolean hasTinsel = s.has(TreeDecorationSlot.TINSEL);
        boolean hasGarland = s.has(TreeDecorationSlot.GARLAND);
        boolean hasLights = s.has(TreeDecorationSlot.LIGHTS);
        boolean hasBows = s.has(TreeDecorationSlot.BOWS);
        float animTime = s.animTime();

        ps.pushPose();
        ps.translate(0.5f, 0.0f, 0.5f);

        switch (stage) {
            case POTTED -> renderDecoratedPot(ps, vc, light, overlay);
            case SMALL -> renderWoodenStand(ps, vc, 0.44f, light, overlay);
            case MEDIUM -> renderWoodenStand(ps, vc, 0.58f, light, overlay);
            case BIG -> renderRootBase(ps, vc, 0.24f, light, overlay);
            default -> renderRootBase(ps, vc, 0.34f, light, overlay);
        }

        // Tapered spruce bark trunk
        float trunkBottom = stage == TreeStage.POTTED ? 0.56f : 0.05f;
        float trunkMid = L.baseY + (L.topY - L.baseY) * 0.50f;
        float trunkTop = L.topY - (L.topY - L.baseY) * 0.10f;
        float tr = L.trunkRadius;
        drawBox(ps, vc, -tr, trunkBottom, -tr, tr, trunkMid, tr, T_BARK, light, overlay);
        drawBox(ps, vc, -tr * 0.72f, trunkMid, -tr * 0.72f, tr * 0.72f, trunkTop, tr * 0.72f, T_BARK, light, overlay);

        for (int w = 0; w < L.whorls; w++) {
            float wy = L.baseY + w * L.stepY;

            // Inner dark pine core
            float coreR = L.coreR[w];
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(L.coreYaw[w]));
            foliageBox(ps, vc, probe, -coreR, wy, -coreR, coreR, wy + L.stepY * 1.18f, coreR, T_PINE_DARK, light, overlay);
            ps.popPose();

            Bough[] boughs = L.boughs[w];
            for (Bough bough : boughs) {
                float bW = bough.width(), bH = bough.height(), bLen = bough.len();
                ps.pushPose();
                bough.apply(ps);
                // Main pine branch frond
                foliageBox(ps, vc, probe, -bW * 0.68f, -bH * 0.45f, 0.0f, bW * 0.68f, bH * 0.45f, bLen * 0.74f, T_PINE, light, overlay);
                // Lush upper evergreen foliage tuft
                foliageBox(ps, vc, probe, -bW * 0.52f, 0.0f, bLen * 0.15f, bW * 0.52f, bH * 0.64f, bLen * 0.86f, T_PINE_LIGHT, light, overlay);
                // Tapered overhanging pine needle tip
                foliageBox(ps, vc, probe, -bW * 0.32f, -bH * 0.34f, bLen * 0.68f, bW * 0.32f, bH * 0.28f, bLen * 1.02f, T_PINE_DARK, light, overlay);

                // Lateral feathery side sprigs on wider boughs
                if (bough.hasSprigs()) {
                    for (int side = -1; side <= 1; side += 2) {
                        ps.pushPose();
                        applySprig(ps, bough, side);
                        foliageBox(ps, vc, probe, -bW * 0.28f, -bH * 0.28f, 0.0f, bW * 0.28f, bH * 0.28f, bLen * 0.44f, side > 0 ? T_PINE_LIGHT : T_PINE, light, overlay);
                        ps.popPose();
                    }
                }
                ps.popPose();
            }

            if (w == L.whorls - 1) continue;
            float tx = L.texel[w];

            if (hasGarland && w % 3 == 0) {
                drawGarlandRing(ps, vc, boughs, L.stepY, tx, w, light, overlay, probe, lod);
            }
            if (hasTinsel && w % 3 == 2) {
                drawTinselRing(ps, vc, boughs, L.stepY, tx, w, animTime, baking, light, overlay, probe, lod);
            }

            // Hanging ornaments: baubles take every other clear spot, ornaments the rest. When only one kind is on
            // the tree it uses every spot, so a single decoration still dresses the whole tree.
            List<HangSpot> spots = L.hangs.get(w);
            for (int k = 0; k < spots.size(); k++) {
                HangSpot hang = spots.get(k);
                boolean baubleSpot = ((k + w) & 1) == 0;
                boolean bauble = hasBaubles && (baubleSpot || !hasOrnaments);
                boolean ornament = hasOrnaments && (!baubleSpot || !hasBaubles);
                int v = w * 2 + k;
                if (bauble) {
                    int[] col = BAUBLES[v % BAUBLES.length];
                    int diameter = (stage.ordinal() >= TreeStage.BIG.ordinal() && v % 3 == 0) ? 5 : 4;
                    hangBauble(ps, vc, hang, tx, col, diameter, light, overlay, probe, lod);
                } else if (ornament) {
                    if (s.ornamentStyle() == OrnamentStyle.SOVIET) {
                        switch ((v / 2) % 6) {
                            case 0 -> hangCosmonaut(ps, vc, hang, tx, light, overlay, probe, lod);
                            case 1 -> hangCucumber(ps, vc, hang, tx, light, overlay, probe, lod);
                            case 2 -> hangClock(ps, vc, hang, tx, light, overlay, probe, lod);
                            case 3 -> hangSputnik(ps, vc, hang, tx, light, overlay, probe, lod);
                            case 4 -> hangPinecone(ps, vc, hang, tx, light, overlay, probe, lod);
                            default -> hangCorn(ps, vc, hang, tx, light, overlay, probe, lod);
                        }
                    } else if ((v / 2) % 2 == 0) {
                        hangIcicle(ps, vc, hang, tx, v % 3 == 0, light, overlay, probe);
                    } else {
                        hangBell(ps, vc, hang, tx, light, overlay, probe, lod);
                    }
                } else if (stage == TreeStage.POTTED && (k + w) % 2 == 0) {
                    // Natural tiny spruce pinecones hanging organically on the bare Potted Mini Fir
                    Vector3f a = hang.anchor();
                    float pc = tx * 0.9f;
                    ps.pushPose();
                    ps.translate(a.x, a.y, a.z);
                    drawBox(ps, vc, -0.7f * pc, -1.6f * pc, -0.7f * pc, 0.7f * pc, 0.0f, 0.7f * pc, T_BARK, light, overlay);
                    drawBox(ps, vc, -1.1f * pc, -3.4f * pc, -1.1f * pc, 1.1f * pc, -1.6f * pc, 1.1f * pc, T_STAND, light, overlay);
                    drawBox(ps, vc, -0.6f * pc, -4.4f * pc, -0.6f * pc, 0.6f * pc, -3.4f * pc, 0.6f * pc, T_BARK, light, overlay);
                    ps.popPose();
                }
            }

            for (int i = 0; i < boughs.length; i++) {
                if (hasBows && L.bows[w][i] != null) {
                    pinBow(ps, vc, L.bows[w][i], tx * 0.85f, light, overlay, probe, lod);
                }

                if (hasLights) {
                    Matrix4f[] bulbs = L.lights[w][i];
                    for (int k = 0; k < bulbs.length; k++) {
                        int c = w * 2 + i + k * 3;
                        ps.pushPose();
                        ps.mulPose(bulbs[k]);
                        attach(ps, probe, "light", 0.0f, -0.25f * tx, 0.0f);
                        visible(ps, probe, "light", 0.0f, 3.0f * tx, 0.0f);
                        bulbUp(ps, vc, tx, BULBS[c % BULBS.length], c, baking ? 1.0f : twinkle(animTime, c), light, overlay, lod);
                        ps.popPose();
                    }
                }
            }
        }

        // Crisp pointed evergreen crown spire
        float topY = L.topY;
        float spireR = spireRadius(L);
        drawPyramid(ps, vc,
                new float[][]{{-spireR, topY - 0.08f, -spireR}, {spireR, topY - 0.08f, -spireR}, {spireR, topY - 0.08f, spireR}, {-spireR, topY - 0.08f, spireR}},
                0.0f, topY + spireR * 2.2f, 0.0f, T_PINE_LIGHT, light, overlay);

        if (s.star() != null) {
            renderTaperedStar(ps, vc, s.star(), stage, starBaseY(L), animTime, light, overlay);
        }

        ps.popPose();
    }

    /** From the bough frame to the frame of its side sprig (side = -1 left, +1 right). */
    private static void applySprig(PoseStack ps, Bough b, int side) {
        ps.translate(side * b.width() * 0.42f, -b.height() * 0.08f, b.len() * 0.48f);
        ps.mulPose(Axis.YP.rotationDegrees(side * 34.0f));
    }

    private static void foliageBox(PoseStack ps, VertexConsumer vc, @Nullable Probe probe,
                                   float x0, float y0, float z0, float x1, float y1, float z1,
                                   int[] tile, int light, int overlay) {
        drawBox(ps, vc, x0, y0, z0, x1, y1, z1, tile, light, overlay);
        if (probe != null) {
            probe.foliageBox(new Matrix4f(ps.last().pose()), x0, y0, z0, x1, y1, z1);
        }
    }

    private static void attach(PoseStack ps, @Nullable Probe probe, String kind, float x, float y, float z) {
        if (probe != null) {
            probe.attachment(kind, ps.last().pose().transformPosition(new Vector3f(x, y, z)));
        }
    }

    private static void visible(PoseStack ps, @Nullable Probe probe, String kind, float x, float y, float z) {
        if (probe != null) {
            probe.visible(kind, ps.last().pose().transformPosition(new Vector3f(x, y, z)));
        }
    }

    // =====================================================================================================
    // Hanging ornaments (hang plumb from a bough underside, facing outward)
    // =====================================================================================================

    /** Pushes a frame whose origin is the hang anchor, +Y up and +Z facing away from the trunk. */
    private static void pushHangFrame(PoseStack ps, HangSpot spot) {
        ps.pushPose();
        ps.translate(spot.anchor().x, spot.anchor().y, spot.anchor().z);
        ps.mulPose(Axis.YP.rotationDegrees(spot.yaw()));
    }

    private static void hangBauble(PoseStack ps, VertexConsumer vc, HangSpot spot, float t, int[] col, int d,
                                   int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "bauble", 0.0f, t, 0.0f);

        // Wire hook, its top embedded one texel into the bough (its foot hides in the cap)
        float hw = 0.5f * t;
        if (lod < LOD_FAR) {
            drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        }

        // Metal cap, exactly as wide as the top of the ball (its underside lies on the ball)
        float capHalf = (d - 2) * t * 0.5f;
        float capTop = -2 * t;
        float capBot = -3 * t;
        int[] capTile = col == T_BAUBLE_GOLD ? T_WIRE : T_CAP_GOLD;
        float r = d * t * 0.5f;
        float in = (d - 2) * t * 0.5f;
        float cy = capBot - r;
        visible(ps, probe, "bauble", 0.0f, cy, r);
        if (lod >= LOD_FAR) {
            // One box standing in for the rounded ball, hung straight from the bough
            drawBoxPx(ps, vc, -capHalf, capBot, -capHalf, capHalf, t, capHalf, capTile, t, light, overlay, 1.0f, FACE_BOTTOM);
            float b = r - 0.5f * t;
            drawBoxPx(ps, vc, -b, cy - r, -b, b, cy + r, b, col, t, light, overlay, 1.0f, 0);
            ps.popPose();
            return;
        }
        drawBoxPx(ps, vc, -capHalf, capBot, -capHalf, capHalf, capTop, capHalf, capTile, t, light, overlay, 1.0f, FACE_BOTTOM);

        // Voxel sphere: three crossed boxes (a D-texel ball with its edges rounded off)
        drawBoxPx(ps, vc, -r, cy - in, -in, r, cy + in, in, col, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, -in, cy - r, -in, in, cy + r, in, col, t, light, overlay, 1.0f, FACE_TOP);
        drawBoxPx(ps, vc, -in, cy - in, -r, in, cy + in, r, col, t, light, overlay, 1.0f, 0);

        // Glossy highlight on the outward face (upper-left)
        if (lod == LOD_FULL) {
            drawBoxPx(ps, vc, -in, cy + in - t, r - 0.5f * t, -in + t, cy + in, r + 0.15f * t, T_SHINE, t, light, overlay, 1.0f);
        }
        ps.popPose();
    }

    private static void hangBell(PoseStack ps, VertexConsumer vc, HangSpot spot, float t, int light, int overlay,
                                 @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "bell", 0.0f, t, 0.0f);
        visible(ps, probe, "bell", 0.0f, -5.5f * t, 2.0f * t);
        float hw = 0.5f * t;
        // Each part's underside lies on the wider part below it
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        // Crown, waist, flared rim, clapper
        drawBoxPx(ps, vc, -t, -3 * t, -t, t, -2 * t, t, T_BELL, t, light, overlay, 1.0f, FACE_BOTTOM);
        drawBoxPx(ps, vc, -1.5f * t, -5 * t, -1.5f * t, 1.5f * t, -3 * t, 1.5f * t, T_BELL, t, light, overlay, 1.0f, FACE_BOTTOM);
        drawBoxPx(ps, vc, -2 * t, -6 * t, -2 * t, 2 * t, -5 * t, 2 * t, T_BELL, t, light, overlay, 1.0f, 0);
        if (lod == LOD_FULL) {
            drawBoxPx(ps, vc, -0.5f * t, -7 * t, -0.5f * t, 0.5f * t, -6 * t, 0.5f * t, T_CLAPPER, t, light, overlay, 1.0f, FACE_TOP);
            // Highlight on the waist
            drawBoxPx(ps, vc, -1.5f * t, -4 * t, 1.0f * t, -0.5f * t, -3 * t, 1.65f * t, T_SHINE, t, light, overlay, 1.0f);
        }
        ps.popPose();
    }

    private static void hangIcicle(PoseStack ps, VertexConsumer vc, HangSpot spot, float t, boolean shortOne,
                                   int light, int overlay, @Nullable Probe probe) {
        // Frozen onto the bough (root embedded one texel), tapering in steps to a fine white point
        float[] widths = {2.0f, 1.5f, 1.0f, 0.5f};
        float[] lengths = shortOne ? new float[]{2.0f, 1.5f, 1.5f, 1.0f} : new float[]{2.0f, 2.0f, 2.0f, 1.5f};
        float total = -1.0f;
        for (float len : lengths) total += len;
        pushHangFrame(ps, spot);
        attach(ps, probe, "icicle", 0.0f, t * 0.5f, 0.0f);
        visible(ps, probe, "icicle", 0.0f, -(total - 0.5f) * t, 0.0f);
        float top = t;
        for (int k = 0; k < widths.length; k++) {
            float hw = widths[k] * 0.5f * t;
            float bottom = top - lengths[k] * t;
            // Below the first, each segment's top lies under the wider one above it
            drawBoxPx(ps, vc, -hw, bottom, -hw, hw, top, hw, k == widths.length - 1 ? T_ICE_TIP : T_ICE, t, light, overlay, 1.0f,
                    k > 0 ? FACE_TOP : 0);
            top = bottom;
        }
        ps.popPose();
    }

    private static void hangCosmonaut(PoseStack ps, VertexConsumer vc, HangSpot spot, float t,
                                      int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "cosmonaut", 0.0f, t, 0.0f);
        visible(ps, probe, "cosmonaut", 0.0f, -4.5f * t, 1.5f * t);
        float hw = 0.5f * t;
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        // Round white helmet with a mirrored gold visor
        drawBoxPx(ps, vc, -1.5f * t, -4.6f * t, -1.5f * t, 1.5f * t, -2.0f * t, 1.5f * t, T_COSMO_SUIT, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, -1.1f * t, -4.1f * t, 1.5f * t, 1.1f * t, -2.6f * t, 1.75f * t, T_COSMO_VISOR, t, light, overlay, 1.0f);
        // Torso with the red chest stripe, arms, backpack
        drawBoxPx(ps, vc, -1.3f * t, -7.1f * t, -1.0f * t, 1.3f * t, -4.6f * t, 1.0f * t, T_COSMO_SUIT, t, light, overlay, 1.0f, FACE_TOP);
        if (lod < LOD_FAR) {
            drawBoxPx(ps, vc, -1.0f * t, -5.6f * t, 1.0f * t, 1.0f * t, -5.1f * t, 1.2f * t, T_RIBBON, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, -2.2f * t, -6.6f * t, -0.6f * t, -1.3f * t, -4.8f * t, 0.6f * t, T_COSMO_SUIT, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, 1.3f * t, -6.6f * t, -0.6f * t, 2.2f * t, -4.8f * t, 0.6f * t, T_COSMO_SUIT, t, light, overlay, 1.0f);
        }
        if (lod == LOD_FULL) {
            drawBoxPx(ps, vc, -1.0f * t, -6.8f * t, -1.6f * t, 1.0f * t, -4.8f * t, -1.0f * t, T_STAR_FILIGREE, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, -1.2f * t, -8.4f * t, -0.8f * t, -0.2f * t, -7.1f * t, 0.8f * t, T_COSMO_SUIT, t, light, overlay, 1.0f, FACE_TOP);
            drawBoxPx(ps, vc, 0.2f * t, -8.4f * t, -0.8f * t, 1.2f * t, -7.1f * t, 0.8f * t, T_COSMO_SUIT, t, light, overlay, 1.0f, FACE_TOP);
        }
        ps.popPose();
    }

    private static void hangCucumber(PoseStack ps, VertexConsumer vc, HangSpot spot, float t,
                                     int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "cucumber", 0.0f, t, 0.0f);
        visible(ps, probe, "cucumber", 0.0f, -5.0f * t, 1.4f * t);
        float hw = 0.5f * t;
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        drawBoxPx(ps, vc, -0.8f * t, -3 * t, -0.8f * t, 0.8f * t, -2 * t, 0.8f * t, T_CAP_GOLD, t, light, overlay, 1.0f, FACE_BOTTOM);
        // A gently curved pimply glass gherkin: three segments stepping sideways as they go down
        drawBoxPx(ps, vc, -1.1f * t, -5.2f * t, -1.1f * t, 1.1f * t, -3.0f * t, 1.1f * t, T_CUCUMBER, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, -0.6f * t, -7.4f * t, -1.0f * t, 1.5f * t, -5.2f * t, 1.0f * t, T_CUCUMBER, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, 0.1f * t, -8.8f * t, -0.75f * t, 1.6f * t, -7.4f * t, 0.75f * t, T_CUCUMBER, t, light, overlay, 1.0f, 0);
        ps.popPose();
    }

    private static void hangPinecone(PoseStack ps, VertexConsumer vc, HangSpot spot, float t,
                                     int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "pinecone", 0.0f, t, 0.0f);
        visible(ps, probe, "pinecone", 0.0f, -4.5f * t, 1.5f * t);
        float hw = 0.5f * t;
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        drawBoxPx(ps, vc, -t, -3 * t, -t, t, -2 * t, t, T_CAP_GOLD, t, light, overlay, 1.0f, FACE_BOTTOM);
        // Stacked scale rings, every other one turned 45 degrees so the cone reads as overlapping scales
        float[][] rings = {{1.4f, 3.0f, 4.1f}, {1.8f, 4.1f, 5.3f}, {1.7f, 5.3f, 6.5f}, {1.3f, 6.5f, 7.6f}, {0.8f, 7.6f, 8.6f}};
        int count = lod == LOD_FAR ? 3 : rings.length;
        for (int i = 0; i < count; i++) {
            float r = rings[i][0];
            ps.pushPose();
            if ((i & 1) == 1) {
                ps.mulPose(Axis.YP.rotationDegrees(45.0f));
            }
            drawBoxPx(ps, vc, -r * t, -rings[i][2] * t, -r * t, r * t, -rings[i][1] * t, r * t, T_PINECONE_GOLD, t,
                    light, overlay, 1.0f, 0);
            ps.popPose();
        }
        ps.popPose();
    }

    private static void hangClock(PoseStack ps, VertexConsumer vc, HangSpot spot, float t,
                                  int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "clock", 0.0f, t, 0.0f);
        visible(ps, probe, "clock", 0.0f, -4.5f * t, 1.2f * t);
        float hw = 0.5f * t;
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        // Hanging ring and crown on top of a rounded gold case
        drawBoxPx(ps, vc, -0.6f * t, -2.6f * t, -0.5f * t, 0.6f * t, -2.0f * t, 0.5f * t, T_CAP_GOLD, t, light, overlay, 1.0f);
        drawBoxPx(ps, vc, -1.4f * t, -6.6f * t, -0.7f * t, 1.4f * t, -2.6f * t, 0.7f * t, T_STAR_GOLD, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, -1.9f * t, -6.0f * t, -0.7f * t, 1.9f * t, -3.2f * t, 0.7f * t, T_STAR_GOLD, t, light, overlay, 1.0f, 0);
        if (lod < LOD_FAR) {
            // Ivory dial on both sides, hands at five to midnight
            for (int side = -1; side <= 1; side += 2) {
                float z0 = side > 0 ? 0.7f * t : -0.85f * t;
                float z1 = side > 0 ? 0.85f * t : -0.7f * t;
                drawBoxPx(ps, vc, -1.2f * t, -6.1f * t, z0, 1.2f * t, -3.1f * t, z1, T_CLOCK_FACE, t, light, overlay, 1.0f);
                if (lod == LOD_FULL) {
                    float h0 = side > 0 ? 0.85f * t : -0.95f * t;
                    float h1 = side > 0 ? 0.95f * t : -0.85f * t;
                    drawBoxPx(ps, vc, -0.15f * t, -4.7f * t, h0, 0.15f * t, -3.4f * t, h1, T_WIRE, t, light, overlay, 0.35f);
                    drawBoxPx(ps, vc, -0.55f * t, -4.7f * t, h0, -0.15f * t, -3.9f * t, h1, T_WIRE, t, light, overlay, 0.35f);
                }
            }
        }
        ps.popPose();
    }

    private static void hangSputnik(PoseStack ps, VertexConsumer vc, HangSpot spot, float t,
                                    int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "sputnik", 0.0f, t, 0.0f);
        visible(ps, probe, "sputnik", 0.0f, -4.2f * t, 1.6f * t);
        float hw = 0.5f * t;
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        drawBoxPx(ps, vc, -0.7f * t, -2.7f * t, -0.7f * t, 0.7f * t, -2 * t, 0.7f * t, T_CAP_GOLD, t, light, overlay, 1.0f, FACE_BOTTOM);
        // Polished silver ball with four swept-back antennae
        drawBoxPx(ps, vc, -1.5f * t, -5.6f * t, -1.5f * t, 1.5f * t, -2.7f * t, 1.5f * t, T_BAUBLE_SILVER, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, -1.1f * t, -6.0f * t, -1.1f * t, 1.1f * t, -5.6f * t, 1.1f * t, T_BAUBLE_SILVER, t, light, overlay, 1.0f, FACE_TOP);
        if (lod < LOD_FAR) {
            for (int k = 0; k < 4; k++) {
                ps.pushPose();
                ps.translate(0.0f, -4.4f * t, 0.0f);
                ps.mulPose(Axis.YP.rotationDegrees(45.0f + 90.0f * k));
                ps.translate(0.0f, 0.0f, 1.2f * t);
                ps.mulPose(Axis.XP.rotationDegrees(55.0f));
                drawBoxPx(ps, vc, -0.15f * t, -4.2f * t, -0.15f * t, 0.15f * t, 0.0f, 0.15f * t, T_WIRE, t, light, overlay, 1.0f);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    private static void hangCorn(PoseStack ps, VertexConsumer vc, HangSpot spot, float t,
                                 int light, int overlay, @Nullable Probe probe, int lod) {
        pushHangFrame(ps, spot);
        attach(ps, probe, "corn", 0.0f, t, 0.0f);
        visible(ps, probe, "corn", 0.0f, -5.0f * t, 1.3f * t);
        float hw = 0.5f * t;
        drawBoxPx(ps, vc, -hw, -2 * t, -hw, hw, t, hw, T_WIRE, t, light, overlay, 1.0f, FACE_BOTTOM);
        drawBoxPx(ps, vc, -0.8f * t, -3 * t, -0.8f * t, 0.8f * t, -2 * t, 0.8f * t, T_CAP_GOLD, t, light, overlay, 1.0f, FACE_BOTTOM);
        // Yellow glass cob in green husk leaves
        drawBoxPx(ps, vc, -1.1f * t, -7.8f * t, -1.1f * t, 1.1f * t, -3.0f * t, 1.1f * t, T_CORN, t, light, overlay, 1.0f, 0);
        drawBoxPx(ps, vc, -0.7f * t, -8.7f * t, -0.7f * t, 0.7f * t, -7.8f * t, 0.7f * t, T_CORN, t, light, overlay, 1.0f, FACE_TOP);
        if (lod < LOD_FAR) {
            drawBoxPx(ps, vc, -1.5f * t, -6.6f * t, -0.9f * t, -1.1f * t, -3.0f * t, 0.9f * t, T_HOLLY, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, 1.1f * t, -6.6f * t, -0.9f * t, 1.5f * t, -3.0f * t, 0.9f * t, T_HOLLY, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, -0.9f * t, -5.4f * t, -1.5f * t, 0.9f * t, -3.0f * t, -1.1f * t, T_HOLLY, t, light, overlay, 1.0f);
        }
        ps.popPose();
    }

    // =====================================================================================================
    // Bows (pinned to the front of a bough tip or tuft, facing outward, tails hanging free)
    // =====================================================================================================

    private static void pinBow(PoseStack ps, VertexConsumer vc, Matrix4f spot, float t, int light, int overlay,
                               @Nullable Probe probe, int lod) {
        ps.pushPose();
        ps.mulPose(spot);
        attach(ps, probe, "bow", 0.0f, 0.0f, -0.5f * t);
        visible(ps, probe, "bow", 0.0f, 0.0f, 1.1f * t);
        visible(ps, probe, "bow", -1.5f * t, -3.5f * t, 0.45f * t);
        visible(ps, probe, "bow", 1.5f * t, -3.5f * t, 0.45f * t);

        // Knot (stands proud of the loops so no faces are coplanar)
        drawBoxPx(ps, vc, -t, -t, -1.1f * t, t, t, 1.1f * t, T_KNOT, t, light, overlay, 1.0f);
        for (int side = -1; side <= 1; side += 2) {
            // Inner fold of the loop, outer puffed loop
            if (lod == LOD_FULL) box(ps, vc, side, 1, 2, -1, 1, 0.7f, T_RIBBON_DARK, t, light, overlay);
            box(ps, vc, side, lod == LOD_FULL ? 2 : 1, 3.5f, -1.5f, 1.5f, 0.9f, T_RIBBON, t, light, overlay);
            // Ribbon tail stepping down and outward
            if (lod < LOD_FAR) box(ps, vc, side, 0.5f, 1.5f, -3, -1, 0.5f, T_RIBBON, t, light, overlay);
            if (lod == LOD_FULL) box(ps, vc, side, 1.0f, 2.0f, -4, -3, 0.45f, T_RIBBON_DARK, t, light, overlay);
        }
        ps.popPose();
    }

    /** Mirrored helper for bows: x from |xa|..|xb| on the given side, y from ya..yb, z +-halfZ, all in texels. */
    private static void box(PoseStack ps, VertexConsumer vc, int side, float xa, float xb, float ya, float yb, float halfZ,
                            int[] tile, float t, int light, int overlay) {
        float x0 = side > 0 ? xa : -xb;
        float x1 = side > 0 ? xb : -xa;
        drawBoxPx(ps, vc, x0 * t, ya * t, -halfZ * t, x1 * t, yb * t, halfZ * t, tile, t, light, overlay, 1.0f);
    }

    // =====================================================================================================
    // Lights (glowing bulbs at checked, visible spots on each bough)
    // =====================================================================================================

    static float twinkle(float animTime, int phase) {
        return 0.80f + 0.20f * (float) Math.sin(animTime * 0.09f + phase * 1.7f);
    }

    /** Whether tinsel strand {@code h} is catching the light right now. */
    static boolean glint(float animTime, int h) {
        return ((animTime * 0.035f + (h % 17) * 0.137f) % 1.0f) < 0.10f;
    }

    /** Marks the vertices that follow as animated, when the tree is being baked (no-op otherwise). */
    private static void tag(VertexConsumer vc, int tag) {
        if (vc instanceof TreeMesh.Builder b) b.tag = tag;
    }

    /** A bulb on its socket, growing along local +Y from the origin (the socket is half embedded). */
    private static void bulbUp(PoseStack ps, VertexConsumer vc, float t, int[] bulb, int phase, float glow, int light, int overlay, int lod) {
        int lit = FULL_BRIGHT;
        if (lod >= LOD_FAR) {
            // Just the glowing glass, from inside the bough
            tag(vc, TreeMesh.TAG_TWINKLE | phase);
            drawBoxPx(ps, vc, -0.8f * t, -0.5f * t, -0.8f * t, 0.8f * t, 2.5f * t, 0.8f * t, bulb, t, lit, overlay, glow, 0);
            tag(vc, TreeMesh.TAG_NONE);
            return;
        }
        drawBoxPx(ps, vc, -t, -0.5f * t, -t, t, 0.5f * t, t, T_SOCKET, t, light, overlay, 1.0f);
        tag(vc, TreeMesh.TAG_TWINKLE | phase);
        // Glass on the socket, then its tip on the glass: their undersides are covered
        drawBoxPx(ps, vc, -0.8f * t, 0.5f * t, -0.8f * t, 0.8f * t, 2.5f * t, 0.8f * t, bulb, t, lit, overlay, glow, FACE_BOTTOM);
        if (lod == LOD_FULL) {
            drawBoxPx(ps, vc, -0.4f * t, 2.5f * t, -0.4f * t, 0.4f * t, 3.2f * t, 0.4f * t, bulb, t, lit, overlay, glow, FACE_BOTTOM);
        }
        tag(vc, TreeMesh.TAG_NONE);
    }

    // =====================================================================================================
    // Garland & tinsel swags (draped from the top of one bough tip to the next)
    // =====================================================================================================

    private static Vector3f swagAnchor(Bough b) {
        return b.point(0.0f, b.height() * 0.28f, b.len() * 0.93f);
    }

    private static Vector3f swagPoint(Vector3f a, Vector3f c, float sag, float lift, float t) {
        return new Vector3f(
                a.x + (c.x - a.x) * t,
                a.y + (c.y - a.y) * t + lift - sag * 4.0f * t * (1.0f - t),
                a.z + (c.z - a.z) * t);
    }

    /** Pushes a frame at {@code p} whose +Z axis points along {@code dir}. */
    private static void pushAlong(PoseStack ps, Vector3f p, Vector3f dir) {
        float horiz = (float) Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
        float up = (float) Math.toDegrees(Math.atan2(dir.y, horiz));
        ps.pushPose();
        ps.translate(p.x, p.y, p.z);
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.mulPose(Axis.XP.rotationDegrees(-up));
    }

    private static void drawGarlandRing(PoseStack ps, VertexConsumer vc, Bough[] boughs, float stepY, float t, int w,
                                        int light, int overlay, @Nullable Probe probe, int lod) {
        float leaf = 2.4f * t;
        float lift = leaf * 0.30f;
        int n = boughs.length;
        for (int i = 0; i < n; i++) {
            Vector3f a = swagAnchor(boughs[i]);
            Vector3f c = swagAnchor(boughs[(i + 1) % n]);
            attach(ps, probe, "garland", a.x, a.y, a.z);
            float chord = a.distance(c);
            float sag = Math.min(chord * 0.22f, stepY * 0.55f);
            int fullBeads = Math.max(4, (int) Math.ceil(chord / (leaf * 0.75f)));
            // Far away, half as many leaf clusters, each stretched along the rope to close the gaps
            int beads = lod >= LOD_FAR ? Math.max(3, fullBeads / 2) : fullBeads;
            float along = (float) fullBeads / beads;

            for (int k = 0; k < beads; k++) {
                float tt = (float) k / beads;
                Vector3f p = swagPoint(a, c, sag, lift, tt);
                Vector3f dir = swagPoint(a, c, sag, lift, Math.min(1.0f, tt + 0.02f))
                        .sub(swagPoint(a, c, sag, lift, Math.max(0.0f, tt - 0.02f)));

                // Fluffy holly leaf cluster, alternately rolled around the rope
                pushAlong(ps, p, dir);
                float roll = (k % 2 == 0 ? 28.0f : -22.0f) + ((w * 5 + i * 3 + k) % 3) * 6.0f;
                ps.mulPose(Axis.ZP.rotationDegrees(roll));
                drawBoxPx(ps, vc, -leaf * 0.55f, -leaf * 0.38f, -leaf * 0.5f * along, leaf * 0.55f, leaf * 0.38f, leaf * 0.5f * along, T_HOLLY, t, light, overlay, 1.0f);
                ps.popPose();

                // Red berry pairs and a gold bead at the bottom of the swag, on the outward side
                Vector3f out = new Vector3f(p.x, 0.0f, p.z);
                if (out.lengthSquared() < 1.0e-6f) continue;
                out.normalize();
                float yaw = (float) Math.toDegrees(Math.atan2(out.x, out.z));
                boolean middle = k == beads / 2;
                if (middle || (k % 3 == 1 && lod == LOD_FULL)) {
                    ps.pushPose();
                    ps.translate(p.x + out.x * leaf * 0.42f, p.y + leaf * 0.12f, p.z + out.z * leaf * 0.42f);
                    ps.mulPose(Axis.YP.rotationDegrees(yaw));
                    if (middle) {
                        drawBoxPx(ps, vc, -t, -t, -t, t, t, t, T_BEAD_GOLD, t, light, overlay, 1.0f);
                    } else {
                        drawBoxPx(ps, vc, -1.2f * t, -0.6f * t, -0.6f * t, 0.0f, 0.6f * t, 0.6f * t, T_BERRY, t, light, overlay, 1.0f);
                        drawBoxPx(ps, vc, 0.1f * t, -0.2f * t, -0.5f * t, 1.3f * t, 1.0f * t, 0.7f * t, T_BERRY, t, light, overlay, 1.0f);
                    }
                    ps.popPose();
                }
            }
        }
    }

    private static void drawTinselRing(PoseStack ps, VertexConsumer vc, Bough[] boughs, float stepY, float t, int w,
                                       float animTime, boolean baking, int light, int overlay, @Nullable Probe probe, int lod) {
        float th = 0.45f * t;
        int n = boughs.length;
        for (int i = 0; i < n; i++) {
            Vector3f a = swagAnchor(boughs[i]);
            Vector3f c = swagAnchor(boughs[(i + 1) % n]);
            attach(ps, probe, "tinsel", a.x, a.y, a.z);
            float chord = a.distance(c);
            float sag = Math.min(chord * 0.16f, stepY * 0.45f);
            int segs = Math.max(6, (int) Math.ceil(chord / (2.5f * t)));
            if (lod >= LOD_FAR) segs = Math.max(4, segs / 2);

            Vector3f prev = swagPoint(a, c, sag, th, 0.0f);
            for (int k = 1; k <= segs; k++) {
                Vector3f next = swagPoint(a, c, sag, th, (float) k / segs);
                Vector3f dir = new Vector3f(next).sub(prev);
                float len = dir.length();

                // Twisted silver/gold strand; segments overlap at the joints so the curve is continuous
                pushAlong(ps, prev, dir);
                ps.mulPose(Axis.ZP.rotationDegrees(45.0f));
                drawBoxPx(ps, vc, -th, -th, -th, th, th, len + th, k % 2 == 0 ? T_TINSEL_SILVER : T_TINSEL_GOLD, t, light, overlay, 1.0f);
                ps.popPose();

                // Fine shimmering fringe under the rope, a few strands glinting
                if (k < segs && k % 2 == 1 && lod == LOD_FULL) {
                    int h = w * 13 + i * 7 + k * 5;
                    float drip = (1.2f + (h % 3) * 0.5f) * t;
                    // A glint only lights the strand up; it keeps its normal face shading
                    boolean lit = !baking && glint(animTime, h);
                    tag(vc, TreeMesh.TAG_GLINT | h);
                    drawBoxPx(ps, vc, next.x - 0.2f * t, next.y - th - drip, next.z - 0.2f * t,
                            next.x + 0.2f * t, next.y - 0.3f * th, next.z + 0.2f * t,
                            h % 2 == 0 ? T_TINSEL_SILVER : T_TINSEL_GOLD, t, lit ? FULL_BRIGHT : light, false, overlay, 1.0f, 0);
                    tag(vc, TreeMesh.TAG_NONE);
                }
                prev = next;
            }
        }
    }

    // =====================================================================================================
    // Bases & star (unchanged designs)
    // =====================================================================================================

    private static void renderDecoratedPot(PoseStack ps, VertexConsumer vc, int light, int overlay) {
        // Sculpted terracotta Decorated Pot: tapered foot, tall urn body, ochre relief bands,
        // corner pilasters, festive holly crest on all 4 sides, constricted neck, rolled rim & soil!
        // Tapered foot
        drawBox(ps, vc, -0.21f, 0.00f, -0.21f, 0.21f, 0.05f, 0.21f, T_POT_RIM, light, overlay);
        // Main terracotta urn body
        drawBox(ps, vc, -0.27f, 0.05f, -0.27f, 0.27f, 0.42f, 0.27f, T_POT_BODY, light, overlay);
        // Double carved ochre relief bands (stepped cleanly outward so zero Z-fighting!)
        drawBox(ps, vc, -0.282f, 0.10f, -0.282f, 0.282f, 0.14f, 0.282f, T_POT_BAND, light, overlay);
        drawBox(ps, vc, -0.282f, 0.32f, -0.282f, 0.282f, 0.36f, 0.282f, T_POT_BAND, light, overlay);
        // Subtle terracotta corner pilasters framing the 4 carved faces
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                float cx = sx * 0.255f;
                float cz = sz * 0.255f;
                drawBox(ps, vc, cx - 0.030f, 0.052f, cz - 0.030f, cx + 0.030f, 0.416f, cz + 0.030f, T_POT_RIM, light, overlay);
            }
        }
        // Festive holly-and-berry relief crest centered on all 4 faces (fixed texel density via drawBoxPx!)
        float t = 1.0f / 40.0f;
        for (int side = 0; side < 4; side++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(side * 90.0f));
            ps.translate(0.0f, 0.23f, 0.274f);
            // Left & right angled holly leaves
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(22.0f));
            drawBoxPx(ps, vc, -3.2f * t, -0.9f * t, 0.0f, -0.3f * t, 0.9f * t, 0.7f * t, T_HOLLY, t, light, overlay, 1.0f);
            ps.popPose();
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotationDegrees(-22.0f));
            drawBoxPx(ps, vc, 0.3f * t, -0.9f * t, 0.0f, 3.2f * t, 0.9f * t, 0.7f * t, T_HOLLY, t, light, overlay, 1.0f);
            ps.popPose();
            // Crimson winter berry cluster in center + gold diamond accents
            drawBoxPx(ps, vc, -0.8f * t, -0.8f * t, 0.2f * t, 0.8f * t, 0.8f * t, 1.2f * t, T_BERRY, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, -0.55f * t, 1.4f * t, 0.0f, 0.55f * t, 2.5f * t, 0.6f * t, T_BEAD_GOLD, t, light, overlay, 1.0f);
            drawBoxPx(ps, vc, -0.55f * t, -2.5f * t, 0.0f, 0.55f * t, -1.4f * t, 0.6f * t, T_BEAD_GOLD, t, light, overlay, 1.0f);
            ps.popPose();
        }
        // Tapered shoulder, constricted ceramic neck, thick rolled terracotta rim & dark soil!
        drawBox(ps, vc, -0.22f, 0.42f, -0.22f, 0.22f, 0.47f, 0.22f, T_POT_RIM, light, overlay);
        drawBox(ps, vc, -0.15f, 0.47f, -0.15f, 0.15f, 0.54f, 0.15f, T_POT_BODY, light, overlay);
        drawBox(ps, vc, -0.21f, 0.54f, -0.21f, 0.21f, 0.61f, 0.21f, T_POT_RIM, light, overlay);
        drawBox(ps, vc, -0.16f, 0.57f, -0.16f, 0.16f, 0.62f, 0.16f, T_SOIL, light, overlay);
        // Cute festive holly berries & greenery tucked onto the potting soil around the mini trunk
        drawBoxPx(ps, vc, 0.06f, 0.61f, 0.05f, 0.06f + 2.2f * t, 0.61f + 0.9f * t, 0.05f + 1.4f * t, T_HOLLY, t, light, overlay, 1.0f);
        drawBoxPx(ps, vc, 0.08f, 0.61f + 0.8f * t, 0.06f, 0.08f + 1.1f * t, 0.61f + 1.9f * t, 0.06f + 1.1f * t, T_BERRY, t, light, overlay, 1.0f);
        drawBoxPx(ps, vc, -0.12f, 0.61f, -0.09f, -0.12f + 2.0f * t, 0.61f + 0.9f * t, -0.09f + 1.4f * t, T_HOLLY, t, light, overlay, 1.0f);
        drawBoxPx(ps, vc, -0.10f, 0.61f + 0.8f * t, -0.08f, -0.10f + 1.1f * t, 0.61f + 1.9f * t, -0.08f + 1.1f * t, T_BERRY, t, light, overlay, 1.0f);
    }

    private static void renderWoodenStand(PoseStack ps, VertexConsumer vc, float armLen, int light, int overlay) {
        drawBox(ps, vc, -armLen, 0.0f, -0.06f, armLen, 0.075f, 0.06f, T_STAND, light, overlay);
        drawBox(ps, vc, -0.06f, 0.0f, -armLen, 0.06f, 0.075f, armLen, T_STAND, light, overlay);
        drawBox(ps, vc, -0.14f, 0.04f, -0.14f, 0.14f, 0.22f, 0.14f, T_STAND, light, overlay);
    }

    private static void renderRootBase(PoseStack ps, VertexConsumer vc, float rootSize, int light, int overlay) {
        for (int ang : new int[]{0, 45, 90, 135}) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(ang));
            drawBox(ps, vc, -rootSize * 1.55f, 0.0f, -rootSize * 0.42f, rootSize * 1.55f, rootSize * 0.65f, rootSize * 0.42f, T_BARK, light, overlay);
            ps.popPose();
        }
        drawBox(ps, vc, -rootSize * 0.95f, 0.0f, -rootSize * 0.95f, rootSize * 0.95f, rootSize * 1.15f, rootSize * 0.95f, T_BARK, light, overlay);
    }

    private static void renderTaperedStar(PoseStack ps, VertexConsumer vc, StarTier tier, TreeStage stage,
                                          float baseY, float animTime, int light, int overlay) {
        ps.pushPose();
        ps.translate(0.0f, baseY, 0.0f);
        int fb = FULL_BRIGHT;

        switch (tier) {
            case RED_STAR -> {
                // Kremlin ruby star on a brass spire: five flat, two-sided rays, each cut into a light and a dark
                // facet, set in a thinner gold frame that shows as a rim round the ruby; slowly turning.
                float scale = switch (stage) {
                    case POTTED, SMALL -> 0.85f;
                    case MEDIUM -> 1.15f;
                    case BIG -> 1.45f;
                    case HUGE -> 1.75f;
                };
                float t = 1.0f / 40.0f;
                float cy = 0.27f * scale;
                float rod = 0.016f * scale;
                drawBoxPx(ps, vc, -0.036f * scale, -0.03f, -0.036f * scale, 0.036f * scale, 0.025f, 0.036f * scale, T_STAR_FILIGREE, t, light, overlay, 1.0f);
                drawBoxPx(ps, vc, -rod, 0.025f, -rod, rod, cy - 0.14f * scale, rod, T_STAR_FILIGREE, t, light, overlay, 1.0f);
                float ball = 0.03f * scale;
                drawBoxPx(ps, vc, -ball, cy - 0.20f * scale, -ball, ball, cy - 0.14f * scale, ball, T_STAR_GOLD, t, fb, overlay, 1.0f);

                ps.pushPose();
                ps.translate(0.0f, cy, 0.0f);
                ps.mulPose(Axis.YP.rotationDegrees((animTime * 0.6f) % 360.0f));
                for (int i = 0; i < 5; i++) {
                    float ang = i * 72.0f;
                    drawStarSpike(ps, vc, 0.0f, ang, 0.275f * scale, 0.088f * scale, 0.024f * scale, 0.0f, T_STAR_FILIGREE, t, fb, overlay);
                    drawFacetSpike(ps, vc, ang, 0.238f * scale, 0.071f * scale, 0.046f * scale, T_STAR_RUBY_LIGHT, T_STAR_RUBY_DARK, t, fb, overlay);
                }
                float c = 0.022f * scale;
                drawBoxPx(ps, vc, -c, -c, -0.05f * scale, c, c, 0.05f * scale, T_STAR_RUBY_CORE, t, fb, overlay, 1.0f);
                ps.popPose();
            }
            case GOLDEN_STAR -> {
                float t = 1.0f / 40.0f;
                float cy = 0.24f;
                drawBoxPx(ps, vc, -0.032f, -0.03f, -0.032f, 0.032f, 0.08f, 0.032f, T_STAR_BRASS, t, light, overlay, 1.0f);
                drawBoxPx(ps, vc, -0.022f, 0.08f, -0.022f, 0.022f, cy - 0.04f, 0.022f, T_STAR_GOLD, t, fb, overlay, 1.0f);
                for (int i = 0; i < 5; i++) {
                    drawStarSpike(ps, vc, cy, i * 72.0f, 0.25f, 0.068f, 0.055f, 0.0f, T_STAR_GOLD, t, fb, overlay);
                    drawStarSpike(ps, vc, cy, i * 72.0f + 36.0f, 0.135f, 0.042f, 0.038f, 0.0f, T_STAR_AMBER, t, fb, overlay);
                }
            }
            case GRAND_STAR -> {
                float t = 1.0f / 32.0f;
                float cy = 0.44f;
                drawBoxPx(ps, vc, -0.06f, -0.04f, -0.06f, 0.06f, 0.05f, 0.06f, T_STAR_AMBER, t, light, overlay, 1.0f);
                drawBoxPx(ps, vc, -0.032f, 0.05f, -0.032f, 0.032f, cy - 0.10f, 0.032f, T_STAR_GOLD, t, fb, overlay, 1.0f);

                ps.pushPose();
                ps.translate(0.0f, cy, 0.0f);
                ps.mulPose(Axis.YP.rotationDegrees((animTime * 0.9f) % 360.0f));

                float[][] primaries = {{0, 0.50f}, {90, 0.42f}, {180, 0.44f}, {270, 0.42f}};
                for (float[] p : primaries) {
                    drawStarSpike(ps, vc, 0.0f, p[0], p[1], 0.088f, 0.068f, 0.0f, T_STAR_GOLD, t, fb, overlay);
                    drawStarSpike(ps, vc, 0.0f, p[0], p[1] * 0.82f, 0.072f, 0.058f, 90.0f, T_STAR_AMBER, t, fb, overlay);
                }
                for (float ang : new float[]{45, 135, 225, 315}) {
                    drawStarSpike(ps, vc, 0.0f, ang, 0.32f, 0.054f, 0.044f, 0.0f, T_STAR_CRYSTAL, t, fb, overlay);
                    drawStarSpike(ps, vc, 0.0f, ang, 0.27f, 0.048f, 0.040f, 90.0f, T_STAR_CRYSTAL, t, fb, overlay);
                }
                float cr = 0.095f;
                float[][] octTop = {{cr, 0, 0}, {0, 0, cr}, {-cr, 0, 0}, {0, 0, -cr}};
                float[][] octBot = {{0, 0, -cr}, {-cr, 0, 0}, {0, 0, cr}, {cr, 0, 0}};
                drawPyramidPx(ps, vc, octTop, 0, cr * 1.15f, 0, T_STAR_DIAMOND, t, fb, overlay, false);
                drawPyramidPx(ps, vc, octBot, 0, -cr * 1.15f, 0, T_STAR_DIAMOND, t, fb, overlay, false);

                float ringR = 0.26f;
                for (int seg = 0; seg < 12; seg++) {
                    double a0 = Math.toRadians(seg * 30.0);
                    double a1 = Math.toRadians((seg + 1) * 30.0);
                    float mx = (float) ((Math.cos(a0) + Math.cos(a1)) * 0.5 * ringR);
                    float my = (float) ((Math.sin(a0) + Math.sin(a1)) * 0.5 * ringR);
                    float segDeg = (float) Math.toDegrees(Math.atan2(Math.sin(a1) - Math.sin(a0), Math.cos(a1) - Math.cos(a0)));
                    ps.pushPose();
                    ps.translate(mx, my, 0.0f);
                    ps.mulPose(Axis.ZP.rotationDegrees(segDeg));
                    drawBoxPx(ps, vc, -0.072f, -0.014f, -0.014f, 0.072f, 0.014f, 0.014f, T_STAR_GOLD, t, fb, overlay, 1.0f);
                    ps.popPose();
                }
                ps.popPose();
            }
            default -> {
                float t = 1.0f / 48.0f;
                float cy = 0.11f;
                drawBoxPx(ps, vc, -0.02f, -0.02f, -0.02f, 0.02f, cy, 0.02f, T_STAR_BRASS, t, light, overlay, 1.0f);
                for (int i = 0; i < 5; i++) {
                    drawStarSpike(ps, vc, cy, i * 72.0f, 0.145f, 0.042f, 0.032f, 0.0f, T_STAR_BRASS, t, light, overlay);
                }
                drawBoxPx(ps, vc, -0.032f, cy - 0.032f, -0.036f, 0.032f, cy + 0.032f, 0.036f, T_STAR_GOLD, t, fb, overlay, 1.0f);
            }
        }
        ps.popPose();
    }

    private static void drawStarSpike(PoseStack ps, VertexConsumer vc, float cy, float angleDeg,
                                      float length, float baseR, float thickness, float yRotDeg,
                                      int[] tile, float texel, int light, int overlay) {
        double rad = Math.toRadians(angleDeg);
        float ca = (float) Math.cos(rad);
        float sa = (float) Math.sin(rad);
        float[][] base = {
                {ca * baseR, -sa * baseR, 0.0f},
                {0.0f, 0.0f, thickness},
                {-ca * baseR, sa * baseR, 0.0f},
                {0.0f, 0.0f, -thickness}
        };
        ps.pushPose();
        ps.translate(0.0f, cy, 0.0f);
        if (yRotDeg != 0.0f) {
            ps.mulPose(Axis.YP.rotationDegrees(yRotDeg));
        }
        // The base sits inside the star's core, so it is never seen
        drawPyramidPx(ps, vc, base, sa * length, ca * length, 0.0f, tile, texel, light, overlay, false);
        ps.popPose();
    }

    /**
     * A flat star ray split down its middle into two half-pyramids, each with its own tile, so one side of the ray
     * reads as lit glass and the other as shadowed glass (both front and back).
     */
    private static void drawFacetSpike(PoseStack ps, VertexConsumer vc, float angleDeg, float length, float baseR,
                                       float thickness, int[] lightTile, int[] darkTile, float texel, int light,
                                       int overlay) {
        double rad = Math.toRadians(angleDeg);
        float ca = (float) Math.cos(rad);
        float sa = (float) Math.sin(rad);
        float[] side = {ca * baseR, -sa * baseR, 0.0f};
        float[] other = {-ca * baseR, sa * baseR, 0.0f};
        float[] front = {0.0f, 0.0f, thickness};
        float[] back = {0.0f, 0.0f, -thickness};
        float[] mid = {0.0f, 0.0f, 0.0f};
        drawPyramidPx(ps, vc, new float[][]{side, front, mid, back}, sa * length, ca * length, 0.0f, lightTile, texel, light, overlay, false);
        drawPyramidPx(ps, vc, new float[][]{mid, front, other, back}, sa * length, ca * length, 0.0f, darkTile, texel, light, overlay, false);
    }

    // =====================================================================================================
    // Primitives
    // =====================================================================================================

    static void drawPyramid(PoseStack ps, VertexConsumer vc, float[][] base, float ax, float ay, float az,
                            int[] tile, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + UV_PAD;
        float u1 = (tile[0] + 1) * TILE - UV_PAD;
        float v0 = tile[1] * TILE + UV_PAD;
        float v1 = (tile[1] + 1) * TILE - UV_PAD;
        float um = (u0 + u1) * 0.5f;

        for (int i = 0; i < 4; i++) {
            float[] p0 = base[i];
            float[] p1 = base[(i + 1) % 4];
            float e1x = p1[0] - p0[0], e1y = p1[1] - p0[1], e1z = p1[2] - p0[2];
            float e2x = ax - p0[0], e2y = ay - p0[1], e2z = az - p0[2];
            float nx = e1y * e2z - e1z * e2y;
            float ny = e1z * e2x - e1x * e2z;
            float nz = e1x * e2y - e1y * e2x;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-5f) continue;
            nx /= len;
            ny /= len;
            nz /= len;
            float shade = light == FULL_BRIGHT ? 1.0f : (0.76f + 0.24f * Math.max(0.0f, ny));
            quad(vc, mat, pose, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], ax, ay, az, ax, ay, az,
                    u0, v1, u1, v0, nx, ny, nz, shade, light, overlay);
        }
        quad(vc, mat, pose,
                base[0][0], base[0][1], base[0][2],
                base[3][0], base[3][1], base[3][2],
                base[2][0], base[2][1], base[2][2],
                base[1][0], base[1][1], base[1][2],
                u0, v0, um, v1, 0, -1, 0, light == FULL_BRIGHT ? 0.95f : 0.62f, light, overlay);
    }

    /**
     * Pyramid with every face textured at a fixed texel density: each face is unfolded flat into the tile, so its
     * texture is never stretched or sheared whatever the face's shape.
     */
    static void drawPyramidPx(PoseStack ps, VertexConsumer vc, float[][] base, float ax, float ay, float az,
                              int[] tile, float texel, int light, int overlay, boolean withBase) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        boolean fb = light == FULL_BRIGHT;
        float[] apex = {ax, ay, az};
        int seed = Float.floatToIntBits(ax * 7.31f + ay * 3.17f + az * 5.53f + base[0][0] * 2.9f + base[0][1] * 4.1f)
                * 0x9E3779B1 + tile[0] * 31 + tile[1] * 131;

        for (int i = 0; i < 4; i++) {
            float[] p0 = base[i];
            float[] p1 = base[(i + 1) % 4];
            float e1x = p1[0] - p0[0], e1y = p1[1] - p0[1], e1z = p1[2] - p0[2];
            float e2x = ax - p0[0], e2y = ay - p0[1], e2z = az - p0[2];
            float nx = e1y * e2z - e1z * e2y;
            float ny = e1z * e2x - e1x * e2z;
            float nz = e1x * e2y - e1y * e2x;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-5f) continue;
            nx /= len;
            ny /= len;
            nz /= len;
            // Facets keep a little shading even when glowing, so the star reads as cut, not flat
            float shade = fb ? (0.84f + 0.16f * (0.5f + 0.5f * ny) - (i & 1) * 0.04f) : (0.76f + 0.24f * Math.max(0.0f, ny));
            float[][] pts = {p0, p1, apex, apex};
            quadUv(vc, mat, pose, pts, planarUv(pts, tile, seed * (2 * i + 3) + i, texel), nx, ny, nz, shade, light, overlay);
        }
        if (withBase) {
            float[][] pts = {base[0], base[3], base[2], base[1]};
            float e1x = pts[1][0] - pts[0][0], e1y = pts[1][1] - pts[0][1], e1z = pts[1][2] - pts[0][2];
            float e2x = pts[2][0] - pts[0][0], e2y = pts[2][1] - pts[0][1], e2z = pts[2][2] - pts[0][2];
            float nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-5f) {
                quadUv(vc, mat, pose, pts, planarUv(pts, tile, seed * 17 + 9, texel), nx / len, ny / len, nz / len,
                        fb ? 0.92f : 0.62f, light, overlay);
            }
        }
    }

    /**
     * Per-vertex UVs {u0, v0, u1, v1, ...} for a flat polygon, unfolded into the tile at {@code texel} blocks per
     * atlas pixel (uniformly shrunk only if the face would not fit in one tile), at a stable pseudo-random offset.
     */
    static float[] planarUv(float[][] pts, int[] tile, int seed, float texel) {
        int n = pts.length;
        float[] o = pts[0];
        float ex = pts[1][0] - o[0], ey = pts[1][1] - o[1], ez = pts[1][2] - o[2];
        float el = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
        if (el < 1e-6f) { ex = 1; ey = 0; ez = 0; el = 1; }
        ex /= el; ey /= el; ez /= el;
        // Second in-plane axis: from the point farthest off the first edge
        float fx = 0, fy = 0, fz = 0, best = -1;
        for (int i = 2; i < n; i++) {
            float dx = pts[i][0] - o[0], dy = pts[i][1] - o[1], dz = pts[i][2] - o[2];
            float d = dx * ex + dy * ey + dz * ez;
            float px = dx - d * ex, py = dy - d * ey, pz = dz - d * ez;
            float l = px * px + py * py + pz * pz;
            if (l > best) { best = l; fx = px; fy = py; fz = pz; }
        }
        float fl = (float) Math.sqrt(Math.max(best, 0.0f));
        if (fl < 1e-6f) { fx = 0; fy = 1; fz = 0; fl = 1; }
        fx /= fl; fy /= fl; fz /= fl;

        float[] lx = new float[n], ly = new float[n];
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float dx = pts[i][0] - o[0], dy = pts[i][1] - o[1], dz = pts[i][2] - o[2];
            lx[i] = (dx * ex + dy * ey + dz * ez) / texel;
            ly[i] = (dx * fx + dy * fy + dz * fz) / texel;
            minX = Math.min(minX, lx[i]); maxX = Math.max(maxX, lx[i]);
            minY = Math.min(minY, ly[i]); maxY = Math.max(maxY, ly[i]);
        }
        float w = maxX - minX, h = maxY - minY;
        float scale = Math.min(1.0f, 15.9f / Math.max(1e-6f, Math.max(w, h)));
        float[] r = texelRect(tile, seed, w * scale, h * scale);
        float[] uv = new float[n * 2];
        for (int i = 0; i < n; i++) {
            uv[i * 2] = r[0] + (lx[i] - minX) * scale * ATLAS_PX;
            uv[i * 2 + 1] = r[1] + (ly[i] - minY) * scale * ATLAS_PX;
        }
        return uv;
    }

    /** Box with the whole tile stretched over every face (used for the tree body and bases only). */
    static void drawBox(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                        int[] tile, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + UV_PAD;
        float u1 = (tile[0] + 1) * TILE - UV_PAD;
        float v0 = tile[1] * TILE + UV_PAD;
        float v1 = (tile[1] + 1) * TILE - UV_PAD;
        boolean fb = light == FULL_BRIGHT;
        float top = 1.0f, side = fb ? 0.96f : 0.84f, side2 = fb ? 0.94f : 0.74f, bot = fb ? 0.92f : 0.58f;

        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, top, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, bot, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, side, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, side, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, side2, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, 1, 0, 0, side2, light, overlay);
    }

    /**
     * Box textured at a fixed texel density: each face samples exactly (faceSize / texel) atlas pixels of the
     * tile, like a vanilla model, so small or long decoration parts never stretch their texture.
     */
    static void drawBoxPx(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                          int[] tile, float texel, int light, int overlay, float tint) {
        drawBoxPx(ps, vc, x0, y0, z0, x1, y1, z1, tile, texel, light, light == FULL_BRIGHT, overlay, tint, 0);
    }

    /** As above, skipping the {@code hidden} faces (FACE_* bits) when they are covered by a touching box. */
    static void drawBoxPx(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                          int[] tile, float texel, int light, int overlay, float tint, int hidden) {
        drawBoxPx(ps, vc, x0, y0, z0, x1, y1, z1, tile, texel, light, light == FULL_BRIGHT, overlay, tint, hidden);
    }

    static void drawBoxPx(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                          int[] tile, float texel, int light, boolean fb, int overlay, float tint, int hidden) {
        int skip = trimHiddenFaces ? hidden : 0;
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float wx = (x1 - x0) / texel;
        float wy = (y1 - y0) / texel;
        float wz = (z1 - z0) / texel;
        int seed = Float.floatToIntBits(x0 * 7.31f + y0 * 3.17f + z0 * 5.53f) * 0x9E3779B1 + tile[0] * 31 + tile[1] * 131;
        float top = tint, side = (fb ? 0.96f : 0.84f) * tint, side2 = (fb ? 0.94f : 0.74f) * tint, bot = (fb ? 0.92f : 0.58f) * tint;

        float[] r;
        if ((skip & FACE_TOP) == 0) {
            r = texelRect(tile, seed, wx, wz);
            quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r[0], r[1], r[2], r[3], 0, 1, 0, top, light, overlay);
        }
        if ((skip & FACE_BOTTOM) == 0) {
            r = texelRect(tile, seed * 3 + 1, wx, wz);
            quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r[0], r[1], r[2], r[3], 0, -1, 0, bot, light, overlay);
        }
        r = texelRect(tile, seed * 5 + 2, wx, wy);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, r[0], r[1], r[2], r[3], 0, 0, -1, side, light, overlay);
        r = texelRect(tile, seed * 7 + 3, wx, wy);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, r[0], r[1], r[2], r[3], 0, 0, 1, side, light, overlay);
        r = texelRect(tile, seed * 11 + 4, wz, wy);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, r[0], r[1], r[2], r[3], -1, 0, 0, side2, light, overlay);
        r = texelRect(tile, seed * 13 + 5, wz, wy);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, r[0], r[1], r[2], r[3], 1, 0, 0, side2, light, overlay);
    }

    /** UV rect {u0, v0, u1, v1} of {@code du x dv} atlas pixels inside the tile, at a stable pseudo-random offset. */
    static float[] texelRect(int[] tile, int seed, float du, float dv) {
        du = Math.min(16.0f, Math.max(0.0f, du));
        dv = Math.min(16.0f, Math.max(0.0f, dv));
        int h = seed ^ (seed >>> 15);
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        float ou = (float) Math.floor(((h & 0xFFFF) / 65535.0f) * (16.0f - du));
        float ov = (float) Math.floor((((h >>> 16) & 0xFFFF) / 65535.0f) * (16.0f - dv));
        float tu = tile[0] * 16.0f;
        float tv = tile[1] * 16.0f;
        float eps = 0.01f;
        float u0 = Math.max(tu + eps, tu + ou) * ATLAS_PX;
        float v0 = Math.max(tv + eps, tv + ov) * ATLAS_PX;
        float u1 = Math.min(tu + 16.0f - eps, tu + ou + du) * ATLAS_PX;
        float v1 = Math.min(tv + 16.0f - eps, tv + ov + dv) * ATLAS_PX;
        return new float[]{u0, v0, Math.max(u0, u1), Math.max(v0, v1)};
    }

    private static void quadUv(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose, float[][] p, float[] uv,
                               float nx, float ny, float nz, float shade, int light, int overlay) {
        if (vc instanceof TreeMesh.Builder b) b.shade = shade;
        int c = Math.max(0, Math.min(255, (int) (255 * shade)));
        for (int i = 0; i < 4; i++) {
            vc.addVertex(mat, p[i][0], p[i][1], p[i][2]).setColor(c, c, c, 255).setUv(uv[i * 2], uv[i * 2 + 1])
                    .setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             float shade, int light, int overlay) {
        if (vc instanceof TreeMesh.Builder b) b.shade = shade;
        int c = Math.max(0, Math.min(255, (int) (255 * shade)));
        vc.addVertex(mat, x0, y0, z0).setColor(c, c, c, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(c, c, c, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(c, c, c, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(c, c, c, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

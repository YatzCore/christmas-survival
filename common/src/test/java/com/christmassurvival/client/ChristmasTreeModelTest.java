package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.delivery.GiftPlacement;
import com.christmassurvival.tree.OrnamentStyle;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the real {@link ChristmasTreeModel} geometry for every tree stage and checks that decorations are attached
 * to the foliage, that decoration textures are never stretched, and that gifts land outside the canopy.
 * Also writes preview renders to {@code common/build/tree-preview/} (software rasterised, daylight, no fog).
 */
class ChristmasTreeModelTest {
    private static final int PREVIEW_LIGHT = 0xF00000; // sky 15, block 0: not FULL_BRIGHT

    // ------------------------------------------------------------------------------------------------
    // Capture
    // ------------------------------------------------------------------------------------------------

    static final class Quad {
        final float[] p = new float[12];
        final float[] uv = new float[8];
        float shade = 1.0f;
        int solidRgb = -1;
    }

    static final class Capture implements VertexConsumer {
        final List<Quad> quads = new ArrayList<>();
        private Quad cur;
        private int vi;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (vi == 0) cur = new Quad();
            cur.p[vi * 3] = x;
            cur.p[vi * 3 + 1] = y;
            cur.p[vi * 3 + 2] = z;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            cur.shade = r / 255.0f;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            cur.uv[vi * 2] = u;
            cur.uv[vi * 2 + 1] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            vi++;
            if (vi == 4) {
                quads.add(cur);
                vi = 0;
            }
            return this;
        }
    }

    record Box(Matrix4f inv, float x0, float y0, float z0, float x1, float y1, float z1) {
        boolean contains(Vector3f world, float tol) {
            Vector3f l = inv.transformPosition(new Vector3f(world));
            return l.x >= x0 - tol && l.x <= x1 + tol && l.y >= y0 - tol && l.y <= y1 + tol && l.z >= z0 - tol && l.z <= z1 + tol;
        }
    }

    static final class Probe implements ChristmasTreeModel.Probe {
        final List<Box> foliage = new ArrayList<>();
        final List<String> kinds = new ArrayList<>();
        final List<Vector3f> points = new ArrayList<>();

        @Override
        public void foliageBox(Matrix4f pose, float x0, float y0, float z0, float x1, float y1, float z1) {
            foliage.add(new Box(new Matrix4f(pose).invert(), x0, y0, z0, x1, y1, z1));
        }

        final List<String> visibleKinds = new ArrayList<>();
        final List<Vector3f> visiblePoints = new ArrayList<>();

        @Override
        public void attachment(String kind, Vector3f point) {
            kinds.add(kind);
            points.add(new Vector3f(point));
        }

        @Override
        public void visible(String kind, Vector3f point) {
            visibleKinds.add(kind);
            visiblePoints.add(new Vector3f(point));
        }
    }

    static ChristmasTreeModel.State fullyDecorated(TreeStage stage, float anim) {
        return new ChristmasTreeModel.State(stage, EnumSet.allOf(TreeDecorationSlot.class), stage.getRequiredStarTier(), anim);
    }

    static Capture capture(ChristmasTreeModel.State state, Probe probe) {
        Capture cap = new Capture();
        ChristmasTreeModel.render(state, new PoseStack(), cap, PREVIEW_LIGHT, 0, probe);
        return cap;
    }

    // ------------------------------------------------------------------------------------------------
    // Geometry checks
    // ------------------------------------------------------------------------------------------------

    @Test
    void everyDecorationIsAttachedToFoliage() {
        for (TreeStage stage : TreeStage.values()) {
            Probe probe = new Probe();
            capture(fullyDecorated(stage, 0.0f), probe);
            assertFalse(probe.points.isEmpty(), stage + " has no decorations");
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < probe.points.size(); i++) {
                Vector3f p = probe.points.get(i);
                seen.add(probe.kinds.get(i));
                boolean attached = false;
                for (Box b : probe.foliage) {
                    if (b.contains(p, 0.004f)) {
                        attached = true;
                        break;
                    }
                }
                assertTrue(attached, stage + " " + probe.kinds.get(i) + " at " + p + " is not touching any bough");
            }
            assertTrue(seen.containsAll(Set.of("bauble", "bow", "light", "garland", "tinsel")), stage + " missing kinds: " + seen);
            assertTrue(seen.contains("bell") || seen.contains("icicle"), stage + " has no ornaments");
        }
    }

    @Test
    void decorationsAreNotBuriedInFoliage() {
        for (TreeStage stage : TreeStage.values()) {
            Probe probe = new Probe();
            capture(fullyDecorated(stage, 0.0f), probe);
            assertFalse(probe.visiblePoints.isEmpty());
            java.util.Map<String, int[]> stats = new java.util.TreeMap<>();
            for (int i = 0; i < probe.visiblePoints.size(); i++) {
                Vector3f p = probe.visiblePoints.get(i);
                String kind = probe.visibleKinds.get(i);
                boolean buried = false;
                for (Box b : probe.foliage) {
                    if (b.contains(p, -0.003f)) {
                        buried = true;
                        break;
                    }
                }
                int[] st = stats.computeIfAbsent(kind, k -> new int[2]);
                st[0]++;
                if (buried) st[1]++;
            }
            StringBuilder sb = new StringBuilder(stage + " buried/total:");
            stats.forEach((k, v) -> sb.append(' ').append(k).append('=').append(v[1]).append('/').append(v[0]));
            System.out.println(sb);
            // Every decoration is placed only where it is in the open
            for (var e : stats.entrySet()) {
                assertEquals(0, e.getValue()[1], stage + " buried " + e.getKey() + ": " + sb);
            }
        }
    }

    @Test
    void decorationsStayAboveGroundAndReportQuadCounts() {
        for (TreeStage stage : TreeStage.values()) {
            Capture cap = capture(fullyDecorated(stage, 0.0f), null);
            Capture bare = capture(new ChristmasTreeModel.State(stage, EnumSet.noneOf(TreeDecorationSlot.class), null, 0.0f), null);
            float minY = Float.MAX_VALUE;
            for (Quad q : cap.quads) {
                if (q.uv[1] < ChristmasTreeModel.FIRST_DECORATION_ROW / 8.0f) continue;
                for (int v = 0; v < 4; v++) minY = Math.min(minY, q.p[v * 3 + 1]);
            }
            System.out.println(stage + " quads: bare=" + bare.quads.size() + " decorated=" + cap.quads.size() + " lowest decoration y=" + minY);
            assertTrue(minY >= 0.0f, stage + " decoration goes below the ground: " + minY);
        }
    }

    @Test
    void decorationTexturesAreNeverStretched() {
        // Every swatch-mapped face (decorations and star toppers, atlas rows 4+) must map world space to texels
        // with the same scale in every direction: the affine UV map of vertices 0,1,2 has equal singular values.
        for (TreeStage stage : TreeStage.values()) {
            Capture cap = capture(fullyDecorated(stage, 0.0f), null);
            int checked = 0, starFaces = 0;
            for (Quad q : cap.quads) {
                if (q.uv[1] < ChristmasTreeModel.FIRST_DECORATION_ROW / 8.0f) continue;
                float[] sv = uvSingularValues(q);
                if (sv == null) continue;
                float uMin = Float.MAX_VALUE, uMax = -Float.MAX_VALUE, vMin = Float.MAX_VALUE, vMax = -Float.MAX_VALUE;
                for (int v = 0; v < 4; v++) {
                    uMin = Math.min(uMin, q.uv[v * 2]); uMax = Math.max(uMax, q.uv[v * 2]);
                    vMin = Math.min(vMin, q.uv[v * 2 + 1]); vMax = Math.max(vMax, q.uv[v * 2 + 1]);
                }
                if ((uMax - uMin) * 128.0f > 16.0f || (vMax - vMin) * 128.0f > 16.0f) fail(stage + " face larger than one tile");
                assertEquals((int) (uMin * 8.0f), (int) ((uMax - 1.0e-4f) * 8.0f), stage + " face crosses a tile edge");
                assertEquals((int) (vMin * 8.0f), (int) ((vMax - 1.0e-4f) * 8.0f), stage + " face crosses a tile edge");
                if ((uMax - uMin) * 128.0f < 0.5f || (vMax - vMin) * 128.0f < 0.5f) continue; // sub-texel sliver
                assertEquals(1.0f, sv[0] / sv[1], 0.03f, stage + " stretched face: " + sv[0] + " vs " + sv[1] + " texels/block");
                checked++;
                int col = (int) (q.uv[0] * 8.0f), row = (int) (q.uv[1] * 8.0f);
                if ((row == 6 && col >= 5) || (row == 7 && col >= 6)) starFaces++;
            }
            assertTrue(checked > 100, stage + " checked only " + checked + " faces");
            assertTrue(starFaces > 20, stage + " checked only " + starFaces + " star faces");
        }
    }

    /**
     * Singular values (largest first, in texels per block) of the affine map from the face plane to the atlas,
     * taken from vertices 0, 1, 2; null for a degenerate face.
     */
    private static float[] uvSingularValues(Quad q) {
        double[] e1 = new double[3], e2 = new double[3];
        for (int k = 0; k < 3; k++) {
            e1[k] = q.p[3 + k] - q.p[k];
            e2[k] = q.p[6 + k] - q.p[k];
        }
        double l1 = Math.sqrt(e1[0] * e1[0] + e1[1] * e1[1] + e1[2] * e1[2]);
        if (l1 < 1.0e-4) return null;
        double[] x = {e1[0] / l1, e1[1] / l1, e1[2] / l1};
        double d = e2[0] * x[0] + e2[1] * x[1] + e2[2] * x[2];
        double[] y = {e2[0] - d * x[0], e2[1] - d * x[1], e2[2] - d * x[2]};
        double ly = Math.sqrt(y[0] * y[0] + y[1] * y[1] + y[2] * y[2]);
        if (ly < 1.0e-4) return null;
        // Local coords: a = (l1, 0), b = (d, ly). Texel deltas: A = uv1 - uv0, B = uv2 - uv0.
        double au = (q.uv[2] - q.uv[0]) * 128.0, av = (q.uv[3] - q.uv[1]) * 128.0;
        double bu = (q.uv[4] - q.uv[0]) * 128.0, bv = (q.uv[5] - q.uv[1]) * 128.0;
        // J = [A B] * inv([[l1, d], [0, ly]])
        double j11 = au / l1, j21 = av / l1;
        double j12 = (bu - j11 * d) / ly, j22 = (bv - j21 * d) / ly;
        double t = j11 * j11 + j12 * j12 + j21 * j21 + j22 * j22;
        double det = Math.abs(j11 * j22 - j12 * j21);
        double disc = Math.sqrt(Math.max(0.0, t * t / 4.0 - det * det));
        double s0 = Math.sqrt(t / 2.0 + disc), s1 = Math.sqrt(Math.max(0.0, t / 2.0 - disc));
        if (s0 < 1.0e-3) return null;
        return new float[]{(float) s0, (float) s1};
    }

    @Test
    void giftCountIsOneOrTwoWithBows() {
        assertEquals(1, GiftPlacement.giftCount(true, false));
        assertEquals(2, GiftPlacement.giftCount(true, true));
        assertEquals(1, GiftPlacement.giftCount(false, true));
        assertEquals(1, GiftPlacement.giftCount(false, false));
    }

    @Test
    void giftsLandOutsideTheCanopy() {
        for (TreeStage stage : TreeStage.values()) {
            Capture cap = capture(fullyDecorated(stage, 0.0f), null);
            float giftTop = 10.0f / 16.0f;
            double reach = 0.0;
            for (Quad q : cap.quads) {
                for (int v = 0; v < 4; v++) {
                    float x = q.p[v * 3] - 0.5f, y = q.p[v * 3 + 1], z = q.p[v * 3 + 2] - 0.5f;
                    if (y <= giftTop + 0.02f) reach = Math.max(reach, Math.sqrt(x * x + z * z));
                }
            }
            float min = GiftPlacement.minDistance(stage);
            assertTrue(min - GiftPlacement.GIFT_HALF_DIAGONAL > reach,
                    stage + ": gifts at " + min + " would touch geometry reaching " + reach);

            List<int[]> offsets = GiftPlacement.candidateOffsets(stage);
            assertTrue(offsets.size() >= 8, stage + " too few gift spots");
            for (int[] o : offsets) {
                assertTrue(Math.sqrt(o[0] * o[0] + o[1] * o[1]) >= min);
            }
            int most = GiftPlacement.giftCount(true, true);
            List<Integer> picks = GiftPlacement.pickSpread(offsets, most, 0.3);
            assertEquals(most, picks.size());
            assertEquals(picks.size(), new HashSet<>(picks).size(), "two gifts in one column");
        }
    }

    private static float dist(float[] p, int a, int b) {
        float dx = p[a * 3] - p[b * 3], dy = p[a * 3 + 1] - p[b * 3 + 1], dz = p[a * 3 + 2] - p[b * 3 + 2];
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    // ------------------------------------------------------------------------------------------------
    // Preview renders
    // ------------------------------------------------------------------------------------------------

    static ChristmasTreeModel.State only(TreeStage stage, TreeDecorationSlot... slots) {
        EnumSet<TreeDecorationSlot> set = EnumSet.noneOf(TreeDecorationSlot.class);
        set.addAll(List.of(slots));
        return new ChristmasTreeModel.State(stage, set, null, 0.0f);
    }

    @Test
    void aSingleDecorationStillDressesTheWholeTree() {
        for (TreeStage stage : TreeStage.values()) {
            Probe baubles = new Probe();
            capture(only(stage, TreeDecorationSlot.BAUBLES), baubles);
            Probe ornaments = new Probe();
            capture(only(stage, TreeDecorationSlot.ORNAMENTS), ornaments);
            Probe both = new Probe();
            capture(only(stage, TreeDecorationSlot.BAUBLES, TreeDecorationSlot.ORNAMENTS), both);
            long b = baubles.kinds.stream().filter("bauble"::equals).count();
            long o = ornaments.kinds.stream().filter(k -> k.equals("bell") || k.equals("icicle")).count();
            long bb = both.kinds.stream().filter("bauble"::equals).count();
            long bo = both.kinds.stream().filter(k -> k.equals("bell") || k.equals("icicle")).count();
            System.out.println(stage + " baubles only=" + b + ", ornaments only=" + o + ", both=" + bb + "+" + bo);
            assertTrue(b >= 8, stage + " only " + b + " baubles");
            assertEquals(b, o, "baubles-only and ornaments-only should fill the same spots");
            assertEquals(b, bb + bo);
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Performance: baked mesh, hidden-face trims, detail levels
    // ------------------------------------------------------------------------------------------------

    /** Records every vertex attribute: x y z, r g b a, u v, overlay u v, light u v, nx ny nz. */
    static final class RawCapture implements VertexConsumer {
        final List<float[]> verts = new ArrayList<>();
        private float[] cur;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            cur = new float[16];
            verts.add(cur);
            cur[0] = x; cur[1] = y; cur[2] = z;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            cur[3] = r; cur[4] = g; cur[5] = b; cur[6] = a;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            cur[7] = u; cur[8] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            cur[9] = u; cur[10] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            cur[11] = u; cur[12] = v;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            cur[13] = x; cur[14] = y; cur[15] = z;
            return this;
        }
    }

    private static PoseStack tiltedRoot() {
        PoseStack ps = new PoseStack();
        ps.translate(3.25f, -1.5f, 7.125f);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(37.0f));
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(11.0f));
        ps.scale(1.0f, 1.0f, 1.0f);
        return ps;
    }

    @Test
    void bakedMeshMatchesDirectRendering() {
        int light = 0x00A000B0;
        int overlay = 0x000A0003;
        int animated = 0;
        for (TreeStage stage : TreeStage.values()) {
            for (int lod = ChristmasTreeModel.LOD_FULL; lod <= ChristmasTreeModel.LOD_FAR; lod++) {
                for (float anim : new float[]{0.0f, 37.3f, 1234.56f}) {
                    for (boolean star : new boolean[]{true, false}) {
                        ChristmasTreeModel.State st = new ChristmasTreeModel.State(stage, EnumSet.allOf(TreeDecorationSlot.class),
                                star ? stage.getRequiredStarTier() : null, anim);
                        RawCapture direct = new RawCapture();
                        ChristmasTreeModel.renderDirect(st, tiltedRoot(), direct, light, overlay, null, lod);
                        RawCapture baked = new RawCapture();
                        ChristmasTreeModel.renderCached(st, tiltedRoot(), baked, light, overlay, lod);
                        String where = stage + " lod " + lod + " t=" + anim + " star=" + star;
                        assertEquals(direct.verts.size(), baked.verts.size(), where + " vertex count");
                        for (int i = 0; i < direct.verts.size(); i++) {
                            float[] a = direct.verts.get(i), b = baked.verts.get(i);
                            for (int k = 0; k < 16; k++) {
                                float tol = (k <= 2 || k >= 13) ? 1.0e-4f : 0.0f;
                                if (Math.abs(a[k] - b[k]) > tol) {
                                    fail(where + " vertex " + i + " attribute " + k + ": direct " + a[k] + " vs baked " + b[k]);
                                }
                            }
                            if (a[11] == (ChristmasTreeModel.FULL_BRIGHT & 0xFFFF) && a[3] < 255) animated++;
                        }
                    }
                }
            }
        }
        assertTrue(animated > 0, "no twinkling vertex was compared");
    }

    @Test
    void bakedMeshFollowsAnimation() {
        ChristmasTreeModel.State a = fullyDecorated(TreeStage.HUGE, 0.0f);
        ChristmasTreeModel.State b = fullyDecorated(TreeStage.HUGE, 51.7f);
        RawCapture ca = new RawCapture(), cb = new RawCapture();
        ChristmasTreeModel.renderCached(a, new PoseStack(), ca, PREVIEW_LIGHT, 0, ChristmasTreeModel.LOD_FULL);
        ChristmasTreeModel.renderCached(b, new PoseStack(), cb, PREVIEW_LIGHT, 0, ChristmasTreeModel.LOD_FULL);
        int colorChanged = 0, lightChanged = 0;
        for (int i = 0; i < Math.min(ca.verts.size(), cb.verts.size()); i++) {
            if (ca.verts.get(i)[3] != cb.verts.get(i)[3]) colorChanged++;
            if (ca.verts.get(i)[11] != cb.verts.get(i)[11]) lightChanged++;
        }
        assertTrue(colorChanged > 100, "bulbs do not twinkle: " + colorChanged);
        assertTrue(lightChanged > 0, "tinsel never glints: " + lightChanged);
    }

    @Test
    void redStarAndSovietOrnamentsPassGeometryProbesAndRenderCleanly() throws Exception {
        BufferedImage atlas = loadAtlas();
        File dir = new File("build/tree-preview");
        dir.mkdirs();

        for (TreeStage stage : new TreeStage[]{TreeStage.SMALL, TreeStage.MEDIUM, TreeStage.BIG, TreeStage.HUGE}) {
            ChristmasTreeModel.State state = new ChristmasTreeModel.State(
                    stage, EnumSet.allOf(TreeDecorationSlot.class), StarTier.RED_STAR, OrnamentStyle.SOVIET, 12.0f);
            Probe probe = new Probe();
            Capture cap = capture(state, probe);
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < probe.points.size(); i++) {
                Vector3f p = probe.points.get(i);
                seen.add(probe.kinds.get(i));
                boolean attached = false;
                for (Box b : probe.foliage) {
                    if (b.contains(p, 0.004f)) {
                        attached = true;
                        break;
                    }
                }
                assertTrue(attached, stage + " soviet " + probe.kinds.get(i) + " at " + p + " not touching foliage");
            }
            if (stage == TreeStage.BIG || stage == TreeStage.HUGE) {
                for (String kind : List.of("cosmonaut", "cucumber", "clock", "sputnik", "pinecone", "corn")) {
                    assertTrue(seen.contains(kind), stage + " missing Soviet " + kind + ": " + seen);
                }
            } else {
                assertTrue(seen.stream().anyMatch(k -> List.of("cosmonaut", "cucumber", "clock", "sputnik", "pinecone", "corn").contains(k)),
                        stage + " missing Soviet ornaments: " + seen);
            }
            if (stage == TreeStage.BIG) {
                // One close-up per ornament kind, the camera placed outward from the trunk
                Set<String> shot = new HashSet<>();
                for (int i = 0; i < probe.visiblePoints.size(); i++) {
                    String kind = probe.visibleKinds.get(i);
                    if (!shot.add(kind)) continue;
                    Vector3f p = probe.visiblePoints.get(i);
                    Vector3f out = new Vector3f(p.x - 0.5f, 0.0f, p.z - 0.5f).normalize();
                    Vector3f eye = new Vector3f(p).add(out.mul(0.55f)).add(0.12f, 0.12f, 0.0f);
                    render(cap.quads, atlas, eye, p, 32.0f, new File(dir, "big_soviet_" + kind + ".png"));
                }
            }

            for (int i = 0; i < probe.visiblePoints.size(); i++) {
                Vector3f p = probe.visiblePoints.get(i);
                for (Box b : probe.foliage) {
                    assertFalse(b.contains(p, -0.003f), stage + " buried " + probe.visibleKinds.get(i));
                }
            }

            // Check baked vs direct parity for SOVIET style too
            RawCapture direct = new RawCapture();
            ChristmasTreeModel.renderDirect(state, tiltedRoot(), direct, 0x00A000B0, 0x000A0003, null, ChristmasTreeModel.LOD_FULL);
            RawCapture baked = new RawCapture();
            ChristmasTreeModel.renderCached(state, tiltedRoot(), baked, 0x00A000B0, 0x000A0003, ChristmasTreeModel.LOD_FULL);
            assertEquals(direct.verts.size(), baked.verts.size(), stage + " soviet baked vertex count mismatch");

            if (stage == TreeStage.BIG) {
                float h = stage.getHeightBlocks();
                float dist = h * 0.95f + 1.6f;
                render(cap.quads, atlas, new Vector3f(0.5f + dist * 0.62f, 1.62f, 0.5f + dist * 0.78f),
                        new Vector3f(0.5f, h * 0.5f, 0.5f), 50.0f, new File(dir, "big_yolka_soviet_red_star.png"));
            }
            if (stage == TreeStage.MEDIUM) {
                // Soviet ornaments alone, close up, and the star seen edge-on to check it reads flat
                ChristmasTreeModel.State orn = new ChristmasTreeModel.State(
                        stage, EnumSet.of(TreeDecorationSlot.ORNAMENTS), StarTier.RED_STAR, OrnamentStyle.SOVIET, 12.0f);
                float h = stage.getHeightBlocks();
                render(capture(orn, null).quads, atlas, new Vector3f(0.5f + 1.1f, h * 0.42f + 0.3f, 0.5f + 1.5f),
                        new Vector3f(0.5f, h * 0.42f, 0.5f), 40.0f, new File(dir, "medium_soviet_ornaments_close.png"));
                render(capture(orn, null).quads, atlas, new Vector3f(0.5f - 1.6f, h * 0.35f + 0.5f, 0.5f + 2.2f),
                        new Vector3f(0.5f, h * 0.35f, 0.5f), 50.0f, new File(dir, "medium_soviet_ornaments_wide.png"));
                float top = 0.0f;
                for (Quad q : cap.quads) for (int v = 0; v < 4; v++) top = Math.max(top, q.p[v * 3 + 1]);
                Vector3f target = new Vector3f(0.5f, top - 0.3f, 0.5f);
                render(cap.quads, atlas, new Vector3f(0.5f + 1.3f, target.y + 0.2f, 0.5f + 0.5f), target, 40.0f,
                        new File(dir, "medium_red_star_side.png"));
            }
        }
    }

    @Test
    void trimmedFacesWereNeverVisible() {
        BufferedImage atlas = loadAtlas();
        int worst = 0;
        for (TreeStage stage : new TreeStage[]{TreeStage.POTTED, TreeStage.MEDIUM, TreeStage.HUGE}) {
            float h = stage.getHeightBlocks();
            float reach = stage.getCanopyReach();
            Vector3f mid = new Vector3f(0.5f, h * 0.45f, 0.5f);
            Vector3f[][] views = {
                    {new Vector3f(0.5f + reach * 1.6f, h * 0.4f, 0.5f + reach * 2.2f), mid},
                    {new Vector3f(0.5f - reach * 1.3f, 0.15f, 0.5f + reach * 0.9f), new Vector3f(0.5f, h * 0.55f, 0.5f)},
                    {new Vector3f(0.5f + reach * 1.25f, h * 0.2f, 0.5f - reach * 0.4f), new Vector3f(0.5f, h * 0.35f, 0.5f)},
                    {new Vector3f(0.5f - reach * 0.8f, h * 0.9f, 0.5f - reach * 1.6f), mid},
            };
            ChristmasTreeModel.State soviet = new ChristmasTreeModel.State(stage, EnumSet.allOf(TreeDecorationSlot.class),
                    StarTier.RED_STAR, OrnamentStyle.SOVIET, 37.0f);
            for (ChristmasTreeModel.State st : List.of(fullyDecorated(stage, 37.0f), soviet))
            for (Vector3f[] v : views) {
                ChristmasTreeModel.trimHiddenFaces = false;
                List<Quad> full;
                try {
                    full = capture(st, null).quads;
                } finally {
                    ChristmasTreeModel.trimHiddenFaces = true;
                }
                List<Quad> trimmed = capture(st, null).quads;
                assertTrue(trimmed.size() < full.size(), stage + " trimmed nothing");
                BufferedImage a = rasterize(full, atlas, v[0], v[1], 50.0f, 400);
                BufferedImage b = rasterize(trimmed, atlas, v[0], v[1], 50.0f, 400);
                int diff = 0;
                for (int y = 0; y < a.getHeight(); y++) {
                    for (int x = 0; x < a.getWidth(); x++) {
                        int p = a.getRGB(x, y), q = b.getRGB(x, y);
                        int d = Math.max(Math.abs((p >> 16 & 255) - (q >> 16 & 255)),
                                Math.max(Math.abs((p >> 8 & 255) - (q >> 8 & 255)), Math.abs((p & 255) - (q & 255))));
                        if (d > 24) diff++;
                    }
                }
                worst = Math.max(worst, diff);
                assertTrue(diff <= 8, stage + " trimming changed " + diff + " pixels seen from " + v[0]);
            }
        }
        System.out.println("trim check: worst view differs in " + worst + " of 160000 pixels");
    }

    @Test
    void detailLevelsCutFacesAndReportCost() {
        for (TreeStage stage : TreeStage.values()) {
            StringBuilder line = new StringBuilder(stage + " faces (no star):");
            int prev = Integer.MAX_VALUE;
            for (int lod = ChristmasTreeModel.LOD_FULL; lod <= ChristmasTreeModel.LOD_FAR; lod++) {
                int quads = ChristmasTreeModel.bake(stage, EnumSet.allOf(TreeDecorationSlot.class), lod).quadCount();
                assertTrue(quads < prev, stage + " lod " + lod + " does not reduce faces");
                prev = quads;
                line.append(" lod").append(lod).append('=').append(quads);
            }
            line.append(" | mid from ").append(String.format("%.0f", lodStart(stage, ChristmasTreeModel.LOD_MID)))
                    .append(" blocks, far from ").append(String.format("%.0f", lodStart(stage, ChristmasTreeModel.LOD_FAR)));
            System.out.println(line);
        }
        ChristmasTreeModel.trimHiddenFaces = false;
        int untrimmed;
        try {
            untrimmed = capture(fullyDecorated(TreeStage.HUGE, 0.0f), null).quads.size();
        } finally {
            ChristmasTreeModel.trimHiddenFaces = true;
        }
        System.out.println("HUGE with star: untrimmed=" + untrimmed + " trimmed=" + capture(fullyDecorated(TreeStage.HUGE, 0.0f), null).quads.size());

        // CPU time to submit one fully decorated huge tree into a vertex sink that does nothing
        VertexConsumer sink = new VertexConsumer() {
            @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        };
        ChristmasTreeModel.State st = fullyDecorated(TreeStage.HUGE, 10.0f);
        long[] ns = new long[4];
        for (int round = 0; round < 2; round++) { // first round warms up the JIT
            int n = 200;
            long t0 = System.nanoTime();
            for (int i = 0; i < n; i++) ChristmasTreeModel.renderDirect(st, new PoseStack(), sink, PREVIEW_LIGHT, 0, null, 0);
            long t1 = System.nanoTime();
            for (int lod = 0; lod <= 2; lod++) {
                long a = System.nanoTime();
                for (int i = 0; i < n; i++) ChristmasTreeModel.renderCached(st, new PoseStack(), sink, PREVIEW_LIGHT, 0, lod);
                ns[lod + 1] = (System.nanoTime() - a) / n;
            }
            ns[0] = (t1 - t0) / n;
        }
        System.out.printf("HUGE submit time per tree: direct %.0f us, baked lod0 %.0f us, lod1 %.0f us, lod2 %.0f us%n",
                ns[0] / 1000.0, ns[1] / 1000.0, ns[2] / 1000.0, ns[3] / 1000.0);
    }

    private static double lodStart(TreeStage stage, int lod) {
        for (double d = 0; d < 400; d += 0.5) if (ChristmasTreeModel.lodFor(stage, d) >= lod) return d;
        return Double.NaN;
    }

    private static BufferedImage loadAtlas() {
        try (InputStream in = ChristmasTreeModelTest.class.getResourceAsStream("/assets/christmassurvival/textures/entity/christmas_tree_3d.png")) {
            assertNotNull(in);
            return ImageIO.read(in);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void writePreviewRenders() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Boolean.getBoolean("christmassurvival.treePreview"),
                "run with -PtreePreview=true to write preview renders");
        BufferedImage atlas;
        try (InputStream in = getClass().getResourceAsStream("/assets/christmassurvival/textures/entity/christmas_tree_3d.png")) {
            assertNotNull(in);
            atlas = ImageIO.read(in);
        }
        File dir = new File("build/tree-preview");
        dir.mkdirs();

        for (TreeStage stage : TreeStage.values()) {
            List<Quad> scene = sceneWithGifts(stage);
            float h = stage.getHeightBlocks();
            float dist = Math.max(2.2f, h * 0.95f + 1.6f);
            Vector3f target = new Vector3f(0.5f, h * 0.5f, 0.5f);
            render(scene, atlas, new Vector3f(0.5f + dist * 0.62f, 1.62f, 0.5f + dist * 0.78f), target, 50.0f,
                    new File(dir, stage.getId() + "_front.png"));
            render(scene, atlas, new Vector3f(0.5f - dist * 0.9f, h * 0.8f + 1.0f, 0.5f + dist * 0.5f), target, 50.0f,
                    new File(dir, stage.getId() + "_side.png"));
        }
        // Bare Potted Mini Fir (as players see it in-game, undecoratable!)
        List<Quad> pottedBare = new ArrayList<>(capture(new ChristmasTreeModel.State(TreeStage.POTTED, EnumSet.noneOf(TreeDecorationSlot.class), null, 0.0f), null).quads);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int c = ((x + z) & 1) == 0 ? 0x6E9A3A : 0x678F36;
                pottedBare.add(solidQuad(x, 0, z, x + 1, 0, z, x + 1, 0, z + 1, x, 0, z + 1, c, 1.0f));
            }
        }
        render(pottedBare, atlas, new Vector3f(1.55f, 1.10f, 1.85f), new Vector3f(0.5f, 0.68f, 0.5f), 42.0f, new File(dir, "potted_bare.png"));

        // Close-ups of the huge tree
        List<Quad> huge = sceneWithGifts(TreeStage.HUGE);
        render(huge, atlas, new Vector3f(3.1f, 2.6f, 2.0f), new Vector3f(0.5f, 2.2f, 0.9f), 40.0f, new File(dir, "huge_closeup.png"));
        render(huge, atlas, new Vector3f(2.6f, 1.1f, 3.2f), new Vector3f(0.6f, 1.0f, 0.9f), 45.0f, new File(dir, "huge_closeup_low.png"));
        render(huge, atlas, new Vector3f(0.5f, 9.0f, 4.0f), new Vector3f(0.5f, 0.0f, 0.5f), 55.0f, new File(dir, "huge_gifts_top.png"));
        List<Quad> medium = sceneWithGifts(TreeStage.MEDIUM);
        render(medium, atlas, new Vector3f(2.2f, 1.9f, 1.6f), new Vector3f(0.5f, 1.5f, 0.5f), 40.0f, new File(dir, "medium_closeup.png"));
        // A garland whorl (w=3) and a tinsel whorl (w=5) of the huge tree, from outside
        render(huge, atlas, new Vector3f(3.4f, 2.1f, 3.0f), new Vector3f(1.3f, 1.8f, 1.2f), 34.0f, new File(dir, "huge_garland.png"));
        render(huge, atlas, new Vector3f(-2.2f, 2.7f, 3.2f), new Vector3f(-0.1f, 2.45f, 1.3f), 34.0f, new File(dir, "huge_tinsel.png"));
        // Star toppers up close: small (potted), golden (medium), grand (huge)
        for (TreeStage stage : new TreeStage[]{TreeStage.POTTED, TreeStage.MEDIUM, TreeStage.HUGE}) {
            List<Quad> quads = capture(fullyDecorated(stage, 37.0f), null).quads;
            float top = 0.0f;
            for (Quad q : quads) for (int v = 0; v < 4; v++) top = Math.max(top, q.p[v * 3 + 1]);
            float size = stage == TreeStage.HUGE ? 1.0f : stage == TreeStage.MEDIUM ? 0.6f : 0.36f;
            Vector3f target = new Vector3f(0.5f, top - size * 0.45f, 0.5f);
            render(quads, atlas, new Vector3f(0.5f + size * 1.1f, target.y + size * 0.35f, 0.5f + size * 2.0f), target, 40.0f,
                    new File(dir, stage.getId() + "_star.png"));
            // As a player sees it: from below
            render(quads, atlas, new Vector3f(0.5f + size * 0.9f, target.y - size * 1.4f, 0.5f + size * 1.5f), target, 40.0f,
                    new File(dir, stage.getId() + "_star_below.png"));
        }
        // The three detail levels of the huge tree, seen from the same close spot (in game they only appear far away)
        for (int lod = ChristmasTreeModel.LOD_FULL; lod <= ChristmasTreeModel.LOD_FAR; lod++) {
            Capture cap = new Capture();
            ChristmasTreeModel.renderDirect(fullyDecorated(TreeStage.HUGE, 37.0f), new PoseStack(), cap, PREVIEW_LIGHT, 0, null, lod);
            render(cap.quads, atlas, new Vector3f(3.1f, 2.6f, 2.0f), new Vector3f(0.5f, 2.2f, 0.9f), 40.0f, new File(dir, "huge_lod" + lod + ".png"));
        }
        // One decoration at a time, as a player adds them
        for (TreeStage stage : new TreeStage[]{TreeStage.SMALL, TreeStage.MEDIUM}) {
            float h = stage.getHeightBlocks();
            float dist = h * 0.95f + 1.6f;
            Vector3f eye = new Vector3f(0.5f + dist * 0.62f, 1.62f, 0.5f + dist * 0.78f);
            Vector3f target = new Vector3f(0.5f, h * 0.5f, 0.5f);
            render(capture(only(stage, TreeDecorationSlot.BAUBLES), null).quads, atlas, eye, target, 50.0f, new File(dir, stage.getId() + "_baubles_only.png"));
            render(capture(only(stage, TreeDecorationSlot.ORNAMENTS), null).quads, atlas, eye, target, 50.0f, new File(dir, stage.getId() + "_ornaments_only.png"));
        }
    }

    private static List<Quad> sceneWithGifts(TreeStage stage) {
        List<Quad> scene = new ArrayList<>(capture(fullyDecorated(stage, 37.0f), null).quads);
        // Ground: block grid
        int r = 6;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                int c = ((x + z) & 1) == 0 ? 0x6E9A3A : 0x678F36;
                scene.add(solidQuad(x, 0, z, x + 1, 0, z, x + 1, 0, z + 1, x, 0, z + 1, c, 1.0f));
            }
        }
        // Gifts at the spots Santa would pick (nice player, tree with bows)
        List<int[]> offsets = GiftPlacement.candidateOffsets(stage);
        int[] colors = {0xC0242C, 0x2E8B3E, 0x2D5FC0};
        int n = 0;
        for (int idx : GiftPlacement.pickSpread(offsets, GiftPlacement.giftCount(true, true), 0.6)) {
            int[] o = offsets.get(idx);
            float x0 = o[0] + 3 / 16f, x1 = o[0] + 13 / 16f, z0 = o[1] + 3 / 16f, z1 = o[1] + 13 / 16f;
            addSolidBox(scene, x0, 0, z0, x1, 10 / 16f, z1, colors[n++ % 3]);
            addSolidBox(scene, o[0] + 7 / 16f, 0, z0 - 0.003f, o[0] + 9 / 16f, 10 / 16f + 0.003f, z1 + 0.003f, 0xF2C230);
        }
        return scene;
    }

    private static void addSolidBox(List<Quad> s, float x0, float y0, float z0, float x1, float y1, float z1, int c) {
        s.add(solidQuad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, c, 1.0f));
        s.add(solidQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, c, 0.58f));
        s.add(solidQuad(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, c, 0.84f));
        s.add(solidQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, c, 0.84f));
        s.add(solidQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, c, 0.74f));
        s.add(solidQuad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, c, 0.74f));
    }

    private static Quad solidQuad(float ax, float ay, float az, float bx, float by, float bz,
                                  float cx, float cy, float cz, float dx, float dy, float dz, int rgb, float shade) {
        Quad q = new Quad();
        float[] p = {ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz};
        System.arraycopy(p, 0, q.p, 0, 12);
        q.solidRgb = rgb;
        q.shade = shade;
        return q;
    }

    private static void render(List<Quad> quads, BufferedImage atlas, Vector3f eye, Vector3f target, float fovDeg, File out) throws Exception {
        ImageIO.write(rasterize(quads, atlas, eye, target, fovDeg, 900), "png", out);
    }

    private static BufferedImage rasterize(List<Quad> quads, BufferedImage atlas, Vector3f eye, Vector3f target, float fovDeg, int size) {
        int ss = 2;
        int W = size * ss, H = size * ss;
        float[] depth = new float[W * H];
        int[] color = new int[W * H];
        for (int y = 0; y < H; y++) {
            int sky = lerpRgb(0x8FB8FF, 0xCFE2FF, y / (float) H);
            for (int x = 0; x < W; x++) {
                depth[y * W + x] = Float.MAX_VALUE;
                color[y * W + x] = sky;
            }
        }
        Vector3f f = new Vector3f(target).sub(eye).normalize();
        Vector3f r = new Vector3f(f).cross(0, 1, 0).normalize();
        Vector3f u = new Vector3f(r).cross(f).normalize();
        float focal = (float) (W * 0.5 / Math.tan(Math.toRadians(fovDeg) * 0.5));

        float[] sx = new float[4], sy = new float[4], sz = new float[4];
        for (Quad q : quads) {
            boolean ok = true;
            for (int v = 0; v < 4; v++) {
                Vector3f d = new Vector3f(q.p[v * 3], q.p[v * 3 + 1], q.p[v * 3 + 2]).sub(eye);
                float cz = d.dot(f);
                if (cz < 0.05f) {
                    ok = false;
                    break;
                }
                sx[v] = W * 0.5f + d.dot(r) / cz * focal;
                sy[v] = H * 0.5f - d.dot(u) / cz * focal;
                sz[v] = cz;
            }
            if (!ok) continue;
            tri(q, 0, 1, 2, sx, sy, sz, W, H, depth, color, atlas);
            tri(q, 0, 2, 3, sx, sy, sz, W, H, depth, color, atlas);
        }

        BufferedImage img = new BufferedImage(W / ss, H / ss, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H / ss; y++) {
            for (int x = 0; x < W / ss; x++) {
                int rr = 0, gg = 0, bb = 0;
                for (int j = 0; j < ss; j++) {
                    for (int i = 0; i < ss; i++) {
                        int c = color[(y * ss + j) * W + x * ss + i];
                        rr += (c >> 16) & 255;
                        gg += (c >> 8) & 255;
                        bb += c & 255;
                    }
                }
                int n = ss * ss;
                img.setRGB(x, y, ((rr / n) << 16) | ((gg / n) << 8) | (bb / n));
            }
        }
        return img;
    }

    private static void tri(Quad q, int a, int b, int c, float[] sx, float[] sy, float[] sz, int W, int H,
                            float[] depth, int[] color, BufferedImage atlas) {
        float area = (sx[b] - sx[a]) * (sy[c] - sy[a]) - (sx[c] - sx[a]) * (sy[b] - sy[a]);
        if (Math.abs(area) < 1e-6f) return;
        int minX = Math.max(0, (int) Math.floor(Math.min(sx[a], Math.min(sx[b], sx[c]))));
        int maxX = Math.min(W - 1, (int) Math.ceil(Math.max(sx[a], Math.max(sx[b], sx[c]))));
        int minY = Math.max(0, (int) Math.floor(Math.min(sy[a], Math.min(sy[b], sy[c]))));
        int maxY = Math.min(H - 1, (int) Math.ceil(Math.max(sy[a], Math.max(sy[b], sy[c]))));
        float iza = 1 / sz[a], izb = 1 / sz[b], izc = 1 / sz[c];
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f, py = y + 0.5f;
                float w0 = ((sx[b] - px) * (sy[c] - py) - (sx[c] - px) * (sy[b] - py)) / area;
                float w1 = ((sx[c] - px) * (sy[a] - py) - (sx[a] - px) * (sy[c] - py)) / area;
                float w2 = 1 - w0 - w1;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;
                float iz = w0 * iza + w1 * izb + w2 * izc;
                float z = 1 / iz;
                int idx = y * W + x;
                if (z >= depth[idx]) continue;
                int rgb;
                if (q.solidRgb >= 0) {
                    rgb = q.solidRgb;
                } else {
                    float uu = (w0 * q.uv[a * 2] * iza + w1 * q.uv[b * 2] * izb + w2 * q.uv[c * 2] * izc) * z;
                    float vv = (w0 * q.uv[a * 2 + 1] * iza + w1 * q.uv[b * 2 + 1] * izb + w2 * q.uv[c * 2 + 1] * izc) * z;
                    int tx = Math.min(127, Math.max(0, (int) (uu * 128)));
                    int ty = Math.min(127, Math.max(0, (int) (vv * 128)));
                    int argb = atlas.getRGB(tx, ty);
                    if (((argb >>> 24) & 255) < 128) continue;
                    rgb = argb & 0xFFFFFF;
                }
                depth[idx] = z;
                color[idx] = scaleRgb(rgb, q.shade);
            }
        }
    }

    private static int scaleRgb(int c, float s) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * s));
        int g = Math.min(255, (int) (((c >> 8) & 255) * s));
        int b = Math.min(255, (int) ((c & 255) * s));
        return (r << 16) | (g << 8) | b;
    }

    private static int lerpRgb(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}

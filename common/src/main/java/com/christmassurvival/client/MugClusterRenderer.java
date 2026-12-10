package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.MugClusterBlock;
import com.christmassurvival.block.MugClusterBlockEntity;
import com.christmassurvival.food.MugType;
import com.christmassurvival.food.PlacedFoodRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Renders 1..4 placed ceramic mugs (including mixed warm drinks and empty mugs) from a 4x4 tile atlas.
 * Each mug has a hollow glazed ceramic body, side handle, recessed drink surface, and 3D drink garnish.
 */
public class MugClusterRenderer implements BlockEntityRenderer<MugClusterBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/block/placed_mugs.png");
    private static final float TILE = 1.0f / 4.0f;
    private static final float PAD = 0.008f;

    // 4x4 tile coordinates in placed_mugs.png
    private static final int[] T_CERAMIC_SIDE = {0, 0};
    private static final int[] T_CERAMIC_RIM  = {1, 0};
    private static final int[] T_CERAMIC_IN   = {2, 0};
    private static final int[] T_HANDLE       = {3, 0};

    private static final int[] T_HOT_COCOA    = {0, 1};
    private static final int[] T_MARSH_COCOA  = {1, 1};
    private static final int[] T_CIDER        = {2, 1};
    private static final int[] T_PEPPERMINT   = {3, 1};

    private static final int[] T_EGGNOG       = {0, 2};
    private static final int[] T_SAMOVAR_TEA  = {1, 2};
    private static final int[] T_MARSHMALLOW  = {2, 2};
    private static final int[] T_CINNAMON     = {3, 2};

    private static final int[] T_MINT_LEAF    = {0, 3};

    private static final float PX = 1.0f / 16.0f;

    public MugClusterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public void render(MugClusterBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        List<MugType> mugs = be.getMugs();
        if (mugs.isEmpty()) return;

        BlockState state = be.getBlockState();
        int facing2D = state.hasProperty(MugClusterBlock.FACING)
                ? state.getValue(MugClusterBlock.FACING).get2DDataValue()
                : 0;
        int count = mugs.size();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS));

        for (int i = 0; i < count; i++) {
            double[] off = PlacedFoodRules.mugSlotOffset(count, i, facing2D);
            float yaw = PlacedFoodRules.mugSlotYaw(i, facing2D);

            ps.pushPose();
            ps.translate(off[0], 0.0, off[1]);
            ps.mulPose(Axis.YP.rotationDegrees(yaw));
            renderMug(ps, vc, mugs.get(i), packedLight, packedOverlay);
            ps.popPose();
        }
    }

    private static void renderMug(PoseStack ps, VertexConsumer vc, MugType type, int light, int overlay) {
        // Mug dimensions: 4.5 px wide (-2.25..2.25), 5.2 px tall (0..5.2), 0.7 px wall thickness
        float r = 2.25f * PX;
        float w = 0.72f * PX;
        float h = 5.2f * PX;
        float baseH = 0.9f * PX;

        // Ceramic base
        drawBox(ps, vc, -r, 0f, -r, r, baseH, r, T_CERAMIC_IN, T_CERAMIC_SIDE, light, overlay);
        // 4 hollow rim walls
        drawBox(ps, vc, -r, baseH, -r, r, h, -r + w, T_CERAMIC_RIM, T_CERAMIC_SIDE, light, overlay);
        drawBox(ps, vc, -r, baseH, r - w, r, h, r, T_CERAMIC_RIM, T_CERAMIC_SIDE, light, overlay);
        drawBox(ps, vc, -r, baseH, -r + w, -r + w, h, r - w, T_CERAMIC_RIM, T_CERAMIC_SIDE, light, overlay);
        drawBox(ps, vc, r - w, baseH, -r + w, r, h, r - w, T_CERAMIC_RIM, T_CERAMIC_SIDE, light, overlay);

        // Ceramic handle on +X side (top arm, bottom arm, outer bar)
        float hz = 0.45f * PX;
        drawBox(ps, vc, r, 3.7f * PX, -hz, r + 1.35f * PX, 4.35f * PX, hz, T_HANDLE, T_HANDLE, light, overlay);
        drawBox(ps, vc, r, 1.15f * PX, -hz, r + 1.35f * PX, 1.80f * PX, hz, T_HANDLE, T_HANDLE, light, overlay);
        drawBox(ps, vc, r + 0.85f * PX, 1.65f * PX, -hz, r + 1.45f * PX, 3.85f * PX, hz, T_HANDLE, T_HANDLE, light, overlay);

        if (type == MugType.EMPTY) return;

        // Drink fill inside mug
        int[] liq = switch (type) {
            case HOT_COCOA -> T_HOT_COCOA;
            case MARSHMALLOW_COCOA -> T_MARSH_COCOA;
            case MULLED_CIDER -> T_CIDER;
            case PEPPERMINT_TEA -> T_PEPPERMINT;
            case EGGNOG -> T_EGGNOG;
            case SAMOVAR_TEA -> T_SAMOVAR_TEA;
            default -> T_CERAMIC_IN;
        };
        float ir = r - w + 0.05f * PX;
        float liqTop = 4.35f * PX;
        drawBox(ps, vc, -ir, baseH, -ir, ir, liqTop, ir, liq, liq, light, overlay);

        // Drink-specific 3D garnish accents
        switch (type) {
            case MARSHMALLOW_COCOA -> {
                drawBox(ps, vc, -1.0f * PX, liqTop - 0.2f * PX, -0.85f * PX,
                        -0.05f * PX, liqTop + 0.65f * PX, 0.10f * PX, T_MARSHMALLOW, T_MARSHMALLOW, light, overlay);
                drawBox(ps, vc, 0.15f * PX, liqTop - 0.2f * PX, 0.05f * PX,
                        1.05f * PX, liqTop + 0.55f * PX, 0.95f * PX, T_MARSHMALLOW, T_MARSHMALLOW, light, overlay);
            }
            case MULLED_CIDER -> {
                ps.pushPose();
                ps.translate(0.35f * PX, liqTop, -0.25f * PX);
                ps.mulPose(Axis.ZP.rotationDegrees(-22f));
                drawBox(ps, vc, -0.3f * PX, -0.4f * PX, -0.3f * PX,
                        0.3f * PX, 1.55f * PX, 0.3f * PX, T_CINNAMON, T_CINNAMON, light, overlay);
                ps.popPose();
            }
            case PEPPERMINT_TEA -> {
                ps.pushPose();
                ps.translate(-0.25f * PX, liqTop + 0.08f * PX, 0.15f * PX);
                ps.mulPose(Axis.YP.rotationDegrees(28f));
                drawBox(ps, vc, -0.65f * PX, 0f, -0.35f * PX,
                        0.65f * PX, 0.22f * PX, 0.35f * PX, T_MINT_LEAF, T_MINT_LEAF, light, overlay);
                ps.popPose();
            }
            default -> {}
        }
    }

    private static void drawBox(PoseStack ps, VertexConsumer vc,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int[] topTile, int[] sideTile, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();

        float tu0 = topTile[0] * TILE + PAD;
        float tu1 = (topTile[0] + 1) * TILE - PAD;
        float tv0 = topTile[1] * TILE + PAD;
        float tv1 = (topTile[1] + 1) * TILE - PAD;

        float su0 = sideTile[0] * TILE + PAD;
        float su1 = (sideTile[0] + 1) * TILE - PAD;
        float sv0 = sideTile[1] * TILE + PAD;
        float sv1 = (sideTile[1] + 1) * TILE - PAD;

        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, tu0, tv0, tu1, tv1, 0, 1, 0, 1.00f, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, su0, sv0, su1, sv1, 0, -1, 0, 0.60f, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, su0, sv0, su1, sv1, 0, 0, -1, 0.85f, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, su0, sv0, su1, sv1, 0, 0, 1, 0.85f, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, su0, sv0, su1, sv1, -1, 0, 0, 0.72f, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, su0, sv0, su1, sv1, 1, 0, 0, 0.72f, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             float shade, int light, int overlay) {
        int c = Math.max(0, Math.min(255, (int) (255 * shade)));
        vc.addVertex(mat, x0, y0, z0).setColor(c, c, c, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(c, c, c, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(c, c, c, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(c, c, c, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

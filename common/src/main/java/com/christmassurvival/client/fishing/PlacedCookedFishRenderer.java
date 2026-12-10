package com.christmassurvival.client.fishing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.fishing.CookedFishData;
import com.christmassurvival.fishing.FishFoodRules;
import com.christmassurvival.fishing.PlacedCookedFishBlock;
import com.christmassurvival.fishing.PlacedCookedFishBlockEntity;
import com.christmassurvival.fishing.WinterFishSpecies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * 3D BlockEntityRenderer for {@link PlacedCookedFishBlock}. Draws an oak carving board with lemon/dill garnish
 * and a species-colored, weight-scaled smoked or cured winter fish that visibly carves away slice-by-slice
 * as portions are eaten.
 */
public class PlacedCookedFishRenderer implements BlockEntityRenderer<PlacedCookedFishBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/block/placed_cooked_fish_atlas.png");
    private static final float TILE = 1.0f / 4.0f;
    private static final float PAD = 0.006f;

    // 4x4 atlas tiles in placed_cooked_fish_atlas.png
    private static final int[] T_OAK          = {0, 0};
    private static final int[] T_WALNUT       = {1, 0};
    private static final int[] T_LEMON        = {2, 0};
    private static final int[] T_DILL         = {3, 0};
    private static final int[] T_SKIN_SMOKED  = {0, 1};
    private static final int[] T_SKIN_CURED   = {1, 1};
    private static final int[] T_FLESH_SMOKED = {2, 1};
    private static final int[] T_FLESH_CURED  = {3, 1};
    private static final int[] T_HEAD         = {0, 2};
    private static final int[] T_FIN          = {1, 2};
    private static final int[] T_TROPHY       = {2, 2};

    public PlacedCookedFishRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(PlacedCookedFishBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof PlacedCookedFishBlock)) return;

        Direction facing = state.getValue(PlacedCookedFishBlock.FACING);
        float yRot = switch (facing) {
            case SOUTH -> 180f;
            case WEST -> 90f;
            case EAST -> -90f;
            default -> 0f;
        };

        CookedFishData data = be.getFishData();
        WinterFishSpecies species = data.speciesOrDefault();
        int maxPortions = Math.max(1, Math.min(6, be.getMaxPortions()));
        int remaining = Math.max(1, Math.min(maxPortions, be.getRemainingPortions()));
        boolean cured = data.cured();

        ps.pushPose();
        ps.translate(0.5f, 0.0f, 0.5f);
        ps.mulPose(Axis.YP.rotationDegrees(yRot));

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutout(ATLAS));

        // 1. Oiled oak carving board & walnut handles
        drawSolidBox(ps, vc, -0.41f, 0.0f, -0.28f, 0.41f, 0.052f, 0.28f,
                T_OAK, T_OAK, 1f, 1f, 1f, packedLight, packedOverlay);
        drawSolidBox(ps, vc, -0.46f, 0.012f, -0.11f, -0.412f, 0.048f, 0.11f,
                T_WALNUT, T_WALNUT, 1f, 1f, 1f, packedLight, packedOverlay);
        drawSolidBox(ps, vc, 0.412f, 0.012f, -0.11f, 0.46f, 0.048f, 0.11f,
                T_WALNUT, T_WALNUT, 1f, 1f, 1f, packedLight, packedOverlay);

        // 2. Lemon wedges, fresh dill garnish, and optional trophy crest
        drawSolidBox(ps, vc, -0.36f, 0.054f, 0.15f, -0.26f, 0.078f, 0.24f,
                T_LEMON, T_LEMON, 1f, 1f, 1f, packedLight, packedOverlay);
        drawSolidBox(ps, vc, 0.25f, 0.054f, -0.24f, 0.35f, 0.078f, -0.15f,
                T_LEMON, T_LEMON, 1f, 1f, 1f, packedLight, packedOverlay);
        drawSolidBox(ps, vc, -0.35f, 0.054f, -0.23f, -0.21f, 0.070f, -0.15f,
                T_DILL, T_DILL, 1f, 1f, 1f, packedLight, packedOverlay);
        if (data.trophy()) {
            drawSolidBox(ps, vc, 0.26f, 0.054f, 0.16f, 0.36f, 0.084f, 0.24f,
                    T_TROPHY, T_TROPHY, 1f, 1f, 1f, packedLight, packedOverlay);
        }

        // 3. Weight-scaled, species-colored 3D fish carved into N slices
        float sizeScale = Math.min(1.06f, Math.max(0.56f, FishFoodRules.visualScale(data.weightKg()) * 0.85f));
        float lenMult = switch (species) {
            case FROST_SMELT -> 0.72f;
            case PERCH -> 0.84f;
            case BURBOT -> 0.96f;
            case PIKE -> 1.04f;
            case STURGEON -> 1.08f;
        };
        float girthMult = switch (species) {
            case FROST_SMELT -> 0.62f;
            case PERCH -> 1.05f;
            case BURBOT -> 1.08f;
            case PIKE -> 0.88f;
            case STURGEON -> 1.18f;
        };

        float[] tint = speciesTint(species, cured);
        float cr = tint[0], cg = tint[1], cb = tint[2];

        float totalLength = Math.min(0.74f, 0.64f * sizeScale * lenMult);
        float xStart = -totalLength * 0.5f;
        float sliceStep = totalLength / maxPortions;
        float gap = maxPortions > 1 ? 0.0025f : 0.0f;

        int[] skinTile = cured ? T_SKIN_CURED : T_SKIN_SMOKED;
        int[] fleshTile = cured ? T_FLESH_CURED : T_FLESH_SMOKED;
        float baseHeight = (cured ? 0.090f : 0.115f) * (0.72f + 0.35f * sizeScale) * girthMult;
        float baseHalfZ = (cured ? 0.088f : 0.098f) * (0.72f + 0.35f * sizeScale) * girthMult;
        float yBase = 0.054f;

        for (int i = 0; i < remaining; i++) {
            float sx0 = xStart + i * sliceStep;
            float sx1 = xStart + (i + 1) * sliceStep - (i < remaining - 1 ? gap : 0f);
            float tMid = (i + 0.5f) / maxPortions;

            // Fusiform taper: broad shoulders, tapering gently toward tail
            float profile = tMid < 0.25f
                    ? 0.78f + (tMid / 0.25f) * 0.22f
                    : Math.max(0.42f, 1.0f - (tMid - 0.25f) * 0.68f);
            float hz = Math.max(0.036f, baseHalfZ * profile);
            float hy = Math.max(0.044f, baseHeight * profile);

            boolean isHead = (i == 0);
            boolean isExposedCut = (i == remaining - 1 && remaining < maxPortions);
            int[] sliceTile = isHead ? T_HEAD : skinTile;
            int[] eastCutTile = isExposedCut ? fleshTile : sliceTile;

            drawSolidBox(ps, vc, sx0, yBase, -hz, sx1, yBase + hy, hz,
                    sliceTile, eastCutTile, cr, cg, cb, packedLight, packedOverlay);

            // Dorsal ridge / sturgeon scutes on central body slices
            if (i > 0 && (i < maxPortions - 1 || maxPortions == 2)) {
                float finH = species == WinterFishSpecies.STURGEON ? 0.030f : 0.022f;
                drawSolidBox(ps, vc, sx0 + 0.004f, yBase + hy + 0.002f, -0.012f,
                        sx1 - 0.004f, yBase + hy + finH, 0.012f,
                        T_FIN, T_FIN, cr, cg, cb, packedLight, packedOverlay);
            }
        }

        // Tail fin renders while the final slice is still present on the platter
        if (remaining == maxPortions) {
            float tailX0 = xStart + totalLength + 0.002f;
            float tailX1 = tailX0 + Math.min(0.085f, 0.055f + 0.03f * sizeScale);
            float tailZ = Math.max(0.055f, baseHalfZ * 0.76f);
            float tailY0 = yBase + baseHeight * 0.10f;
            float tailY1 = yBase + baseHeight * 0.62f;
            drawSolidBox(ps, vc, tailX0, tailY0, -tailZ, tailX1, tailY1, tailZ,
                    T_FIN, T_FIN, cr, cg, cb, packedLight, packedOverlay);
        }

        ps.popPose();
    }

    private static float[] speciesTint(WinterFishSpecies species, boolean cured) {
        if (cured) {
            return switch (species) {
                case FROST_SMELT -> new float[]{0.88f, 0.90f, 0.94f};
                case PERCH -> new float[]{0.92f, 0.85f, 0.68f};
                case PIKE -> new float[]{0.84f, 0.88f, 0.74f};
                case BURBOT -> new float[]{0.88f, 0.76f, 0.58f};
                case STURGEON -> new float[]{0.92f, 0.80f, 0.62f};
            };
        }
        return switch (species) {
            case FROST_SMELT -> new float[]{0.96f, 0.94f, 0.90f};
            case PERCH -> new float[]{0.96f, 0.88f, 0.68f};
            case PIKE -> new float[]{0.88f, 0.92f, 0.72f};
            case BURBOT -> new float[]{0.92f, 0.80f, 0.62f};
            case STURGEON -> new float[]{0.95f, 0.84f, 0.66f};
        };
    }

    private static void drawSolidBox(PoseStack ps, VertexConsumer vc,
                                     float x0, float y0, float z0, float x1, float y1, float z1,
                                     int[] tile, int[] eastTile,
                                     float cr, float cg, float cb, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f mat = pose.pose();
        float u0 = tile[0] * TILE + PAD;
        float u1 = (tile[0] + 1) * TILE - PAD;
        float v0 = tile[1] * TILE + PAD;
        float v1 = (tile[1] + 1) * TILE - PAD;

        float eu0 = eastTile[0] * TILE + PAD;
        float eu1 = (eastTile[0] + 1) * TILE - PAD;
        float ev0 = eastTile[1] * TILE + PAD;
        float ev1 = (eastTile[1] + 1) * TILE - PAD;

        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, 0, 1, 0, cr, cg, cb, 1.00f, light, overlay);
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, 0, -1, 0, cr, cg, cb, 0.68f, light, overlay);
        quad(vc, mat, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, cr, cg, cb, 0.88f, light, overlay);
        quad(vc, mat, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, cr, cg, cb, 0.92f, light, overlay);
        quad(vc, mat, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, cr, cg, cb, 0.80f, light, overlay);
        quad(vc, mat, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, eu0, ev0, eu1, ev1, 1, 0, 0, cr, cg, cb, 0.84f, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             float cr, float cg, float cb, float shade, int light, int overlay) {
        int r = Math.max(0, Math.min(255, Math.round(cr * shade * 255f)));
        int g = Math.max(0, Math.min(255, Math.round(cg * shade * 255f)));
        int b = Math.max(0, Math.min(255, Math.round(cb * shade * 255f)));
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

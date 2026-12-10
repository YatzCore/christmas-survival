package com.christmassurvival.client.garland;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.ChristmasStockingBlock;
import com.christmassurvival.block.HangingDecorBlockEntity;
import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.garland.DecorKind;
import com.christmassurvival.garland.HangingPendulum;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Renders ceiling/overhang/branch-hung ornaments (Baubles, Ornaments, Bows, Wreaths, Stockings)
 * swaying gently in the wind and swinging when entities brush past them.
 */
public class HangingDecorRenderer implements BlockEntityRenderer<HangingDecorBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/entity/christmas_tree_3d.png");
    private static final float TILE = 1.0f / 8.0f;
    private static final float PAD = 0.015f;
    private static final int[] T_CORD = {6, 4};

    public HangingDecorRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(HangingDecorBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(WallDecorBlock.HANGING) || !state.getValue(WallDecorBlock.HANGING)) {
            return;
        }
        Level level = be.getLevel();
        long gameTime = level != null ? level.getGameTime() : 0L;
        HangingPendulum pendulum = ClientGarlandState.registerBlockDecor(be.getBlockPos(), gameTime);

        float ax = pendulum.angleX(partialTick);
        float az = pendulum.angleZ(partialTick);
        Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
        float yRot = switch (facing) {
            case EAST -> -90f;
            case SOUTH -> 180f;
            case WEST -> 90f;
            default -> 0f;
        };

        ps.pushPose();
        ps.translate(0.5f, 1.0f, 0.5f);
        ps.mulPose(Axis.XP.rotation(ax));
        ps.mulPose(Axis.ZP.rotation(az));

        // Slender brass/gold hanging cord from the ceiling down to the ornament's top hook
        VertexConsumer cordVc = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        drawCord(ps, cordVc, -0.02f, -0.22f, -0.02f, 0.02f, 0.0f, 0.02f, packedLight);

        ps.mulPose(Axis.YP.rotationDegrees(yRot));
        // Recenter the wall-backed block model so its ornaments hang directly beneath the cord
        boolean isStocking = state.is(ModBlocks.CHRISTMAS_STOCKING.get());
        DecorKind kind = DecorKind.fromBlockState(state);
        float topHookY = kind != null ? kind.topHookY() : 13.5f / 16f;
        float zCenter = kind != null ? kind.zCenter() : (isStocking ? 15.4f / 16f : 13.6f / 16f);
        ps.translate(-0.5f, -0.20f - topHookY, -zCenter);

        BlockState modelState = state.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        if (modelState.hasProperty(WallDecorBlock.HANGING)) {
            modelState = modelState.setValue(WallDecorBlock.HANGING, false);
        }
        if (isStocking && state.hasProperty(ChristmasStockingBlock.FILLED)) {
            modelState = modelState.setValue(ChristmasStockingBlock.FILLED, state.getValue(ChristmasStockingBlock.FILLED))
                    .setValue(ChristmasStockingBlock.NAUGHTY, state.getValue(ChristmasStockingBlock.NAUGHTY));
        }

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModel(modelState);
        VertexConsumer modelVc = buffers.getBuffer(RenderType.cutout());
        dispatcher.getModelRenderer().renderModel(ps.last(), modelVc, modelState, model, 1f, 1f, 1f,
                packedLight, OverlayTexture.NO_OVERLAY);

        ps.popPose();
    }

    private static void drawCord(PoseStack ps, VertexConsumer vc, float x0, float y0, float z0,
                                 float x1, float y1, float z1, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        float u0 = T_CORD[0] * TILE + PAD, u1 = (T_CORD[0] + 1) * TILE - PAD;
        float v0 = T_CORD[1] * TILE + PAD, v1 = (T_CORD[1] + 1) * TILE - PAD;
        int overlay = OverlayTexture.NO_OVERLAY;
        quad(vc, m, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, 0, 0, -1, light, overlay);
        quad(vc, m, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, 0, 0, 1, light, overlay);
        quad(vc, m, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, -1, 0, 0, light, overlay);
        quad(vc, m, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, 1, 0, 0, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz, int light, int overlay) {
        vc.addVertex(m, x0, y0, z0).setColor(235, 235, 235, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(235, 235, 235, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(235, 235, 235, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(235, 235, 235, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}

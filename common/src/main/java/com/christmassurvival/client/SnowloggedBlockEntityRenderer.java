package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.SnowloggedBlockEntity;
import com.christmassurvival.season.WorldSnowEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lightweight renderer drawing the preserved biome-tinted grass, flower, fern, sapling,
 * or fence inside a {@link SnowloggedBlock} using vanilla's ModelBlockRenderer.tesselateBlock
 * (100% compatible with Fabric + Sodium and NeoForge).
 */
public class SnowloggedBlockEntityRenderer implements BlockEntityRenderer<SnowloggedBlockEntity> {
    private static final double SHORT_FLORA_MAX_DIST_SQ = 40.0 * 40.0;
    private final RandomSource renderRand = RandomSource.create();

    public enum PlantKind {
        FENCE,
        TALL_PLANT,
        WOODY,
        SHORT_GRASS,
        SHORT_FLOWER
    }

    public SnowloggedBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** Classifies the preserved block inside a snowlogged block into its burial height category. */
    public static PlantKind classifyContained(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof FenceBlock || state.is(BlockTags.FENCES)) {
            return PlantKind.FENCE;
        }
        if (block instanceof DoublePlantBlock) {
            return PlantKind.TALL_PLANT;
        }
        if (block instanceof SaplingBlock || state.is(BlockTags.SAPLINGS) || state.is(Blocks.SWEET_BERRY_BUSH)) {
            return PlantKind.WOODY;
        }
        if (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.DEAD_BUSH)) {
            return PlantKind.SHORT_GRASS;
        }
        if (block instanceof FlowerBlock || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(Blocks.PINK_PETALS) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM)) {
            return PlantKind.SHORT_FLOWER;
        }
        return PlantKind.SHORT_FLOWER;
    }

    /**
     * Pure visibility rule by plant height category and snow layer count:
     * short flowers bury cleanly as soon as snow covers them; short grass/ferns poke out only
     * through a 1-layer dusting; woody saplings/bushes bury at 6+; double plants connect below 8.
     */
    public static boolean shouldRenderContained(PlantKind kind, int layers) {
        return switch (kind) {
            case FENCE -> true;
            case TALL_PLANT -> layers <= 7;
            case WOODY -> layers <= 5;
            case SHORT_GRASS -> layers == 1;
            case SHORT_FLOWER -> false;
        };
    }

    /**
     * Spatial visibility rule at {@code (worldX, worldZ)}: at 1 snow layer, short grass/ferns only
     * survive in rare, small natural clumps (~6-10% of terrain) so snowy fields look clean and wintry
     * rather than covered in grass everywhere.
     */
    public static boolean shouldRenderContained(PlantKind kind, int layers, int worldX, int worldZ) {
        if (!shouldRenderContained(kind, layers)) {
            return false;
        }
        if (kind == PlantKind.SHORT_GRASS) {
            float patch = WorldSnowEngine.valueNoise2D(worldX * 0.16f + 41.3f, worldZ * 0.16f - 17.9f);
            if (patch <= 0.73f) {
                return false;
            }
            return WorldSnowEngine.hash2D(worldX ^ 0x517cc1b7, worldZ * 31) > 0.25f;
        }
        return true;
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public void render(SnowloggedBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null) return;

        BlockState snowState = be.getBlockState();
        BlockState contained = be.getContainedState();
        if (contained.isAir()) return;

        int layers = snowState.hasProperty(SnowloggedBlock.LAYERS) ? snowState.getValue(SnowloggedBlock.LAYERS) : 1;
        PlantKind kind = classifyContained(contained);
        BlockPos pos = be.getBlockPos();
        if (!shouldRenderContained(kind, layers, pos.getX(), pos.getZ())) {
            return;
        }

        // Keep distant short grass/saplings zero-cost beyond 40 blocks (chunk-baked snow handles distant terrain)
        if (kind != PlantKind.FENCE && kind != PlantKind.TALL_PLANT) {
            var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double dx = (pos.getX() + 0.5) - cam.x;
            double dz = (pos.getZ() + 0.5) - cam.z;
            if (dx * dx + dz * dz > SHORT_FLORA_MAX_DIST_SQ) {
                return;
            }
        }
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModel(contained);
        RenderType rt = ItemBlockRenderTypes.getChunkRenderType(contained);
        VertexConsumer vc = bufferSource.getBuffer(rt);

        ps.pushPose();
        dispatcher.getModelRenderer().tesselateBlock(
                level, model, contained, pos, ps, vc,
                false, renderRand, contained.getSeed(pos), OverlayTexture.NO_OVERLAY
        );
        ps.popPose();
    }
}

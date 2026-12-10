package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.SnowloggedBlockEntity;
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
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lightweight renderer drawing the preserved biome-tinted grass, flower, fern, sapling,
 * or fence inside a {@link SnowloggedBlock} using vanilla's ModelBlockRenderer.tesselateBlock
 * (100% compatible with Fabric + Sodium and NeoForge).
 */
public class SnowloggedBlockEntityRenderer implements BlockEntityRenderer<SnowloggedBlockEntity> {
    private static final RandomSource RENDER_RAND = RandomSource.create();

    public SnowloggedBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    @Override
    public void render(SnowloggedBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null) return;

        BlockState snowState = be.getBlockState();
        BlockState contained = be.getContainedState();
        if (contained.isAir()) return;

        // Short grass/flowers completely buried under 6+ snow layers don't need rendering!
        int layers = snowState.hasProperty(SnowloggedBlock.LAYERS) ? snowState.getValue(SnowloggedBlock.LAYERS) : 1;
        boolean tallOrFence = contained.is(BlockTags.FENCES) || contained.getBlock() instanceof DoublePlantBlock;
        if (layers >= 6 && !tallOrFence) {
            return;
        }

        BlockPos pos = be.getBlockPos();
        // Keep distant short grass/ferns zero-cost (chunk-baked snow handles distant visuals at full FPS)
        if (!tallOrFence) {
            var cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double dx = (pos.getX() + 0.5) - cam.x;
            double dz = (pos.getZ() + 0.5) - cam.z;
            if (dx * dx + dz * dz > 24.0 * 24.0) {
                return;
            }
        }
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModel(contained);
        RenderType rt = ItemBlockRenderTypes.getChunkRenderType(contained);
        VertexConsumer vc = bufferSource.getBuffer(rt);

        ps.pushPose();
        // Lift short flora by ~0.5px only when 1-2 layers so flower tops peek cheerfully above snow
        if (!tallOrFence && layers <= 2) {
            ps.translate(0.0f, 0.03f, 0.0f);
        }
        dispatcher.getModelRenderer().tesselateBlock(
                level, model, contained, pos, ps, vc,
                false, RENDER_RAND, contained.getSeed(pos), OverlayTexture.NO_OVERLAY
        );
        ps.popPose();
    }
}

package com.christmassurvival.client.sculpt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.block.ChoppingBlock;
import com.christmassurvival.block.ChoppingBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders the upright log resting flush on a Chopping Block stump, visibly splitting into two
 * tilted wedged halves with an impact shudder as the player chops through it.
 */
public class ChoppingBlockRenderer implements BlockEntityRenderer<ChoppingBlockEntity> {
    public ChoppingBlockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ChoppingBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(ChoppingBlock.HAS_LOG) || !state.getValue(ChoppingBlock.HAS_LOG)) return;
        ItemStack log = be.logStack();
        if (log.isEmpty()) return;

        int chops = Math.max(be.chops(), state.getValue(ChoppingBlock.CHOPS));
        long dtMs = Math.max(0L, System.currentTimeMillis() - be.lastChopClientMs());
        float wobble = dtMs < 260L ? (float) Math.sin(dtMs * 0.045) * (1f - dtMs / 260f) * 5.0f : 0f;

        if (!(log.getItem() instanceof BlockItem bi)) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.85, 0.5);
            poseStack.mulPose(Axis.ZP.rotationDegrees(wobble));
            poseStack.scale(0.65f, 0.65f, 0.65f);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    log, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffers, be.getLevel(), 0);
            poseStack.popPose();
            return;
        }

        BlockState logState = bi.getBlock().defaultBlockState();
        var blockRenderer = Minecraft.getInstance().getBlockRenderer();

        if (chops <= 0) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.625, 0.5);
            poseStack.scale(0.56f, 0.68f, 0.56f);
            poseStack.translate(-0.5, 0.0, -0.5);
            blockRenderer.renderSingleBlock(logState, poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            return;
        }

        // Progressive split: two wedged log halves leaning slightly apart around their stump base!
        float wedgeAngle = Math.min(14f, chops * 7.5f) + wobble;
        float spread = Math.min(0.08f, chops * 0.04f);

        renderHalf(poseStack, blockRenderer, logState, buffers, packedLight, -1, wedgeAngle, spread);
        renderHalf(poseStack, blockRenderer, logState, buffers, packedLight, +1, wedgeAngle, spread);
    }

    private static void renderHalf(PoseStack poseStack,
                                   net.minecraft.client.renderer.block.BlockRenderDispatcher blockRenderer,
                                   BlockState logState, MultiBufferSource buffers, int light,
                                   int side, float angleDeg, float spread) {
        poseStack.pushPose();
        poseStack.translate(0.5 + side * (0.14 + spread), 0.625, 0.5);
        poseStack.mulPose(Axis.ZP.rotationDegrees(-side * Mth.clamp(angleDeg, 0f, 18f)));
        poseStack.scale(0.28f, 0.68f, 0.56f);
        poseStack.translate(-0.5, 0.0, -0.5);
        blockRenderer.renderSingleBlock(logState, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}

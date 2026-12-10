package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.block.PechPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The dishes standing on the hearth inside the stove's mouth, two rows of two, lit by the fire. */
public class PechRenderer implements BlockEntityRenderer<PechBlockEntity> {
    /** Slot spots in stove pixels (x across, z back from the front face); the hearth is 5 px up. */
    private static final float[][] SLOT = {{19.5f, 4.5f}, {12.5f, 4.5f}, {19f, 9.5f}, {13f, 9.5f}};
    private static final float HEARTH = 5f;

    private final ItemRenderer items;

    public PechRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(PechBlockEntity be, float partialTick, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof PechBlock)) return;
        Direction f = st.getValue(PechBlock.FACING);
        Level level = be.getLevel();
        int l = level != null ? LevelRenderer.getLightColor(level, be.getBlockPos().relative(f)) : light;
        if (st.getValue(PechBlock.LIT)) l = LightTexture.pack(Math.max(LightTexture.block(l), 13), LightTexture.sky(l));
        int[] s = PechPart.sideStep(f.getStepX(), f.getStepZ());
        for (int i = 0; i < PechBlockEntity.OVEN; i++) {
            ItemStack stack = be.items().get(i);
            if (stack.isEmpty()) continue;
            double u = (24 - SLOT[i][0]) / 16.0, v = (SLOT[i][1] - 8) / 16.0;
            ps.pushPose();
            ps.translate(0.5 + s[0] * u - f.getStepX() * v, (HEARTH + 3f) / 16f, 0.5 + s[1] * u - f.getStepZ() * v);
            ps.mulPose(Axis.YP.rotationDegrees(180f - f.toYRot() + (i % 2 == 0 ? -8f : 8f)));
            ps.scale(0.375f, 0.375f, 0.375f);
            items.renderStatic(stack, ItemDisplayContext.FIXED, l, OverlayTexture.NO_OVERLAY, ps, buffers, level,
                    (int) be.getBlockPos().asLong() + i);
            ps.popPose();
        }
    }
}

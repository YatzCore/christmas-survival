package com.christmassurvival.neoforge;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.client.ChristmasTreeRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * NeoForge subclass overriding IBlockEntityRendererExtension.getRenderBoundingBox so
 * Big & Huge trees are NEVER frustum-culled when looking high up at their canopy or Star!
 */
public class NeoForgeChristmasTreeRenderer extends ChristmasTreeRenderer {
    public NeoForgeChristmasTreeRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public AABB getRenderBoundingBox(ChristmasTreeBlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        return new AABB(
                pos.getX() - 3.5, pos.getY() - 1.0, pos.getZ() - 3.5,
                pos.getX() + 4.5, pos.getY() + 9.0, pos.getZ() + 4.5
        );
    }
}

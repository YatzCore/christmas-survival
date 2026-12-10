package com.christmassurvival.neoforge;

import com.christmassurvival.client.fishing.IceTentRenderer;
import com.christmassurvival.fishing.IceTentBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * NeoForge subclass overriding IBlockEntityRendererExtension.getRenderBoundingBox so the
 * 3x3x3 Pop-Up Ice Tent is never frustum-culled while standing inside or beside it.
 */
public class NeoForgeIceTentRenderer extends IceTentRenderer {
    public NeoForgeIceTentRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public AABB getRenderBoundingBox(IceTentBlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        return new AABB(
                pos.getX() - 2.0, pos.getY() - 2.5, pos.getZ() - 2.0,
                pos.getX() + 3.0, pos.getY() + 1.5, pos.getZ() + 3.0
        );
    }
}

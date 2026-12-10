package com.christmassurvival.client.fishing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.christmassurvival.fishing.FishCatchData;
import com.christmassurvival.fishing.FishTrophyPlaqueBlock;
import com.christmassurvival.fishing.FishTrophyPlaqueBlockEntity;
import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders the mounted catch flush against a wall-mounted {@link FishTrophyPlaqueBlock}.
 * Trophy catches render slightly larger for extra cabin-wall bragging rights.
 */
public class FishTrophyPlaqueRenderer implements BlockEntityRenderer<FishTrophyPlaqueBlockEntity> {
    private final ItemRenderer itemRenderer;

    public FishTrophyPlaqueRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(FishTrophyPlaqueBlockEntity be, float partialTick, PoseStack ps,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        ItemStack fish = be.getMountedFish();
        if (fish.isEmpty()) return;

        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof FishTrophyPlaqueBlock)) return;
        Direction facing = state.getValue(FishTrophyPlaqueBlock.FACING);

        FishCatchData data = ModDataComponents.FISH_CATCH != null ? fish.get(ModDataComponents.FISH_CATCH.get()) : null;
        float scale = (data != null && data.trophy()) ? 0.68f : 0.56f;

        ps.pushPose();
        ps.translate(0.5, 0.53, 0.5);
        // Move forward off the back wall onto the plaque face (plaque is 2px thick against the wall)
        ps.translate(-facing.getStepX() * 0.355, 0.0, -facing.getStepZ() * 0.355);
        float yRot = switch (facing) {
            case SOUTH -> 0f;
            case WEST -> -90f;
            case NORTH -> 180f;
            case EAST -> 90f;
            default -> 0f;
        };
        ps.mulPose(Axis.YP.rotationDegrees(yRot));
        ps.scale(scale, scale, scale);
        itemRenderer.renderStatic(fish, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY,
                ps, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        ps.popPose();
    }
}

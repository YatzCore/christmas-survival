package com.christmassurvival.client.sculpt;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.CarvedVoxelBlock;
import com.christmassurvival.block.CarvedVoxelBlockEntity;
import com.christmassurvival.sculpt.VoxelGrid;
import com.christmassurvival.sculpt.SculpturePaint;
import net.minecraft.client.renderer.LightTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.LinkedHashMap;
import java.util.List;

/** One surface renderer for the placed carving, inventory, held item and dropped item. */
public final class CarvedVoxelRenderer implements BlockEntityRenderer<CarvedVoxelBlockEntity> {
    private static final RenderType SNOW = RenderType.entitySolid(ChristmasSurvival.id("textures/block/sculpture_snow.png"));
    private static final RenderType ICE = RenderType.entityTranslucentCull(ChristmasSurvival.id("textures/block/sculpture_ice.png"));
    private static final LinkedHashMap<CustomData, List<VoxelGrid.FaceQuad>> ITEMS = new LinkedHashMap<>(32, 0.75f, true);

    public CarvedVoxelRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CarvedVoxelBlockEntity be, float partialTick, PoseStack poses, MultiBufferSource buffers,
                       int light, int overlay) {
        if (be.getBlockState().getBlock() instanceof CarvedVoxelBlock block) {
            draw(PaintPreview.mesh(be), block.isSnow(), poses.last(), buffers, light, overlay);
        }
    }

    public static boolean renderItem(ItemStack stack, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof CarvedVoxelBlock block)) return false;
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        var mesh = ITEMS.computeIfAbsent(data, key -> {
            var tag = key.copyTag();
            var grid = CarvedVoxelBlockEntity.readGrid(tag);
            return grid.buildGreedyQuads(null, SculpturePaint.read(tag, grid));
        });
        if (ITEMS.size() > 32) ITEMS.pollFirstEntry();
        draw(mesh, block.isSnow(), poses.last(), buffers, light, overlay);
        return true;
    }

    private static void draw(List<VoxelGrid.FaceQuad> mesh, boolean snow, PoseStack.Pose pose,
                             MultiBufferSource buffers, int light, int overlay) {
        draw(mesh, snow, pose, buffers, light, overlay, snow ? SNOW : ICE, 1);
    }

    static void draw(List<VoxelGrid.FaceQuad> mesh, boolean snow, PoseStack.Pose pose, MultiBufferSource buffers,
                     int light, int overlay, RenderType type, float uvScale) {
        var vertices = buffers.getBuffer(type);
        for (var quad : mesh) {
            Direction face = quad.face();
            int shade = switch (face) {
                case UP -> 255;
                case DOWN -> 174;
                case NORTH, SOUTH -> 232;
                case WEST, EAST -> 211;
            };
            int color = quad.surface();
            int red = (color >> 16 & 255) * shade / 255;
            int green = (color >> 8 & 255) * shade / 255;
            int blue = (color & 255) * (255 - (255 - shade) * 3 / 4) / 255;
            float s = quad.slice() / 16f;
            for (int i = 0; i < 4; i++) {
                float u = quad.u(i) / 16f, v = quad.v(i) / 16f;
                float x = face.getAxis() == Direction.Axis.X ? s : u;
                float y = face.getAxis() == Direction.Axis.Y ? s : v;
                float z = face.getAxis() == Direction.Axis.Z ? s : face.getAxis() == Direction.Axis.X ? u : v;
                float texU = face == Direction.NORTH || face == Direction.EAST ? 1 - u * uvScale : u * uvScale;
                float texV = face == Direction.UP ? v * uvScale : 1 - v * uvScale;
                vertices.addVertex(pose, x, y, z).setColor(red, green, blue, snow ? 255 : 212)
                        .setUv(texU, texV).setOverlay(overlay).setLight(quad.glowing() ? LightTexture.FULL_BRIGHT : light)
                        .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
            }
        }
    }
}

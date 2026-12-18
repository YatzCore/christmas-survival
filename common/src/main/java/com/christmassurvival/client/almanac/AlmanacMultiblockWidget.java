package com.christmassurvival.client.almanac;

import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechPart;
import com.christmassurvival.registry.ModBlocks;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Interactive isometric 3D multiblock blueprint renderer for the Winter Almanac.
 * Renders real Minecraft block states in a warm parchment blueprint frame with
 * gentle rotation and interactive layer slicing (All | 1 | 2 | 3).
 */
public final class AlmanacMultiblockWidget {

    public record BlockEntry(int x, int y, int z, BlockState state) {}

    public record Blueprint(String id, int maxY, float scale, List<BlockEntry> blocks) {}

    public interface PillRegistrar {
        void addPill(int x, int y, int w, int h, Runnable onClick);
    }

    private AlmanacMultiblockWidget() {}

    public static Blueprint build(String id) {
        List<BlockEntry> list = new ArrayList<>();
        switch (id) {
            case "pech_chimney" -> {
                BlockState bricks = Blocks.BRICKS.defaultBlockState();
                BlockState spruce = Blocks.SPRUCE_PLANKS.defaultBlockState();
                BlockState chimney = ModBlocks.CHIMNEY != null ? ModBlocks.CHIMNEY.get().defaultBlockState() : Blocks.BRICK_WALL.defaultBlockState();
                // 4x4 wooden floor with brick hearth pad under the 2x2 Russian Pech
                for (int x = -2; x <= 1; x++) {
                    for (int z = -2; z <= 1; z++) {
                        boolean underPech = (x == -1 || x == 0) && (z == -1 || z == 0);
                        list.add(new BlockEntry(x, 0, z, underPech ? bricks : spruce));
                    }
                }
                if (ModBlocks.PECH != null) {
                    Direction facing = Direction.SOUTH;
                    // Controller (mouth_left) at (-1, 1, 0) so for SOUTH facing the 2x2 Pech sits on x in [-1..0], z in [-1..0], y in [1..2]
                    int cx = -1, cy = 1, cz = 0;
                    for (PechPart part : PechPart.values()) {
                        int[] off = part.offset(facing.getStepX(), facing.getStepZ());
                        BlockState st = ModBlocks.PECH.get().defaultBlockState()
                                .setValue(PechBlock.FACING, facing)
                                .setValue(PechBlock.LIT, true)
                                .setValue(PechBlock.PART, part);
                        list.add(new BlockEntry(cx + off[0], cy + off[1], cz + off[2], st));
                    }
                    int[] flueOff = PechPart.FLUE.offset(facing.getStepX(), facing.getStepZ());
                    list.add(new BlockEntry(cx + flueOff[0], cy + flueOff[1] + 1, cz + flueOff[2], chimney));
                    list.add(new BlockEntry(cx + flueOff[0], cy + flueOff[1] + 2, cz + flueOff[2], chimney));
                } else {
                    list.add(new BlockEntry(0, 1, 0, Blocks.FURNACE.defaultBlockState()));
                    list.add(new BlockEntry(0, 2, 0, chimney));
                    list.add(new BlockEntry(0, 3, 0, chimney));
                }
                return new Blueprint(id, 4, 10.2f, list);
            }
            case "ice_cellar_vault" -> {
                BlockState ice = Blocks.PACKED_ICE.defaultBlockState();
                BlockState crate = ModBlocks.ICE_CELLAR_BOX != null
                        ? ModBlocks.ICE_CELLAR_BOX.get().defaultBlockState()
                        : Blocks.BARREL.defaultBlockState();
                for (int y = 0; y <= 2; y++) {
                    for (int x = -1; x <= 1; x++) {
                        for (int z = -1; z <= 1; z++) {
                            if (x == 0 && y == 1 && z == 0) {
                                list.add(new BlockEntry(x, y, z, crate));
                            } else {
                                list.add(new BlockEntry(x, y, z, ice));
                            }
                        }
                    }
                }
                return new Blueprint(id, 2, 11.2f, list);
            }
            case "cross_prorub" -> {
                BlockState lakeIce = ModBlocks.LAKE_ICE != null
                        ? ModBlocks.LAKE_ICE.get().defaultBlockState()
                        : Blocks.ICE.defaultBlockState();
                BlockState waterProxy = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
                BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        boolean isCross = (x == 0 && Math.abs(z) <= 1) || (z == 0 && Math.abs(x) <= 1);
                        list.add(new BlockEntry(x, 0, z, isCross ? waterProxy : lakeIce));
                    }
                }
                list.add(new BlockEntry(-2, 1, -2, snow));
                list.add(new BlockEntry(2, 1, -2, snow));
                return new Blueprint(id, 1, 10.5f, list);
            }
            case "maslenitsa_pyre" -> {
                BlockState hay = Blocks.HAY_BLOCK.defaultBlockState();
                BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
                BlockState fire = Blocks.CAMPFIRE.defaultBlockState();
                BlockState effigy = ModBlocks.MASLENITSA_EFFIGY != null
                        ? ModBlocks.MASLENITSA_EFFIGY.get().defaultBlockState()
                        : Blocks.HAY_BLOCK.defaultBlockState();
                BlockState bliny = ModBlocks.PLACED_BLINY != null
                        ? ModBlocks.PLACED_BLINY.get().defaultBlockState()
                        : Blocks.CAKE.defaultBlockState();
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) {
                        list.add(new BlockEntry(x, 0, z, (x == 0 && z == 0) ? hay : log));
                    }
                }
                list.add(new BlockEntry(-1, 1, -1, fire));
                list.add(new BlockEntry(1, 1, -1, fire));
                list.add(new BlockEntry(-1, 1, 1, fire));
                list.add(new BlockEntry(1, 1, 1, fire));
                list.add(new BlockEntry(0, 1, 0, effigy));
                list.add(new BlockEntry(0, 1, 1, bliny));
                return new Blueprint(id, 1, 13.0f, list);
            }
            default -> {
                list.add(new BlockEntry(0, 0, 0, Blocks.SNOW_BLOCK.defaultBlockState()));
                return new Blueprint(id, 0, 14.0f, list);
            }
        }
    }

    /**
     * Renders the isometric 3D multiblock blueprint inside a parchment frame (w x h)
     * and draws clickable layer-slicing pills at the bottom-right.
     */
    public static void render(
            GuiGraphics g,
            Font font,
            int x, int y, int w, int h,
            String blueprintId,
            int layerFilter,
            float animTicks,
            int mouseX, int mouseY,
            PillRegistrar pills,
            IntConsumer onSelectLayer
    ) {
        // Warm parchment blueprint box with fine sepia grid
        g.fill(x, y, x + w, y + h, 0xFFEDE2C7);
        for (int gx = x + 8; gx < x + w - 2; gx += 12) {
            g.fill(gx, y + 1, gx + 1, y + h - 1, 0x1A6B5238);
        }
        for (int gy = y + 8; gy < y + h - 2; gy += 12) {
            g.fill(x + 1, gy, x + w - 1, gy + 1, 0x1A6B5238);
        }
        // Double antique border
        g.renderOutline(x, y, w, h, 0xFF8B6B43);
        g.renderOutline(x + 1, y + 1, w - 2, h - 2, 0x55C9A35B);

        Blueprint bp = build(blueprintId);
        BlockRenderDispatcher brd = Minecraft.getInstance().getBlockRenderer();

        g.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
        g.flush();
        Lighting.setupFor3DItems();
        RenderSystem.enableDepthTest();

        PoseStack pose = g.pose();
        pose.pushPose();
        float centerX = x + w * 0.44f;
        float centerY = y + h * 0.56f;
        pose.translate(centerX, centerY, 80.0f);
        pose.scale(bp.scale(), -bp.scale(), bp.scale());
        pose.mulPose(Axis.XP.rotationDegrees(30.0f));
        float yaw = 38.0f + (float) Math.sin(animTicks * 0.025f) * 26.0f;
        pose.mulPose(Axis.YP.rotationDegrees(yaw));

        boolean explodedVault = layerFilter < 0 && "ice_cellar_vault".equals(blueprintId);
        float yStep = explodedVault ? 1.42f : 1.0f;
        float yCenterOffset = bp.maxY() * yStep * 0.48f;
        for (BlockEntry entry : bp.blocks()) {
            if (layerFilter >= 0 && entry.y() != layerFilter) continue;
            pose.pushPose();
            pose.translate(entry.x() - 0.5f, entry.y() * yStep - yCenterOffset, entry.z() - 0.5f);
            brd.renderSingleBlock(
                    entry.state(),
                    pose,
                    g.bufferSource(),
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY
            );
            pose.popPose();
        }
        pose.popPose();
        g.flush();
        RenderSystem.disableDepthTest();
        g.disableScissor();

        // Layer-slicing pills in bottom-right corner (elevated Z so 3D blocks never occlude them)
        if (bp.maxY() > 0) {
            pose.pushPose();
            pose.translate(0.0f, 0.0f, 260.0f);
            int pillCount = bp.maxY() + 2; // "All" + L1..L(maxY+1)
            int py = y + h - 13;
            int px = x + w - 4;
            for (int idx = pillCount - 1; idx >= 0; idx--) {
                int targetLayer = (idx == 0) ? -1 : (idx - 1);
                String label = (targetLayer == -1)
                        ? Component.translatable("screen.christmassurvival.almanac.layer_all").getString()
                        : "L" + (targetLayer + 1);
                int pw = Math.max(13, font.width(label) + 5);
                px -= pw;
                boolean active = (layerFilter == targetLayer);
                boolean hover = mouseX >= px && mouseX < px + pw && mouseY >= py && mouseY < py + 11;
                int bg = active ? 0xFF7B241C : (hover ? 0xFFD9C49B : 0xFFE6D7B6);
                int border = active ? 0xFFC9A35B : 0xFF9C8159;
                int textCol = active ? 0xFFFFF4DC : 0xFF422C1D;
                g.fill(px, py, px + pw, py + 11, bg);
                g.renderOutline(px, py, pw, 11, border);
                int tx = px + (pw - font.width(label)) / 2;
                g.drawString(font, label, tx, py + 2, textCol, false);
                int chosen = targetLayer;
                pills.addPill(px, py, pw, 11, () -> onSelectLayer.accept(chosen));
                px -= 2;
            }
            pose.popPose();
        }
    }
}

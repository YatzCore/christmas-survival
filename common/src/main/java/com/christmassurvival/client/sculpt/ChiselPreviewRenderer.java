package com.christmassurvival.client.sculpt;

import com.christmassurvival.block.CarvedVoxelBlockEntity;
import com.christmassurvival.item.CarvingChiselItem;
import com.christmassurvival.item.AuroraBrushItem;
import com.christmassurvival.network.CarveVoxelPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.sculpt.CarvedShape;
import com.christmassurvival.sculpt.CarvingBrush;
import com.christmassurvival.sculpt.VoxelGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Replace the vanilla outline with the actual changed cells. Rebuild only when the stamp changes. */
public final class ChiselPreviewRenderer {
    private static final VoxelGrid FULL = new VoxelGrid(true);
    private static VoxelGrid previous;
    private static VoxelGrid.Hit previousHit;
    private static CarvingBrush previousBrush;
    private static boolean previousAdd;
    private static VoxelShape outline;
    private static boolean blocked;

    private ChiselPreviewRenderer() {}

    @Nullable
    static InteractionHand hand(Minecraft mc) {
        if (mc.player == null || mc.screen != null || mc.player.isSpectator()) return null;
        for (InteractionHand hand : InteractionHand.values()) {
            var stack = mc.player.getItemInHand(hand);
            if (stack.getItem() instanceof AuroraBrushItem) return hand;
            if (stack.getItem() instanceof CarvingChiselItem) {
                return CarvingChiselItem.getMode(stack) == CarvingChiselItem.Mode.COMPLEX ? hand : null;
            }
        }
        return null;
    }

    public static boolean shortcut(CarveVoxelPayload.Action action) {
        InteractionHand hand = hand(Minecraft.getInstance());
        if (hand == null) return false;
        if (Minecraft.getInstance().player.getItemInHand(hand).getItem() instanceof AuroraBrushItem) {
            if (action != CarveVoxelPayload.Action.UNDO) {
                PaintPreview.cycle(hand, action == CarveVoxelPayload.Action.LARGER ? 1 : -1);
                return true;
            }
            PaintPreview.revealUndo();
        }
        Services.PLATFORM.sendToServer(new CarveVoxelPayload(hand, action));
        return true;
    }

    public static boolean render(PoseStack poses, VertexConsumer lines, BlockPos pos, BlockState state,
                                 double camX, double camY, double camZ) {
        Minecraft mc = Minecraft.getInstance();
        InteractionHand hand = hand(mc);
        if (hand == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult pick)
                || !pos.equals(pick.getBlockPos())) return false;
        var stack = mc.player.getItemInHand(hand);
        if (stack.getItem() instanceof AuroraBrushItem) {
            var preset = PaintPreview.preset();
            if (preset != null) {
                return draw(poses, lines, pos, pick, camX, camY, camZ, preset.outline(),
                        preset.sample() ? 0xFFFFD158 : 0xFF000000 | preset.color().swatch);
            }
            if (!(mc.level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be)) return false;
            return draw(poses, lines, pos, pick, camX, camY, camZ, PaintPreview.outline(be),
                    mc.player.isSecondaryUseActive() ? 0xFFFFD158 : 0xFFEFFFFF);
        }
        if (!((CarvingChiselItem) stack.getItem()).canCarveBlock(state)) return false;
        VoxelGrid source = mc.level.getBlockEntity(pos) instanceof CarvedVoxelBlockEntity be ? be.grid() : FULL;
        var hit = CarvingBrush.hit(pos, pick.getLocation(), pick.getDirection());
        var brush = CarvingChiselItem.brush(stack);
        boolean add = mc.player.isSecondaryUseActive();
        if (source != previous || !hit.equals(previousHit) || brush != previousBrush || add != previousAdd) {
            previous = source;
            previousHit = hit;
            previousBrush = brush;
            previousAdd = add;
            VoxelGrid mask = brush.changes(source, hit, add);
            blocked = mask.isEmpty() || !add && mask.filledCount() == source.filledCount();
            if (mask.isEmpty()) mask.set(hit.x(), hit.y(), hit.z(), true);
            outline = CarvedShape.of(mask);
        }
        int color = blocked ? 0xFFFF394A : add ? 0xFF16F298 : 0xFFFF713A;
        return draw(poses, lines, pos, pick, camX, camY, camZ, outline, color);
    }

    private static boolean draw(PoseStack poses, VertexConsumer lines, BlockPos pos, BlockHitResult pick,
                                double camX, double camY, double camZ, VoxelShape outline, int color) {
        // Shift toward the eye by a fraction of a pixel to keep lines clear on coplanar faces.
        var offset = pick.getLocation().subtract(camX, camY, camZ).normalize().scale(-0.002);
        poses.pushPose();
        poses.translate(pos.getX() - camX + offset.x, pos.getY() - camY + offset.y, pos.getZ() - camZ + offset.z);
        var pose = poses.last();
        outline.forAllEdges((x, y, z, a, b, c) -> {
            float dx = (float) Math.signum(a - x), dy = (float) Math.signum(b - y), dz = (float) Math.signum(c - z);
            lines.addVertex(pose, (float) x, (float) y, (float) z).setColor(color).setNormal(pose, dx, dy, dz);
            lines.addVertex(pose, (float) a, (float) b, (float) c).setColor(color).setNormal(pose, dx, dy, dz);
        });
        poses.popPose();
        return true;
    }
}

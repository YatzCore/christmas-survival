package com.christmassurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.tree.TreeDecorationSlot;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * Block entity renderer for all 5 Christmas Tree stages. The geometry itself lives in {@link ChristmasTreeModel}.
 */
public class ChristmasTreeRenderer implements BlockEntityRenderer<ChristmasTreeBlockEntity> {
    private static final ResourceLocation ATLAS = ChristmasSurvival.id("textures/entity/christmas_tree_3d.png");
    // Frame-tracked set to guarantee Sodium/section culling NEVER hides tall trees when looking high up!
    private static final Set<BlockPos> RENDERED_THIS_FRAME = new HashSet<>();

    public ChristmasTreeRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void beginFrame() {
        RENDERED_THIS_FRAME.clear();
    }

    /**
     * Renders Christmas trees during Fabric's {@code WorldRenderEvents.AFTER_ENTITIES} (which fires
     * right BEFORE vanilla's {@code blockentities} pass) so Sodium/vanilla subchunk culling on the
     * 1x1 base block can never hide tall canopies when looking up. Each handled position is recorded
     * in {@link #RENDERED_THIS_FRAME} so {@link #render} skips it during {@code blockentities} instead
     * of drawing a second overlapping copy (which caused severe z-fighting/flickering).
     */
    public static void renderMissedTrees(PoseStack poseStack, Camera camera, MultiBufferSource bufferSource, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || poseStack == null || bufferSource == null) return;

        Vec3 camPos = camera.getPosition();
        int camChunkX = ((int) Math.floor(camPos.x)) >> 4;
        int camChunkZ = ((int) Math.floor(camPos.z)) >> 4;
        int chunkRadius = 8;

        for (int cx = camChunkX - chunkRadius; cx <= camChunkX + chunkRadius; cx++) {
            for (int cz = camChunkZ - chunkRadius; cz <= camChunkZ + chunkRadius; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof ChristmasTreeBlockEntity treeBe)) continue;
                    BlockPos pos = treeBe.getBlockPos();

                    double distSq = pos.distToCenterSqr(camPos.x, camPos.y, camPos.z);
                    if (distSq > 128.0 * 128.0) continue;
                    if (!RENDERED_THIS_FRAME.add(pos.immutable())) continue;

                    int light = computeTreeLight(level, pos, treeBe.getStage(), LevelRenderer.getLightColor(level, pos));
                    poseStack.pushPose();
                    poseStack.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);
                    renderTreeGeometry(treeBe, partialTick, poseStack, bufferSource, light, OverlayTexture.NO_OVERLAY);
                    poseStack.popPose();
                }
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ChristmasTreeBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(ChristmasTreeBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        // On Fabric, renderMissedTrees runs in WorldRenderEvents.AFTER_ENTITIES (before blockentities)
        // and records every tree it draws. Skip here in the main pass to avoid double-rendering/z-fighting,
        // while still rendering normally in Iris's shadow pass and on NeoForge (where RENDERED_THIS_FRAME is empty).
        if (!ShaderCompat.isRenderingShadowPass() && RENDERED_THIS_FRAME.contains(be.getBlockPos())) {
            return;
        }
        int treeLight = computeTreeLight(be.getLevel(), be.getBlockPos(), be.getStage(), packedLight);
        renderTreeGeometry(be, partialTick, poseStack, bufferSource, treeLight, packedOverlay);
    }

    private static int computeTreeLight(net.minecraft.world.level.Level level, BlockPos pos, TreeStage stage, int baseLight) {
        if (level == null) return baseLight;
        int sampleY = Math.min(2, stage.getHeightBlocks() - 1);
        int aboveLight = LevelRenderer.getLightColor(level, pos.above(sampleY));
        return Math.max(baseLight, aboveLight);
    }

    private static void renderTreeGeometry(ChristmasTreeBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        TreeStage stage = be.getStage();
        BlockPos pos = be.getBlockPos();
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        double h = stage.getHeightBlocks() + 1.0;
        double dx = pos.getX() + 0.5 - cam.x;
        double dy = pos.getY() + h * 0.5 - cam.y;
        double dz = pos.getZ() + 0.5 - cam.z;
        // Trees are rendered even when their block is off screen, so skip the ones wholly behind the camera:
        // the bounding sphere around the tree (canopy, star and all) lies behind the view plane.
        double radius = h * 0.5 + stage.getCanopyReach() + 1.0;
        Vector3f look = camera.getLookVector();
        if (dx * look.x + dy * look.y + dz * look.z < -radius) return;

        EnumSet<TreeDecorationSlot> decorations = EnumSet.noneOf(TreeDecorationSlot.class);
        for (TreeDecorationSlot slot : TreeDecorationSlot.values()) {
            if (be.hasDecoration(slot)) decorations.add(slot);
        }
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        ChristmasTreeModel.State state = new ChristmasTreeModel.State(stage, decorations, be.getMountedStarTier(), be.getOrnamentStyle(), gameTime + partialTick);
        double hx = pos.getX() + 0.5 - cam.x, hz = pos.getZ() + 0.5 - cam.z;
        double distance = Math.sqrt(hx * hx + dy * dy + hz * hz);
        int lod = ChristmasTreeModel.lodFor(stage, distance);
        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        com.christmassurvival.lights.LightShowOverride.ActiveShow show =
                com.christmassurvival.lights.LightShowOverride.resolveClient(be.lightGroup(), pos, gameTime);
        com.christmassurvival.lights.LightGroup group = LightGroupsClient.get(be.lightGroup());
        TreeMesh.BulbTint tint = null;
        if (show != null) {
            tint = (index, t) -> com.christmassurvival.lights.YolkaShowSequence.bulb(
                    show.kind(), t - show.startGameTime(), index);
        } else if (group != null) {
            int[] palette = group.palette();
            tint = (index, t) -> com.christmassurvival.lights.LightShow.bulb(group.mode, palette, group.speed,
                    group.brightness / 100.0f, group.power, t, index);
        }
        ChristmasTreeModel.renderCached(state, poseStack, vc, packedLight, packedOverlay, lod, tint);
    }
}

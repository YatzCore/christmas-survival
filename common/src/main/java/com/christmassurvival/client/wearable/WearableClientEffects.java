package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Client-only worn-item effects of the local player: fog reach, ambience volume, goggle ice outlines. */
public final class WearableClientEffects {
    private static final int ICE_RADIUS = 10;
    private static final List<BlockPos> THIN_ICE = new ArrayList<>();
    private static boolean goggles;

    private WearableClientEffects() {}

    private static boolean enabled() {
        return ModConfig.get().wearableEffectsEnabled;
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    /** Multiplier for the blizzard fog distance: Snow Goggles x3, Rudolph Nose x2, Santa's Flying Sleigh x2.2. */
    public static float blizzardFogReach() {
        LocalPlayer p = player();
        if (p == null) return 1.0f;
        float reach = 1.0f;
        if (p.getVehicle() instanceof com.christmassurvival.vehicle.SantaSleighEntity) reach *= 2.2f;
        if (!enabled()) return reach;
        if (WearableQuery.wears(p, ModWearables.SNOW_GOGGLES)) reach *= 3.0f;
        if (WearableQuery.wears(p, ModWearables.RUDOLPH_NOSE)) reach *= 2.0f;
        return reach;
    }

    /** Fluffy Earmuffs: blizzard and wind ambience -70%. */
    public static float ambienceVolume() {
        LocalPlayer p = player();
        float setting = net.minecraft.util.Mth.clamp(com.christmassurvival.config.ModConfig.get().winterSoundVolume, 0f, 1f);
        return setting * (p != null && enabled() && WearableQuery.wears(p, ModWearables.FLUFFY_EARMUFFS) ? 0.3f : 1.0f);
    }

    /** Rescans thin ice near a goggle wearer twice a second. */
    public static void onClientTick() {
        LocalPlayer p = player();
        goggles = p != null && enabled() && WearableQuery.wears(p, ModWearables.SNOW_GOGGLES);
        if (!goggles) {
            THIN_ICE.clear();
            return;
        }
        if (p.tickCount % 10 != 0) return;
        THIN_ICE.clear();
        BlockPos center = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -ICE_RADIUS; dx <= ICE_RADIUS; dx++) {
            for (int dz = -ICE_RADIUS; dz <= ICE_RADIUS; dz++) {
                if (dx * dx + dz * dz > ICE_RADIUS * ICE_RADIUS) continue;
                for (int dy = -4; dy <= 3; dy++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (p.level().getBlockState(m).getBlock() instanceof ThinIceBlock) THIN_ICE.add(m.immutable());
                }
            }
        }
    }

    /** Snow Goggles: outline thin ice, shifting from cyan to orange to red as it cracks. */
    public static void renderThinIceOutlines(PoseStack poseStack, Camera camera) {
        if (!goggles || THIN_ICE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        Vec3 cam = camera.getPosition();
        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);
        for (BlockPos pos : THIN_ICE) {
            BlockState state = mc.level.getBlockState(pos);
            if (!(state.getBlock() instanceof ThinIceBlock)) continue;
            int cracks = state.getValue(ThinIceBlock.CRACKS);
            float r = cracks == 0 ? 0.45f : 1.0f;
            float g = cracks == 0 ? 0.9f : cracks == 1 ? 0.6f : 0.15f;
            float b = cracks == 0 ? 1.0f : 0.1f;
            LevelRenderer.renderLineBox(poseStack, lines, new AABB(pos).deflate(0.002), r, g, b, 0.85f);
        }
        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }
}

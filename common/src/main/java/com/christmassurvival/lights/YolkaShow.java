package com.christmassurvival.lights;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.chat.ChatPhrases;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles the "Yolochka, gori!" 3-call ritual and Snegurochka's tree-lighting climax.
 */
public final class YolkaShow {
    private static final int RADIUS = 16;
    private static final long WINDOW_TICKS = 600L; // 30s
    private static final Map<BlockPos, List<Long>> SHOUT_HISTORY = new ConcurrentHashMap<>();

    private YolkaShow() {}

    public static void onPlayerChat(ServerPlayer player, String raw) {
        if (!ChatPhrases.isYolochkaGori(raw)) return;
        ServerLevel level = player.serverLevel();
        BlockPos treePos = findNearestLitCapableTree(level, player.blockPosition(), RADIUS);
        if (treePos == null) return;

        long now = level.getGameTime();
        List<Long> stamps = SHOUT_HISTORY.computeIfAbsent(treePos.immutable(), k -> new ArrayList<>());
        stamps.removeIf(t -> now - t > WINDOW_TICKS);
        stamps.add(now);

        if (stamps.size() == 1) {
            UUID groupId = resolveGroupOverride(level, treePos, player);
            LightShowOverride.startShow(level, groupId, treePos, YolkaShowSequence.Kind.FLICKER_1);
            level.playSound(null, treePos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 0.9f);
            player.displayClientMessage(Component.translatable("message.christmassurvival.yolka_louder_1").withStyle(ChatFormatting.GOLD), true);
        } else if (stamps.size() == 2) {
            UUID groupId = resolveGroupOverride(level, treePos, player);
            LightShowOverride.startShow(level, groupId, treePos, YolkaShowSequence.Kind.FLICKER_2);
            level.playSound(null, treePos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.85f, 1.15f);
            player.displayClientMessage(Component.translatable("message.christmassurvival.yolka_louder_2").withStyle(ChatFormatting.GOLD), true);
        } else {
            stamps.clear();
            triggerShowForTree(level, treePos, player);
        }
    }

    public static boolean triggerShowForTree(ServerLevel level, BlockPos treePos, @Nullable ServerPlayer speaker) {
        if (!(level.getBlockEntity(treePos) instanceof ChristmasTreeBlockEntity treeBe)) return false;
        if (!treeBe.hasDecoration(TreeDecorationSlot.LIGHTS)) return false;

        UUID groupId = resolveGroupOverride(level, treePos, speaker);
        YolkaShowSequence.Kind kind = treeBe.getMountedStarTier() == StarTier.RED_STAR
                ? YolkaShowSequence.Kind.SHOW_KREMLIN
                : YolkaShowSequence.Kind.SHOW_CLASSIC;
        LightShowOverride.startShow(level, groupId, treePos, kind);
        level.playSound(null, treePos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.25f);
        if (speaker != null) {
            com.christmassurvival.advancement.WinterEventTrigger.award(speaker, com.christmassurvival.registry.ModCriteriaTriggers.YOLOCHKA_GORI);
        }

        if (speaker != null) {
            speaker.displayClientMessage(Component.translatable("message.christmassurvival.yolka_lit").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
        }
        return true;
    }

    @Nullable
    public static BlockPos findNearestLitCapableTree(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minY = Math.max(level.getMinBuildHeight(), center.getY() - 8);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + 8);
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    cursor.set(x, y, z);
                    if (level.getBlockEntity(cursor) instanceof ChristmasTreeBlockEntity tree
                            && tree.hasDecoration(TreeDecorationSlot.LIGHTS)) {
                        double d2 = cursor.distSqr(center);
                        if (d2 <= radius * (double) radius && d2 < bestDistSq) {
                            bestDistSq = d2;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    @Nullable
    private static UUID resolveGroupOverride(ServerLevel level, BlockPos treePos, @Nullable ServerPlayer speaker) {
        if (!(level.getBlockEntity(treePos) instanceof ChristmasTreeBlockEntity tree)) return null;
        UUID gid = tree.lightGroup();
        if (gid == null) return null;
        LightGroup group = LightGroupsSavedData.get(level.getServer()).get(gid);
        if (group == null) return null;
        if (!group.hasPassword()) return gid;
        if (speaker != null && group.mayManage(speaker.getUUID())) return gid;
        return null;
    }

    public static void clear() {
        SHOUT_HISTORY.clear();
    }
}

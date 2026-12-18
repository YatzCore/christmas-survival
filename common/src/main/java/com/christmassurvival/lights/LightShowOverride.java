package com.christmassurvival.lights;

import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.block.LightGlow;
import com.christmassurvival.block.LightPower;
import com.christmassurvival.music.MusicBeatShow;
import com.christmassurvival.music.MusicTrack;
import com.christmassurvival.network.SyncMusicShowPayload;
import com.christmassurvival.network.YolkaShowPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Transient, never-saved light show override for "Yolochka, gori!" and Snegurochka tree lighting.
 * Temporarily drives bulbs & block light FULL without mutating saved {@link LightGroup} settings.
 */
public final class LightShowOverride {
    public record ActiveShow(
            @Nullable UUID groupId,
            BlockPos treePos,
            ResourceKey<Level> dimension,
            YolkaShowSequence.Kind kind,
            @Nullable MusicTrack musicTrack,
            long startGameTime,
            int durationTicks
    ) {
        public float elapsed(long currentGameTime, float partialTick) {
            return (currentGameTime - startGameTime) + partialTick;
        }

        public boolean isExpired(long currentGameTime) {
            return currentGameTime >= startGameTime + durationTicks;
        }
    }

    public static LightShow.BulbState bulb(ActiveShow show, float animTicks, int bulbIndex) {
        float elapsed = animTicks - show.startGameTime();
        if (show.musicTrack() != null) {
            return MusicBeatShow.bulb(show.musicTrack(), elapsed, bulbIndex);
        }
        return YolkaShowSequence.bulb(show.kind(), elapsed, bulbIndex);
    }

    public static LightGlow blockGlow(ActiveShow show, long gameTime, int chaseIndex, int firstBulbIndex) {
        long elapsed = gameTime - show.startGameTime();
        if (show.musicTrack() != null) {
            return MusicBeatShow.blockGlow(show.musicTrack(), elapsed, chaseIndex, firstBulbIndex);
        }
        return YolkaShowSequence.blockGlow(show.kind(), elapsed, chaseIndex, firstBulbIndex);
    }

    private static final Map<UUID, ActiveShow> SERVER_GROUP_SHOWS = new ConcurrentHashMap<>();
    private static final Map<BlockPos, ActiveShow> SERVER_TREE_SHOWS = new ConcurrentHashMap<>();

    private static final Map<UUID, ActiveShow> CLIENT_GROUP_SHOWS = new ConcurrentHashMap<>();
    private static final Map<BlockPos, ActiveShow> CLIENT_TREE_SHOWS = new ConcurrentHashMap<>();

    private LightShowOverride() {}

    public static void startShow(ServerLevel level, @Nullable UUID groupId, BlockPos treePos, YolkaShowSequence.Kind kind) {
        long start = level.getGameTime();
        int duration = kind.durationTicks();
        ActiveShow show = new ActiveShow(groupId, treePos.immutable(), level.dimension(), kind, null, start, duration);
        if (groupId != null) {
            SERVER_GROUP_SHOWS.put(groupId, show);
            forceGroupPowerFull(level, groupId);
        } else {
            SERVER_TREE_SHOWS.put(treePos.immutable(), show);
            forceTreePowerFull(level, treePos);
        }

        YolkaShowPayload payload = new YolkaShowPayload(groupId, treePos.immutable(), kind.ordinal(), start, duration);
        double maxDistSq = 64.0 * 64.0;
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().distSqr(treePos) <= maxDistSq) {
                Services.PLATFORM.sendToPlayer(sp, payload);
            }
        }
    }

    public static void startMusicShow(ServerLevel level, @Nullable UUID groupId, BlockPos sourcePos,
                                      MusicTrack track, int durationTicks) {
        long start = level.getGameTime();
        ActiveShow show = new ActiveShow(groupId, sourcePos.immutable(), level.dimension(),
                YolkaShowSequence.Kind.SHOW_CLASSIC, track, start, durationTicks);
        if (groupId != null) {
            SERVER_GROUP_SHOWS.put(groupId, show);
            forceGroupPowerFull(level, groupId);
        } else {
            SERVER_TREE_SHOWS.put(sourcePos.immutable(), show);
            if (level.getBlockEntity(sourcePos) instanceof ChristmasTreeBlockEntity) {
                forceTreePowerFull(level, sourcePos);
            }
        }
        SyncMusicShowPayload payload = new SyncMusicShowPayload(true, groupId, sourcePos.immutable(), track.ordinal(), start, durationTicks);
        double maxDistSq = 64.0 * 64.0;
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().distSqr(sourcePos) <= maxDistSq) {
                Services.PLATFORM.sendToPlayer(sp, payload);
            }
        }
    }

    public static void stopMusicShow(ServerLevel level, @Nullable UUID groupId, BlockPos sourcePos) {
        if (groupId != null) {
            ActiveShow removed = SERVER_GROUP_SHOWS.remove(groupId);
            if (removed != null) {
                LightGroup group = LightGroupsSavedData.get(level.getServer()).get(groupId);
                if (group != null) LightApplier.applyGroup(level, group);
            }
        } else {
            SERVER_TREE_SHOWS.entrySet().removeIf(e -> e.getValue().musicTrack() != null);
        }
        SyncMusicShowPayload payload = new SyncMusicShowPayload(false, groupId, sourcePos.immutable(), 0, level.getGameTime(), 0);
        double maxDistSq = 64.0 * 64.0;
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().distSqr(sourcePos) <= maxDistSq) {
                Services.PLATFORM.sendToPlayer(sp, payload);
            }
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (!SERVER_GROUP_SHOWS.isEmpty()) {
            Iterator<Map.Entry<UUID, ActiveShow>> it = SERVER_GROUP_SHOWS.entrySet().iterator();
            while (it.hasNext()) {
                ActiveShow show = it.next().getValue();
                ServerLevel level = server.getLevel(show.dimension());
                if (level == null) {
                    it.remove();
                    continue;
                }
                long now = level.getGameTime();
                if (show.isExpired(now)) {
                    it.remove();
                    LightGroup group = LightGroupsSavedData.get(server).get(show.groupId());
                    if (group != null) {
                        LightApplier.applyGroup(level, group);
                    }
                } else {
                    tickFinaleParticles(level, show, now);
                }
            }
        }

        if (!SERVER_TREE_SHOWS.isEmpty()) {
            Iterator<Map.Entry<BlockPos, ActiveShow>> it = SERVER_TREE_SHOWS.entrySet().iterator();
            while (it.hasNext()) {
                ActiveShow show = it.next().getValue();
                ServerLevel level = server.getLevel(show.dimension());
                if (level == null) {
                    it.remove();
                    continue;
                }
                long now = level.getGameTime();
                if (show.isExpired(now)) {
                    it.remove();
                    if (level.isLoaded(show.treePos())) {
                        LightApplier.applyMember(level, show.treePos());
                    }
                } else {
                    tickFinaleParticles(level, show, now);
                }
            }
        }
    }

    private static void tickFinaleParticles(ServerLevel level, ActiveShow show, long now) {
        if (show.kind() != YolkaShowSequence.Kind.SHOW_KREMLIN) return;
        long elapsed = now - show.startGameTime();
        if (elapsed < YolkaShowSequence.COMBO_END || elapsed % 8L != 0L) return;
        if (!level.isLoaded(show.treePos())) return;
        double topY = show.treePos().getY() + 4.5;
        if (level.getBlockEntity(show.treePos()) instanceof ChristmasTreeBlockEntity tree) {
            topY = show.treePos().getY() + tree.getStage().getHeightBlocks() + 0.8;
        }
        level.sendParticles(ParticleTypes.FIREWORK,
                show.treePos().getX() + 0.5, topY + 0.6, show.treePos().getZ() + 0.5,
                6, 0.35, 0.35, 0.35, 0.08);
        level.sendParticles(ParticleTypes.END_ROD,
                show.treePos().getX() + 0.5, topY + 0.4, show.treePos().getZ() + 0.5,
                5, 0.3, 0.25, 0.3, 0.04);
        if (elapsed % 24L == 0L) {
            level.playSound(null, show.treePos(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.BLOCKS, 0.45f, 1.35f);
        }
    }

    public static void applyClient(YolkaShowPayload payload) {
        ActiveShow show = new ActiveShow(
                payload.groupId(),
                payload.treePos(),
                Level.OVERWORLD,
                YolkaShowSequence.Kind.byOrdinal(payload.kindOrdinal()),
                null,
                payload.startGameTime(),
                payload.durationTicks()
        );
        if (payload.groupId() != null) {
            CLIENT_GROUP_SHOWS.put(payload.groupId(), show);
        } else {
            CLIENT_TREE_SHOWS.put(payload.treePos(), show);
        }
    }

    public static void applyClientMusic(SyncMusicShowPayload payload) {
        if (!payload.active()) {
            if (payload.groupId() != null) {
                CLIENT_GROUP_SHOWS.remove(payload.groupId());
            }
            CLIENT_TREE_SHOWS.entrySet().removeIf(e -> e.getValue().musicTrack() != null);
            return;
        }
        MusicTrack track = MusicTrack.byOrdinal(payload.trackOrdinal());
        ActiveShow show = new ActiveShow(
                payload.groupId(),
                payload.sourcePos(),
                Level.OVERWORLD,
                YolkaShowSequence.Kind.SHOW_CLASSIC,
                track,
                payload.startGameTime(),
                payload.durationTicks()
        );
        if (payload.groupId() != null) {
            CLIENT_GROUP_SHOWS.put(payload.groupId(), show);
        } else {
            CLIENT_TREE_SHOWS.put(payload.sourcePos(), show);
        }
    }

    @Nullable
    public static ActiveShow resolveClient(@Nullable UUID groupId, @Nullable BlockPos pos, long gameTime) {
        if (groupId != null) {
            ActiveShow show = CLIENT_GROUP_SHOWS.get(groupId);
            if (show != null) {
                if (show.isExpired(gameTime)) {
                    CLIENT_GROUP_SHOWS.remove(groupId, show);
                } else {
                    return show;
                }
            }
        }
        if (pos != null) {
            ActiveShow show = CLIENT_TREE_SHOWS.get(pos);
            if (show != null) {
                if (show.isExpired(gameTime)) {
                    CLIENT_TREE_SHOWS.remove(pos, show);
                } else {
                    return show;
                }
            }
        }
        return null;
    }

    public static void clearServer() {
        SERVER_GROUP_SHOWS.clear();
        SERVER_TREE_SHOWS.clear();
    }

    public static void clearClient() {
        CLIENT_GROUP_SHOWS.clear();
        CLIENT_TREE_SHOWS.clear();
    }

    private static void forceGroupPowerFull(ServerLevel anyLevel, UUID groupId) {
        for (GlobalPos gp : LightMembers.of(groupId)) {
            ServerLevel target = anyLevel.getServer().getLevel(gp.dimension());
            if (target != null && target.isLoaded(gp.pos())) {
                setPowerFull(target, gp.pos());
                if (target.getBlockEntity(gp.pos()) instanceof ChristmasTreeBlockEntity tree) {
                    for (int i = 1; i < tree.getStage().getHeightBlocks(); i++) {
                        BlockPos part = gp.pos().above(i);
                        if (target.getBlockState(part).getBlock() instanceof ChristmasTreePartBlock) {
                            setPowerFull(target, part);
                        }
                    }
                }
            }
        }
    }

    private static void forceTreePowerFull(ServerLevel level, BlockPos basePos) {
        setPowerFull(level, basePos);
        if (level.getBlockEntity(basePos) instanceof ChristmasTreeBlockEntity tree) {
            for (int i = 1; i < tree.getStage().getHeightBlocks(); i++) {
                BlockPos part = basePos.above(i);
                if (level.getBlockState(part).getBlock() instanceof ChristmasTreePartBlock) {
                    setPowerFull(level, part);
                }
            }
        }
    }

    private static void setPowerFull(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(LightPower.PROPERTY) && state.getValue(LightPower.PROPERTY) != LightPower.FULL) {
            level.setBlock(pos, state.setValue(LightPower.PROPERTY, LightPower.FULL), Block.UPDATE_CLIENTS);
        }
    }
}

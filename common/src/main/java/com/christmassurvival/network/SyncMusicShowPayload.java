package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Server -> Client synchronization for Brass Gramophone playback and beat-synced Light Shows.
 */
public record SyncMusicShowPayload(
        boolean active,
        @Nullable UUID groupId,
        BlockPos sourcePos,
        int trackOrdinal,
        long startGameTime,
        int durationTicks
) implements CustomPacketPayload {
    public static final Type<SyncMusicShowPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_music_show"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncMusicShowPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncMusicShowPayload decode(RegistryFriendlyByteBuf buf) {
            boolean active = ByteBufCodecs.BOOL.decode(buf);
            boolean hasGroup = ByteBufCodecs.BOOL.decode(buf);
            UUID groupId = hasGroup ? UUIDUtil.STREAM_CODEC.decode(buf) : null;
            BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
            int trackOrd = ByteBufCodecs.VAR_INT.decode(buf);
            long start = ByteBufCodecs.VAR_LONG.decode(buf);
            int duration = ByteBufCodecs.VAR_INT.decode(buf);
            return new SyncMusicShowPayload(active, groupId, pos, trackOrd, start, duration);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncMusicShowPayload p) {
            ByteBufCodecs.BOOL.encode(buf, p.active());
            ByteBufCodecs.BOOL.encode(buf, p.groupId() != null);
            if (p.groupId() != null) {
                UUIDUtil.STREAM_CODEC.encode(buf, p.groupId());
            }
            BlockPos.STREAM_CODEC.encode(buf, p.sourcePos());
            ByteBufCodecs.VAR_INT.encode(buf, p.trackOrdinal());
            ByteBufCodecs.VAR_LONG.encode(buf, p.startGameTime());
            ByteBufCodecs.VAR_INT.encode(buf, p.durationTicks());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public record YolkaShowPayload(
        @Nullable UUID groupId,
        BlockPos treePos,
        int kindOrdinal,
        long startGameTime,
        int durationTicks
) implements CustomPacketPayload {

    public static final Type<YolkaShowPayload> TYPE = new Type<>(ChristmasSurvival.id("yolka_show"));

    public static final StreamCodec<RegistryFriendlyByteBuf, YolkaShowPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBoolean(payload.groupId != null);
                if (payload.groupId != null) buf.writeUUID(payload.groupId);
                buf.writeBlockPos(payload.treePos);
                buf.writeVarInt(payload.kindOrdinal);
                buf.writeVarLong(payload.startGameTime);
                buf.writeVarInt(payload.durationTicks);
            },
            buf -> {
                UUID gid = buf.readBoolean() ? buf.readUUID() : null;
                BlockPos pos = buf.readBlockPos();
                int kind = buf.readVarInt();
                long start = buf.readVarLong();
                int duration = buf.readVarInt();
                return new YolkaShowPayload(gid, pos, kind, start, duration);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

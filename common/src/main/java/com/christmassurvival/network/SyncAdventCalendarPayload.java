package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> Client payload opening the 24-Door Advent Calendar UI. */
public record SyncAdventCalendarPayload(
        BlockPos pos,
        long startDay,
        long currentDay,
        int openedMask,
        int packedMask,
        String packerName
) implements CustomPacketPayload {
    public static final Type<SyncAdventCalendarPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_advent_calendar"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAdventCalendarPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SyncAdventCalendarPayload::pos,
            ByteBufCodecs.VAR_LONG, SyncAdventCalendarPayload::startDay,
            ByteBufCodecs.VAR_LONG, SyncAdventCalendarPayload::currentDay,
            ByteBufCodecs.VAR_INT, SyncAdventCalendarPayload::openedMask,
            ByteBufCodecs.VAR_INT, SyncAdventCalendarPayload::packedMask,
            ByteBufCodecs.STRING_UTF8, SyncAdventCalendarPayload::packerName,
            SyncAdventCalendarPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

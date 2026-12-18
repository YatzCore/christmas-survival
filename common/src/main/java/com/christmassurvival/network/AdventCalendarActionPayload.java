package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> Server request to open Advent Calendar door index [0..23]. */
public record AdventCalendarActionPayload(BlockPos pos, int doorIndex) implements CustomPacketPayload {
    public static final Type<AdventCalendarActionPayload> TYPE = new Type<>(ChristmasSurvival.id("advent_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AdventCalendarActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AdventCalendarActionPayload::pos,
            ByteBufCodecs.VAR_INT, AdventCalendarActionPayload::doorIndex,
            AdventCalendarActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

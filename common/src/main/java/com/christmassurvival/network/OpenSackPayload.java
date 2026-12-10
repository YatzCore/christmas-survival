package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the "open Santa's Sack" key was pressed. */
public record OpenSackPayload() implements CustomPacketPayload {
    public static final OpenSackPayload INSTANCE = new OpenSackPayload();
    public static final Type<OpenSackPayload> TYPE = new Type<>(ChristmasSurvival.id("open_sack"));
    public static final StreamCodec<ByteBuf, OpenSackPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

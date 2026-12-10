package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the sled this driver simulates hit a wall and lost {@code lostSpeed} blocks/tick. */
public record SledCrashPayload(float lostSpeed) implements CustomPacketPayload {
    public static final Type<SledCrashPayload> TYPE = new Type<>(ChristmasSurvival.id("sled_crash"));
    public static final StreamCodec<ByteBuf, SledCrashPayload> STREAM_CODEC =
            ByteBufCodecs.FLOAT.map(SledCrashPayload::new, SledCrashPayload::lostSpeed);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

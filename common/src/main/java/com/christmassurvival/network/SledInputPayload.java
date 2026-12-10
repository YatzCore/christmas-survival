package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the sled driver's keys changed ({@link com.christmassurvival.vehicle.SledControls#pack()}). */
public record SledInputPayload(byte bits) implements CustomPacketPayload {
    public static final Type<SledInputPayload> TYPE = new Type<>(ChristmasSurvival.id("sled_input"));
    public static final StreamCodec<ByteBuf, SledInputPayload> STREAM_CODEC =
            ByteBufCodecs.BYTE.map(SledInputPayload::new, SledInputPayload::bits);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

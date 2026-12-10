package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SniperGlintPayload(double x, double y, double z, boolean intense) implements CustomPacketPayload {
    public static final Type<SniperGlintPayload> TYPE = new Type<>(ChristmasSurvival.id("sniper_glint"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SniperGlintPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, SniperGlintPayload::x,
            ByteBufCodecs.DOUBLE, SniperGlintPayload::y,
            ByteBufCodecs.DOUBLE, SniperGlintPayload::z,
            ByteBufCodecs.BOOL, SniperGlintPayload::intense,
            SniperGlintPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

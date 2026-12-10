package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> client, once a second for a player carrying a thermometer: what it reads ({@code c}, lagging like
 * mercury), the air it is creeping toward ({@code air}) and where that air is ({@code source}).
 */
public record SyncAirTempPayload(float c, float air, int source) implements CustomPacketPayload {
    public static final Type<SyncAirTempPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_air_temp"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncAirTempPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, SyncAirTempPayload::c,
            ByteBufCodecs.FLOAT, SyncAirTempPayload::air,
            ByteBufCodecs.VAR_INT, SyncAirTempPayload::source,
            SyncAirTempPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

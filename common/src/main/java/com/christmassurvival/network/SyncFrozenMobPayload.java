package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> Client sync of a nearby mob's frost progress and Ice Crystal encasement.
 */
public record SyncFrozenMobPayload(
        int entityId,
        float frost,
        boolean crystallized
) implements CustomPacketPayload {
    public static final Type<SyncFrozenMobPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_frozen_mob"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncFrozenMobPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncFrozenMobPayload decode(RegistryFriendlyByteBuf buf) {
            return new SyncFrozenMobPayload(
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)
            );
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncFrozenMobPayload payload) {
            ByteBufCodecs.VAR_INT.encode(buf, payload.entityId());
            ByteBufCodecs.FLOAT.encode(buf, payload.frost());
            ByteBufCodecs.BOOL.encode(buf, payload.crystallized());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

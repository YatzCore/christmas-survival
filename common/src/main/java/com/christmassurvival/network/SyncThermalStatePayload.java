package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> Client sync of local player's Frost Creep, Hearth Glow, and Soaked state.
 */
public record SyncThermalStatePayload(
        float frost,
        float hearthGlow,
        float soaked
) implements CustomPacketPayload {
    public static final Type<SyncThermalStatePayload> TYPE = new Type<>(ChristmasSurvival.id("sync_thermal_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncThermalStatePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncThermalStatePayload decode(RegistryFriendlyByteBuf buf) {
            return new SyncThermalStatePayload(
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf)
            );
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncThermalStatePayload payload) {
            ByteBufCodecs.FLOAT.encode(buf, payload.frost());
            ByteBufCodecs.FLOAT.encode(buf, payload.hearthGlow());
            ByteBufCodecs.FLOAT.encode(buf, payload.soaked());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

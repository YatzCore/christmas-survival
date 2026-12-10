package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client -> Server: whether the angler is currently holding Right-Click to reel during a Trophy Tug-of-War.
 */
public record IceFishingReelPayload(boolean reeling) implements CustomPacketPayload {
    public static final Type<IceFishingReelPayload> TYPE = new Type<>(ChristmasSurvival.id("ice_fishing_reel"));

    public static final StreamCodec<RegistryFriendlyByteBuf, IceFishingReelPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public IceFishingReelPayload decode(RegistryFriendlyByteBuf buf) {
            return new IceFishingReelPayload(buf.readBoolean());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, IceFishingReelPayload p) {
            buf.writeBoolean(p.reeling());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

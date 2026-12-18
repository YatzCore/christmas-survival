package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S packet sent when the player left-clicks/swings a Hockey Stick to strike a nearby puck smoothly. */
public record HockeyStickSwingPayload(boolean slapshot) implements CustomPacketPayload {
    public static final Type<HockeyStickSwingPayload> TYPE =
            new Type<>(ChristmasSurvival.id("hockey_stick_swing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HockeyStickSwingPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public HockeyStickSwingPayload decode(RegistryFriendlyByteBuf buf) {
            return new HockeyStickSwingPayload(buf.readBoolean());
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, HockeyStickSwingPayload p) {
            buf.writeBoolean(p.slapshot);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

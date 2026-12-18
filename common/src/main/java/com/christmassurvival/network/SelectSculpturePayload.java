package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S selection of a preset sculpture in the Simple Mode Winter Sculpting GUI. */
public record SelectSculpturePayload(int containerId, int recipeIndex) implements CustomPacketPayload {
    public static final Type<SelectSculpturePayload> TYPE = new Type<>(ChristmasSurvival.id("select_sculpture"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectSculpturePayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.containerId);
                buf.writeVarInt(p.recipeIndex);
            },
            buf -> new SelectSculpturePayload(buf.readVarInt(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

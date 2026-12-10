package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.UUID;

/** Server to client: open the controller screen for a group (sent after the item got its group id). */
public record OpenLightControllerPayload(UUID group) implements CustomPacketPayload {
    public static final Type<OpenLightControllerPayload> TYPE = new Type<>(ChristmasSurvival.id("open_light_controller"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenLightControllerPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> buf.writeUUID(p.group),
            buf -> new OpenLightControllerPayload(buf.readUUID()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

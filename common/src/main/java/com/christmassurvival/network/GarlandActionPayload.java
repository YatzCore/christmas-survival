package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Client to server: interact with a mid-air draped garland strand or clipped ornament, or cancel a pending anchor. */
public record GarlandActionPayload(
        Action action,
        @Nullable UUID spanId,
        @Nullable UUID ornamentId,
        float t,
        InteractionHand hand
) implements CustomPacketPayload {
    public enum Action {
        CLIP_DECOR,
        CUT,
        LINK_LIGHTS,
        LINK_WEARABLE,
        USE_STOCKING,
        CANCEL_ANCHOR
    }

    public static final Type<GarlandActionPayload> TYPE = new Type<>(ChristmasSurvival.id("garland_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GarlandActionPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.action);
                buf.writeBoolean(p.spanId != null);
                if (p.spanId != null) buf.writeUUID(p.spanId);
                buf.writeBoolean(p.ornamentId != null);
                if (p.ornamentId != null) buf.writeUUID(p.ornamentId);
                buf.writeFloat(p.t);
                buf.writeEnum(p.hand);
            },
            buf -> new GarlandActionPayload(
                    buf.readEnum(Action.class),
                    buf.readBoolean() ? buf.readUUID() : null,
                    buf.readBoolean() ? buf.readUUID() : null,
                    buf.readFloat(),
                    buf.readEnum(InteractionHand.class)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

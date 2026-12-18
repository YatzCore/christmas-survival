package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

/** Supplemental shortcuts only. Strokes travel through vanilla use-on-block, with its reach and protection checks. */
public record CarveVoxelPayload(InteractionHand hand, Action action) implements CustomPacketPayload {
    public enum Action { UNDO, SMALLER, LARGER }

    public static final Type<CarveVoxelPayload> TYPE = new Type<>(ChristmasSurvival.id("carve_voxel"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CarveVoxelPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.hand);
                buf.writeEnum(p.action);
            },
            buf -> new CarveVoxelPayload(buf.readEnum(InteractionHand.class), buf.readEnum(Action.class))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RemoveTreeDecorationPayload(BlockPos treePos, String slotId) implements CustomPacketPayload {
    public static final Type<RemoveTreeDecorationPayload> TYPE = new Type<>(ChristmasSurvival.id("remove_tree_decoration"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RemoveTreeDecorationPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.treePos);
                buf.writeUtf(payload.slotId);
            },
            buf -> new RemoveTreeDecorationPayload(buf.readBlockPos(), buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

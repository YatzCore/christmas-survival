package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Client to server: retry linking/unlinking the lights at target (block or draped span) with a typed password. */
public record LinkWithPasswordPayload(BlockPos target, String password, @Nullable UUID spanId) implements CustomPacketPayload {
    public LinkWithPasswordPayload(BlockPos target, String password) {
        this(target, password, null);
    }

    public static final Type<LinkWithPasswordPayload> TYPE = new Type<>(ChristmasSurvival.id("link_with_password"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LinkWithPasswordPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.target);
                buf.writeUtf(p.password, 64);
                buf.writeBoolean(p.spanId != null);
                if (p.spanId != null) buf.writeUUID(p.spanId);
            },
            buf -> new LinkWithPasswordPayload(
                    buf.readBlockPos(),
                    buf.readUtf(64),
                    buf.readBoolean() ? buf.readUUID() : null
            ));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

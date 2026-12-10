package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Server to client: the lights at target (block or draped span) belong to a password-protected controller; ask for it. */
public record LightPasswordPromptPayload(BlockPos target, String groupName, @Nullable UUID spanId) implements CustomPacketPayload {
    public LightPasswordPromptPayload(BlockPos target, String groupName) {
        this(target, groupName, null);
    }

    public static final Type<LightPasswordPromptPayload> TYPE = new Type<>(ChristmasSurvival.id("light_password_prompt"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LightPasswordPromptPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.target);
                buf.writeUtf(p.groupName, 64);
                buf.writeBoolean(p.spanId != null);
                if (p.spanId != null) buf.writeUUID(p.spanId);
            },
            buf -> new LightPasswordPromptPayload(
                    buf.readBlockPos(),
                    buf.readUtf(64),
                    buf.readBoolean() ? buf.readUUID() : null
            ));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

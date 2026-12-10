package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/**
 * Client to server: new settings for a group from the controller screen. newPassword empty = keep,
 * clearPassword = remove the password.
 */
public record UpdateLightGroupPayload(UUID group, CompoundTag settings, String newPassword, boolean clearPassword)
        implements CustomPacketPayload {
    public static final Type<UpdateLightGroupPayload> TYPE = new Type<>(ChristmasSurvival.id("update_light_group"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UpdateLightGroupPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUUID(p.group);
                buf.writeNbt(p.settings);
                buf.writeUtf(p.newPassword, 64);
                buf.writeBoolean(p.clearPassword);
            },
            buf -> new UpdateLightGroupPayload(buf.readUUID(), buf.readNbt(), buf.readUtf(64), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

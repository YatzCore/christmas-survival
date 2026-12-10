package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/** Server to client: garland controller groups (public form, no password hashes). */
public record SyncLightGroupsPayload(List<CompoundTag> groups, boolean replaceAll) implements CustomPacketPayload {
    public static final Type<SyncLightGroupsPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_light_groups"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncLightGroupsPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.replaceAll);
                buf.writeVarInt(p.groups.size());
                for (CompoundTag t : p.groups) buf.writeNbt(t);
            },
            buf -> {
                boolean replace = buf.readBoolean();
                int n = buf.readVarInt();
                List<CompoundTag> list = new ArrayList<>(n);
                for (int i = 0; i < n; i++) list.add(((FriendlyByteBuf) buf).readNbt());
                return new SyncLightGroupsPayload(list, replace);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

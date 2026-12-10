package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.karma.KarmaTier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Karma tiers of online players (by ordinal). {@code full} replaces the client's whole cache (sent on login);
 * otherwise the entries are a delta (a player's tier changed, or a player joined).
 */
public record SyncKarmaTiersPayload(Map<UUID, Byte> tiers, boolean full) implements CustomPacketPayload {
    public static final Type<SyncKarmaTiersPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_karma_tiers"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncKarmaTiersPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.BYTE, 1024), SyncKarmaTiersPayload::tiers,
            ByteBufCodecs.BOOL, SyncKarmaTiersPayload::full,
            SyncKarmaTiersPayload::new
    );

    public Map<UUID, KarmaTier> decoded() {
        KarmaTier[] all = KarmaTier.values();
        Map<UUID, KarmaTier> out = new HashMap<>();
        tiers.forEach((id, b) -> {
            if (b >= 0 && b < all.length) out.put(id, all[b]);
        });
        return out;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

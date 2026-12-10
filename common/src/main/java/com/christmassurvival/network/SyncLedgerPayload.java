package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.karma.DeedEntry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record SyncLedgerPayload(
        int score,
        int daysUntilDelivery,
        int anchorStatus, // 0 = NONE, 1 = STOCKING, 2 = TREE
        List<DeedEntry> entries
) implements CustomPacketPayload {

    public static final Type<SyncLedgerPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_ledger"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncLedgerPayload> STREAM_CODEC = StreamCodec.of(
            SyncLedgerPayload::encode,
            SyncLedgerPayload::decode
    );

    private static void encode(RegistryFriendlyByteBuf buf, SyncLedgerPayload payload) {
        buf.writeVarInt(payload.score);
        buf.writeVarInt(payload.daysUntilDelivery);
        buf.writeByte(payload.anchorStatus);
        buf.writeVarInt(payload.entries.size());
        for (DeedEntry entry : payload.entries) {
            buf.writeUtf(entry.deedId());
            buf.writeVarInt(entry.delta());
            buf.writeVarLong(entry.gameTime());
            buf.writeVarInt(entry.count());
        }
    }

    private static SyncLedgerPayload decode(RegistryFriendlyByteBuf buf) {
        int score = buf.readVarInt();
        int daysUntil = buf.readVarInt();
        int anchorStatus = buf.readByte();
        int size = Math.min(buf.readVarInt(), 64);
        List<DeedEntry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            String id = buf.readUtf();
            int delta = buf.readVarInt();
            long time = buf.readVarLong();
            int count = buf.readVarInt();
            list.add(new DeedEntry(id, delta, time, count));
        }
        return new SyncLedgerPayload(score, daysUntil, anchorStatus, list);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.garland.GarlandSpan;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Server to client: full snapshot, single span upsert, or single span removal for the player's current dimension. */
public record SyncGarlandSpansPayload(Mode mode, List<GarlandSpan> spans, @Nullable UUID removedId) implements CustomPacketPayload {
    public enum Mode { FULL, UPSERT, REMOVE }

    public static final Type<SyncGarlandSpansPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_garland_spans"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncGarlandSpansPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.mode);
                buf.writeVarInt(p.spans.size());
                for (GarlandSpan span : p.spans) span.write(buf);
                buf.writeBoolean(p.removedId != null);
                if (p.removedId != null) buf.writeUUID(p.removedId);
            },
            buf -> {
                Mode mode = buf.readEnum(Mode.class);
                int count = buf.readVarInt();
                List<GarlandSpan> spans = new ArrayList<>(count);
                for (int i = 0; i < count; i++) spans.add(GarlandSpan.read(buf));
                UUID removedId = buf.readBoolean() ? buf.readUUID() : null;
                return new SyncGarlandSpansPayload(mode, spans, removedId);
            }
    );

    public static SyncGarlandSpansPayload full(List<GarlandSpan> spans) {
        return new SyncGarlandSpansPayload(Mode.FULL, spans, null);
    }

    public static SyncGarlandSpansPayload upsert(GarlandSpan span) {
        return new SyncGarlandSpansPayload(Mode.UPSERT, List.of(span), null);
    }

    public static SyncGarlandSpansPayload remove(UUID id) {
        return new SyncGarlandSpansPayload(Mode.REMOVE, List.of(), id);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

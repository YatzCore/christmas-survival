package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.garland.StrandKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Server to client: updates the player's pending first anchor for live catenary preview rendering. */
public record SyncPendingAnchorPayload(boolean present, StrandKind kind, BlockPos pos, Vec3 anchor) implements CustomPacketPayload {
    public static final Type<SyncPendingAnchorPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_pending_anchor"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPendingAnchorPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBoolean(p.present);
                if (p.present) {
                    buf.writeUtf(p.kind.id(), 32);
                    buf.writeBlockPos(p.pos);
                    buf.writeDouble(p.anchor.x);
                    buf.writeDouble(p.anchor.y);
                    buf.writeDouble(p.anchor.z);
                }
            },
            buf -> {
                if (!buf.readBoolean()) return cleared();
                StrandKind kind = StrandKind.byId(buf.readUtf(32));
                BlockPos pos = buf.readBlockPos();
                Vec3 anchor = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
                return new SyncPendingAnchorPayload(true, kind, pos, anchor);
            }
    );

    public static SyncPendingAnchorPayload cleared() {
        return new SyncPendingAnchorPayload(false, StrandKind.GARLAND, BlockPos.ZERO, Vec3.ZERO);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

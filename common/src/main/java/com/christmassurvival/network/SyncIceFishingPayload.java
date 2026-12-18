package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> Client sync for active winter ice fishing state and Trophy Tug-of-War HUD.
 */
public record SyncIceFishingPayload(
        boolean active,
        byte phase,
        float progress,
        float tension,
        boolean surging,
        String speciesId,
        BlockPos holePos,
        int waterDepth,
        String baitId,
        String lureId
) implements CustomPacketPayload {
    public static final byte PHASE_IDLE = 0;
    public static final byte PHASE_WAITING = 1;
    public static final byte PHASE_BITE = 2;
    public static final byte PHASE_TUG = 3;
    // Display-only stages of the server's waiting phase.
    public static final byte PHASE_JIG_READY = 4;
    public static final byte PHASE_DRIFT = 5;
    public static final byte PHASE_APPROACH = 6;
    public static final byte PHASE_RETRIEVED = 7;
    public static final SyncIceFishingPayload RETRIEVED =
            new SyncIceFishingPayload(false, PHASE_RETRIEVED, 0f, 0f, false, "", BlockPos.ZERO, 0, "none", "none");

    public static final SyncIceFishingPayload NONE =
            new SyncIceFishingPayload(false, PHASE_IDLE, 0f, 0f, false, "", BlockPos.ZERO, 0, "none", "none");

    public static final Type<SyncIceFishingPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_ice_fishing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncIceFishingPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncIceFishingPayload decode(RegistryFriendlyByteBuf buf) {
            return new SyncIceFishingPayload(
                    buf.readBoolean(),
                    buf.readByte(),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    buf.readBoolean(),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    BlockPos.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf)
            );
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncIceFishingPayload p) {
            buf.writeBoolean(p.active());
            buf.writeByte(p.phase());
            ByteBufCodecs.FLOAT.encode(buf, p.progress());
            ByteBufCodecs.FLOAT.encode(buf, p.tension());
            buf.writeBoolean(p.surging());
            ByteBufCodecs.STRING_UTF8.encode(buf, p.speciesId());
            BlockPos.STREAM_CODEC.encode(buf, p.holePos());
            ByteBufCodecs.VAR_INT.encode(buf, p.waterDepth());
            ByteBufCodecs.STRING_UTF8.encode(buf, p.baitId());
            ByteBufCodecs.STRING_UTF8.encode(buf, p.lureId());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

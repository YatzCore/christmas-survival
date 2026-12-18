package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C snapshot of the live Frozen Lake Pond Hockey / Curling scoreboard, timer, team rosters, and goal banners.
 */
public record SyncSportsMatchPayload(
        int mode,            // 0 = Hockey, 1 = Curling
        int redScore,
        int blueScore,
        int period,
        int timerTicks,      // >0 timed countdown; 0 = Free Play
        boolean running,
        int faceoffTicks,
        String bannerText,
        int bannerColorArgb,
        int bannerTicks,
        String redRosterCsv,
        String blueRosterCsv,
        int localTeam        // -1 = None, 0 = Red, 1 = Blue
) implements CustomPacketPayload {
    public static final Type<SyncSportsMatchPayload> TYPE =
            new Type<>(ChristmasSurvival.id("sync_sports_match"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSportsMatchPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncSportsMatchPayload decode(RegistryFriendlyByteBuf buf) {
            return new SyncSportsMatchPayload(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readUtf(128),
                    buf.readInt(),
                    buf.readVarInt(),
                    buf.readUtf(256),
                    buf.readUtf(256),
                    buf.readVarInt()
            );
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncSportsMatchPayload p) {
            buf.writeVarInt(p.mode);
            buf.writeVarInt(p.redScore);
            buf.writeVarInt(p.blueScore);
            buf.writeVarInt(p.period);
            buf.writeVarInt(p.timerTicks);
            buf.writeBoolean(p.running);
            buf.writeVarInt(p.faceoffTicks);
            buf.writeUtf(p.bannerText == null ? "" : p.bannerText, 128);
            buf.writeInt(p.bannerColorArgb);
            buf.writeVarInt(p.bannerTicks);
            buf.writeUtf(p.redRosterCsv == null ? "" : p.redRosterCsv, 256);
            buf.writeUtf(p.blueRosterCsv == null ? "" : p.blueRosterCsv, 256);
            buf.writeVarInt(p.localTeam);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

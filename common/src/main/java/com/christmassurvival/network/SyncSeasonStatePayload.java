package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server -> Client sync of Christmas Season status, active winter weather phase,
 * normalized phase progress, global Overworld snow depth, and sleigh flyover state.
 */
public record SyncSeasonStatePayload(
        boolean active,
        boolean snowAndIce,
        boolean auroraAndSleigh,
        String phaseId,
        float phaseProgress,
        float worldSnowDepth,
        boolean forceSleigh,
        String modeId
) implements CustomPacketPayload {
    public static final Type<SyncSeasonStatePayload> TYPE = new Type<>(ChristmasSurvival.id("sync_season"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncSeasonStatePayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SyncSeasonStatePayload decode(RegistryFriendlyByteBuf buf) {
            boolean active = ByteBufCodecs.BOOL.decode(buf);
            boolean snowAndIce = ByteBufCodecs.BOOL.decode(buf);
            boolean auroraAndSleigh = ByteBufCodecs.BOOL.decode(buf);
            String phaseId = ByteBufCodecs.STRING_UTF8.decode(buf);
            float phaseProgress = ByteBufCodecs.FLOAT.decode(buf);
            float worldSnowDepth = ByteBufCodecs.FLOAT.decode(buf);
            boolean forceSleigh = ByteBufCodecs.BOOL.decode(buf);
            String modeId = ByteBufCodecs.STRING_UTF8.decode(buf);
            return new SyncSeasonStatePayload(active, snowAndIce, auroraAndSleigh, phaseId, phaseProgress, worldSnowDepth, forceSleigh, modeId);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, SyncSeasonStatePayload payload) {
            ByteBufCodecs.BOOL.encode(buf, payload.active());
            ByteBufCodecs.BOOL.encode(buf, payload.snowAndIce());
            ByteBufCodecs.BOOL.encode(buf, payload.auroraAndSleigh());
            ByteBufCodecs.STRING_UTF8.encode(buf, payload.phaseId());
            ByteBufCodecs.FLOAT.encode(buf, payload.phaseProgress());
            ByteBufCodecs.FLOAT.encode(buf, payload.worldSnowDepth());
            ByteBufCodecs.BOOL.encode(buf, payload.forceSleigh());
            ByteBufCodecs.STRING_UTF8.encode(buf, payload.modeId());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

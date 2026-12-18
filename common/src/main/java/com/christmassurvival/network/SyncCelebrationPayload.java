package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> Client aurora boost sync during Midnight Chimes & Maslenitsa rituals. */
public record SyncCelebrationPayload(int auroraBoostTicks) implements CustomPacketPayload {
    public static final Type<SyncCelebrationPayload> TYPE = new Type<>(ChristmasSurvival.id("sync_celebration"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncCelebrationPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncCelebrationPayload::auroraBoostTicks,
            SyncCelebrationPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

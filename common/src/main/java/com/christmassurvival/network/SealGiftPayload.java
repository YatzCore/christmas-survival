package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sent from GiftPackingScreen when the player clicks "Wrap & Seal". */
public record SealGiftPayload(String recipient, String note, boolean armAsHazard) implements CustomPacketPayload {
    public static final Type<SealGiftPayload> TYPE = new Type<>(ChristmasSurvival.id("seal_gift"));

    public static final StreamCodec<FriendlyByteBuf, SealGiftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SealGiftPayload::recipient,
            ByteBufCodecs.STRING_UTF8, SealGiftPayload::note,
            ByteBufCodecs.BOOL, SealGiftPayload::armAsHazard,
            SealGiftPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

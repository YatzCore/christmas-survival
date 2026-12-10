package com.christmassurvival.network;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sent from GiftPackingScreen when closing without sealing, preserving draft To:/Note: for in-world capture. */
public record SaveGiftDraftPayload(String recipient, String note) implements CustomPacketPayload {
    public static final Type<SaveGiftDraftPayload> TYPE = new Type<>(ChristmasSurvival.id("save_gift_draft"));

    public static final StreamCodec<FriendlyByteBuf, SaveGiftDraftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SaveGiftDraftPayload::recipient,
            ByteBufCodecs.STRING_UTF8, SaveGiftDraftPayload::note,
            SaveGiftDraftPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

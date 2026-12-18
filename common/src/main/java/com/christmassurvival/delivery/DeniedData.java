package com.christmassurvival.delivery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Red-Stamped Compliance Denial attached to {@link com.christmassurvival.item.DeniedLetterItem}. */
public record DeniedData(String recipientName, String worstDeedId, int penaltyPoints, int karmaScore, int invoiceNumber) {
    public static final Codec<DeniedData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("recipient").forGetter(DeniedData::recipientName),
            Codec.STRING.fieldOf("deed").forGetter(DeniedData::worstDeedId),
            Codec.INT.fieldOf("penalty").forGetter(DeniedData::penaltyPoints),
            Codec.INT.fieldOf("score").forGetter(DeniedData::karmaScore),
            Codec.INT.fieldOf("invoice").forGetter(DeniedData::invoiceNumber)
    ).apply(inst, DeniedData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DeniedData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DeniedData::recipientName,
            ByteBufCodecs.STRING_UTF8, DeniedData::worstDeedId,
            ByteBufCodecs.VAR_INT, DeniedData::penaltyPoints,
            ByteBufCodecs.VAR_INT, DeniedData::karmaScore,
            ByteBufCodecs.VAR_INT, DeniedData::invoiceNumber,
            DeniedData::new
    );
}

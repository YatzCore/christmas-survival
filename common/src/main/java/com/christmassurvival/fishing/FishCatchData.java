package com.christmassurvival.fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Locale;

/**
 * Catch metadata attached to a caught winter fish item and preserved when mounted on a Fish Trophy Plaque.
 */
public record FishCatchData(float weightKg, boolean trophy, String anglerName) {
    public static final Codec<FishCatchData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.FLOAT.fieldOf("weight_kg").forGetter(FishCatchData::weightKg),
            Codec.BOOL.optionalFieldOf("trophy", false).forGetter(FishCatchData::trophy),
            Codec.STRING.optionalFieldOf("angler", "").forGetter(FishCatchData::anglerName)
    ).apply(inst, FishCatchData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FishCatchData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, FishCatchData::weightKg,
            ByteBufCodecs.BOOL, FishCatchData::trophy,
            ByteBufCodecs.STRING_UTF8, FishCatchData::anglerName,
            FishCatchData::new
    );

    public String formattedWeight() {
        return weightKg < 1.0f
                ? String.format(Locale.ROOT, "%.2f kg", weightKg)
                : String.format(Locale.ROOT, "%.1f kg", weightKg);
    }
}

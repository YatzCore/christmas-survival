package com.christmassurvival.fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Locale;

/**
 * Species, catch weight, trophy status, angler name, and cure method preserved when cooking or drying winter fish.
 */
public record CookedFishData(
        String speciesId,
        float weightKg,
        boolean trophy,
        String anglerName,
        boolean cured
) {
    public static final Codec<CookedFishData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.optionalFieldOf("species", "perch").forGetter(CookedFishData::speciesId),
            Codec.FLOAT.fieldOf("weight_kg").forGetter(CookedFishData::weightKg),
            Codec.BOOL.optionalFieldOf("trophy", false).forGetter(CookedFishData::trophy),
            Codec.STRING.optionalFieldOf("angler", "").forGetter(CookedFishData::anglerName),
            Codec.BOOL.optionalFieldOf("cured", false).forGetter(CookedFishData::cured)
    ).apply(inst, CookedFishData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CookedFishData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CookedFishData::speciesId,
            ByteBufCodecs.FLOAT, CookedFishData::weightKg,
            ByteBufCodecs.BOOL, CookedFishData::trophy,
            ByteBufCodecs.STRING_UTF8, CookedFishData::anglerName,
            ByteBufCodecs.BOOL, CookedFishData::cured,
            CookedFishData::new
    );

    public WinterFishSpecies speciesOrDefault() {
        WinterFishSpecies s = WinterFishSpecies.byId(speciesId);
        return s != null ? s : WinterFishSpecies.PERCH;
    }

    public String formattedWeight() {
        return weightKg < 1.0f
                ? String.format(Locale.ROOT, "%.2f kg", weightKg)
                : String.format(Locale.ROOT, "%.1f kg", weightKg);
    }

    public FishFoodRules.Stats stats() {
        return FishFoodRules.compute(weightKg, trophy, cured);
    }
}

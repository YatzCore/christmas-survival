package com.christmassurvival.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** A wild fir: its size, and up to how many young firs may grow around it. */
public record FestiveTreeConfig(TreeStage stage, int companions) implements FeatureConfiguration {
    public static final Codec<FestiveTreeConfig> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    TreeStage.CODEC.fieldOf("stage").forGetter(FestiveTreeConfig::stage),
                    Codec.intRange(0, 4).optionalFieldOf("companions", 0).forGetter(FestiveTreeConfig::companions)
            ).apply(instance, FestiveTreeConfig::new)
    );
}

package com.christmassurvival.registry;

import com.christmassurvival.worldgen.FestiveTreeConfig;
import com.christmassurvival.worldgen.FestiveTreeFeature;

import java.util.function.Supplier;

public final class ModFeatures {
    public static Supplier<FestiveTreeFeature> FESTIVE_TREE;

    private ModFeatures() {}

    public static FestiveTreeFeature createFestiveTreeFeature() {
        return new FestiveTreeFeature(FestiveTreeConfig.CODEC);
    }
}

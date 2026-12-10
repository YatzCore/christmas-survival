package com.christmassurvival;

import com.christmassurvival.config.ModConfig;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ChristmasSurvival {
    public static final String MOD_ID = "christmassurvival";
    public static final Logger LOGGER = LoggerFactory.getLogger("ChristmasSurvival");

    private ChristmasSurvival() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        ModConfig.load();
        LOGGER.info("Christmas Survival initialized — Santa is calibrating his optical scope.");
    }
}

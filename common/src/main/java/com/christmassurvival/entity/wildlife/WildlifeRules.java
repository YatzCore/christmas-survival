package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pure weather, feeding, and spawning rules for Bullfinches and Wooden Bird Feeders.
 */
public final class WildlifeRules {
    public static final int MAX_FEED_LEVEL = 4;
    public static final int FEEDER_ATTRACT_RADIUS = 20;
    public static final int FEEDER_MAX_NEARBY_BIRDS = 2;

    private WildlifeRules() {}

    /** Bullfinches chirp cheerfully during Crisp Winter and After-Blizzard Calm. */
    public static boolean shouldChirp(WinterWeatherPhase phase) {
        return phase == WinterWeatherPhase.CLEAR || phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM;
    }

    /** Bullfinches tuck down under tree canopies or eaves during Heavy Snow and Blizzards. */
    public static boolean shouldShelter(WinterWeatherPhase phase) {
        return phase == WinterWeatherPhase.BLIZZARD || phase == WinterWeatherPhase.HEAVY_SNOW;
    }

    /** Items that can stock a Wooden Bird Feeder or hand-feed/tempt a Bullfinch. */
    public static boolean isBirdFeederFood(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Item item = stack.getItem();
        if (item == Items.WHEAT_SEEDS
                || item == Items.BEETROOT_SEEDS
                || item == Items.MELON_SEEDS
                || item == Items.PUMPKIN_SEEDS
                || item == Items.TORCHFLOWER_SEEDS
                || item == Items.PITCHER_POD
                || item == Items.SWEET_BERRIES
                || item == Items.GLOW_BERRIES
                || item == Items.BREAD) {
            return true;
        }
        return (ModItems.SUGAR_COOKIE != null && item == ModItems.SUGAR_COOKIE.get())
                || (ModItems.PRYANIKI != null && item == ModItems.PRYANIKI.get())
                || (ModItems.DRIED_FRUIT != null && item == ModItems.DRIED_FRUIT.get());
    }

    /** How many feed levels (1..2) one item adds to a Wooden Bird Feeder. */
    public static int feederAddAmount(ItemStack stack) {
        if (!isBirdFeederFood(stack)) return 0;
        Item item = stack.getItem();
        if (item == Items.SWEET_BERRIES
                || item == Items.GLOW_BERRIES
                || item == Items.BREAD
                || (ModItems.SUGAR_COOKIE != null && item == ModItems.SUGAR_COOKIE.get())
                || (ModItems.PRYANIKI != null && item == ModItems.PRYANIKI.get())
                || (ModItems.DRIED_FRUIT != null && item == ModItems.DRIED_FRUIT.get())) {
            return 2;
        }
        return 1;
    }

    /** Stocking an empty feeder in winter awards the FEED_WINTER_BIRDS karma deed. */
    public static boolean shouldAwardFeedDeed(int feedLevelBefore, boolean winterActive) {
        return feedLevelBefore <= 0 && winterActive;
    }

    /** Whether a winter bird feeder can coax a wild bullfinch nearby. */
    public static boolean canFeederCoaxBird(int feedLevel, int nearbyBirds, boolean winterOrCold, WinterWeatherPhase phase) {
        return feedLevel > 0
                && nearbyBirds < FEEDER_MAX_NEARBY_BIRDS
                && winterOrCold
                && !shouldShelter(phase);
    }
}

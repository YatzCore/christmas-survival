package com.christmassurvival.entity;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure catalog of rotating festive trade offers for the Winter Peddler (Коробейник).
 * Draws 2 distinct offers from each of 5 themed mod baskets (10 offers total per peddler),
 * covering decor, wearables & stencils, toys/music, fishing/sports, and winter treats/curios.
 */
public final class WinterPeddlerTrades {

    public record OfferSpec(String itemId, int resultCount, int emeraldCost, int maxUses, int xp) {}

    public static final List<OfferSpec> DECOR_BASKET = List.of(
            new OfferSpec("soviet_glass_ornaments", 1, 4, 6, 4),
            new OfferSpec("christmas_lights", 2, 3, 8, 3),
            new OfferSpec("christmas_wreath", 1, 3, 6, 3),
            new OfferSpec("red_star", 1, 6, 4, 6),
            new OfferSpec("festive_bows", 2, 2, 8, 2),
            new OfferSpec("christmas_baubles", 2, 3, 8, 3),
            new OfferSpec("ice_lantern", 2, 4, 6, 4),
            new OfferSpec("advent_calendar", 1, 7, 3, 6)
    );

    public static final List<OfferSpec> WEARABLES_BASKET = List.of(
            new OfferSpec("sweater_stencil_snowflake", 1, 4, 4, 4),
            new OfferSpec("sweater_stencil_reindeer", 1, 4, 4, 4),
            new OfferSpec("sweater_stencil_christmas_tree", 1, 4, 4, 4),
            new OfferSpec("sweater_stencil_krampus", 1, 5, 4, 5),
            new OfferSpec("sweater_stencil_evil_snowman", 1, 5, 4, 5),
            new OfferSpec("sweater_stencil_creeper", 1, 5, 4, 5),
            new OfferSpec("knit_scarf", 1, 5, 4, 4),
            new OfferSpec("mittens", 1, 5, 4, 4),
            new OfferSpec("cozy_slippers", 1, 5, 4, 4),
            new OfferSpec("fluffy_earmuffs", 1, 5, 4, 4),
            new OfferSpec("snow_goggles", 1, 7, 3, 6),
            new OfferSpec("ugly_sweater", 1, 7, 3, 6),
            new OfferSpec("ushanka", 1, 7, 3, 6),
            new OfferSpec("valenki", 1, 7, 3, 6),
            new OfferSpec("hand_warmer", 1, 6, 4, 5)
    );

    public static final List<OfferSpec> TOYS_MUSIC_BASKET = List.of(
            new OfferSpec("sparkler", 3, 2, 8, 2),
            new OfferSpec("christmas_cracker", 2, 3, 8, 3),
            new OfferSpec("paper_sky_lantern", 3, 3, 8, 3),
            new OfferSpec("winter_almanac", 1, 3, 4, 3),
            new OfferSpec("wishlist_letter", 2, 2, 6, 2),
            new OfferSpec("wind_up_key", 1, 5, 4, 5),
            new OfferSpec("music_roll_sleigh_waltz", 1, 8, 3, 8),
            new OfferSpec("music_roll_winter_bell_carol", 1, 8, 3, 8),
            new OfferSpec("music_roll_snowstorm_lullaby", 1, 8, 3, 8),
            new OfferSpec("music_roll_hearth_polka", 1, 8, 3, 8),
            new OfferSpec("music_roll_midnight_chimes", 1, 8, 3, 8),
            new OfferSpec("music_roll_toy_soldier_march", 1, 8, 3, 8),
            new OfferSpec("music_disc_christmas_survival", 1, 18, 1, 15)
    );

    public static final List<OfferSpec> SPORTS_FISHING_BASKET = List.of(
            new OfferSpec("mormyshka", 2, 3, 6, 3),
            new OfferSpec("blesna", 1, 4, 6, 4),
            new OfferSpec("stukalka", 1, 5, 6, 5),
            new OfferSpec("hockey_puck", 1, 3, 6, 3),
            new OfferSpec("sled_bells", 1, 5, 4, 5),
            new OfferSpec("ledyanka", 1, 4, 4, 4)
    );

    public static final List<OfferSpec> TREATS_CURIOS_BASKET = List.of(
            new OfferSpec("pryaniki", 4, 2, 8, 2),
            new OfferSpec("clementine", 4, 2, 8, 2),
            new OfferSpec("clementine_sapling", 1, 6, 4, 6),
            new OfferSpec("hot_cocoa", 2, 3, 6, 3),
            new OfferSpec("mulled_cider", 2, 3, 6, 3),
            new OfferSpec("plombir", 2, 3, 6, 3),
            new OfferSpec("venik", 2, 3, 6, 3),
            new OfferSpec("oak_venik", 1, 4, 6, 4),
            new OfferSpec("frostlight_shard", 1, 6, 4, 6),
            new OfferSpec("festive_feather", 1, 4, 6, 4),
            new OfferSpec("shed_antler", 1, 7, 4, 6)
    );

    public static final List<List<OfferSpec>> ALL_BASKETS = List.of(
            DECOR_BASKET, WEARABLES_BASKET, TOYS_MUSIC_BASKET, SPORTS_FISHING_BASKET, TREATS_CURIOS_BASKET
    );

    private WinterPeddlerTrades() {}

    /** Populates 10 varied festive trade offers (2 unique draws per themed basket). */
    public static void populateOffers(MerchantOffers offers, RandomSource random) {
        offers.clear();
        for (List<OfferSpec> basket : ALL_BASKETS) {
            List<OfferSpec> shuffled = new ArrayList<>(basket);
            // Fisher-Yates shuffle using Minecraft's RandomSource
            for (int i = shuffled.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                Collections.swap(shuffled, i, j);
            }
            int added = 0;
            for (OfferSpec spec : shuffled) {
                if (added >= 2) break;
                Item item = BuiltInRegistries.ITEM.getOptional(ChristmasSurvival.id(spec.itemId())).orElse(Items.AIR);
                if (item == Items.AIR) continue;
                offers.add(new MerchantOffer(
                        new ItemCost(Items.EMERALD, spec.emeraldCost()),
                        new ItemStack(item, spec.resultCount()),
                        spec.maxUses(),
                        spec.xp(),
                        0.05f
                ));
                added++;
            }
        }
    }

    /** Returns every unique mod item path referenced in all 5 baskets (for unit tests). */
    public static List<String> allItemPaths() {
        List<String> out = new ArrayList<>();
        for (List<OfferSpec> basket : ALL_BASKETS) {
            for (OfferSpec spec : basket) {
                out.add(spec.itemId());
            }
        }
        return out;
    }
}

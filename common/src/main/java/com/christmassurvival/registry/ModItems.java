package com.christmassurvival.registry;

import com.christmassurvival.food.FruitcakeItem;
import com.christmassurvival.food.GingerbreadManItem;
import com.christmassurvival.food.RoastedChestnutItem;
import com.christmassurvival.food.WarmDrinkItem;
import com.christmassurvival.food.WarmPetTreatItem;
import com.christmassurvival.item.CandyCaneItem;
import com.christmassurvival.item.CursedCoalItem;
import com.christmassurvival.item.FestiveSaplingItem;
import com.christmassurvival.item.FrostbloomFertilizerItem;
import com.christmassurvival.item.IcicleSwordItem;
import com.christmassurvival.item.KrampusHornItem;
import com.christmassurvival.item.SantasLedgerItem;
import com.christmassurvival.item.SnowShovelItem;
import com.christmassurvival.item.TreeDecorationItem;
import com.christmassurvival.tree.StarTier;
import com.christmassurvival.tree.TreeDecorationSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;

import java.util.function.Supplier;

public final class ModItems {
    public static Supplier<BlockItem> CHRISTMAS_STOCKING;
    public static Supplier<BlockItem> CHRISTMAS_WREATH;
    public static Supplier<BlockItem> ICICLE;
    public static Supplier<BlockItem> CHRISTMAS_TREE;
    public static Supplier<FestiveSaplingItem> FESTIVE_SAPLING;
    public static Supplier<BlockItem> GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxItem> PAPER_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxItem> WOODEN_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxItem> IRON_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxItem> REINFORCED_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.WrappingPaperItem> RED_WRAPPING_PAPER;
    public static Supplier<com.christmassurvival.gift.WrappingPaperItem> GREEN_WRAPPING_PAPER;
    public static Supplier<com.christmassurvival.gift.WrappingPaperItem> BLUE_WRAPPING_PAPER;
    public static Supplier<com.christmassurvival.gift.WrappingPaperItem> GOLD_WRAPPING_PAPER;

    public static Supplier<CursedCoalItem> CURSED_COAL;
    public static Supplier<SantasLedgerItem> SANTAS_LEDGER;
    public static Supplier<com.christmassurvival.item.WinterAlmanacItem> WINTER_ALMANAC;
    public static Supplier<CandyCaneItem> CANDY_CANE;
    public static Supplier<IcicleSwordItem> ICICLE_SWORD;
    public static Supplier<KrampusHornItem> KRAMPUS_HORN;
    public static Supplier<com.christmassurvival.item.GarlandControllerItem> GARLAND_CONTROLLER;
    public static Supplier<FrostbloomFertilizerItem> FROSTBLOOM_FERTILIZER;

    // 7-part tree decoration items (including 3 size-specific Star tiers!)
    public static Supplier<TreeDecorationItem> CHRISTMAS_BAUBLES;
    public static Supplier<TreeDecorationItem> FESTIVE_ORNAMENTS;
    public static Supplier<TreeDecorationItem> SOVIET_GLASS_ORNAMENTS;
    public static Supplier<TreeDecorationItem> SMALL_STAR;
    public static Supplier<TreeDecorationItem> GOLDEN_STAR;
    public static Supplier<TreeDecorationItem> GRAND_STAR;
    public static Supplier<TreeDecorationItem> RED_STAR;
    public static Supplier<TreeDecorationItem> CHRISTMAS_TINSEL;
    public static Supplier<TreeDecorationItem> CHRISTMAS_GARLAND;
    public static Supplier<TreeDecorationItem> CHRISTMAS_LIGHTS;
    public static Supplier<TreeDecorationItem> FESTIVE_BOWS;

    // 6 tiered winter Snow Shovels (Wood -> Netherite)
    public static Supplier<SnowShovelItem> WOODEN_SNOW_SHOVEL;
    public static Supplier<SnowShovelItem> STONE_SNOW_SHOVEL;
    public static Supplier<SnowShovelItem> IRON_SNOW_SHOVEL;
    public static Supplier<SnowShovelItem> GOLDEN_SNOW_SHOVEL;
    public static Supplier<SnowShovelItem> DIAMOND_SNOW_SHOVEL;
    public static Supplier<SnowShovelItem> NETHERITE_SNOW_SHOVEL;

    public static Supplier<Item> EVIL_SNOWMAN_SPAWN_EGG;
    public static Supplier<Item> KRAMPUS_SPAWN_EGG;
    public static Supplier<Item> DED_MOROZ_SPAWN_EGG;
    public static Supplier<com.christmassurvival.item.PosokhItem> POSOKH;

    // Wildlife & Folklore
    public static Supplier<BlockItem> BIRD_FEEDER;
    public static Supplier<Item> FESTIVE_FEATHER;
    public static Supplier<Item> BULLFINCH_SPAWN_EGG;
    public static Supplier<Item> SHED_ANTLER;
    public static Supplier<Item> REINDEER_SPAWN_EGG;
    public static Supplier<Item> DOMOVOI_SPAWN_EGG;
    public static Supplier<Item> BANNIK_SPAWN_EGG;
    public static Supplier<com.christmassurvival.item.WindUpKeyItem> WIND_UP_KEY;
    public static Supplier<com.christmassurvival.item.NutcrackerItem> NUTCRACKER;
    public static Supplier<Item> NUTCRACKER_SPAWN_EGG;
    public static Supplier<BlockItem> ICE_LANTERN;
    public static Supplier<Item> FROSTLIGHT_SHARD;
    public static Supplier<Item> BLIZZ_WISP_SPAWN_EGG;

    // Festive Foods, Warm Drinks & Treats
    public static Supplier<Item> UNFIRED_CLAY_MUG;
    public static Supplier<Item> CERAMIC_MUG;
    public static Supplier<WarmDrinkItem> HOT_COCOA;
    public static Supplier<Item> MARSHMALLOW;
    public static Supplier<WarmDrinkItem> MARSHMALLOW_COCOA;
    public static Supplier<WarmDrinkItem> MULLED_CIDER;
    public static Supplier<WarmDrinkItem> PEPPERMINT_TEA;
    public static Supplier<WarmDrinkItem> EGGNOG;
    public static Supplier<Item> CHESTNUT;
    public static Supplier<RoastedChestnutItem> ROASTED_CHESTNUTS;
    public static Supplier<WarmPetTreatItem> WARM_PET_TREAT;
    public static Supplier<Item> SUGAR_COOKIE;
    public static Supplier<GingerbreadManItem> GINGERBREAD_MAN;
    public static Supplier<Item> CLEMENTINE;
    public static Supplier<FruitcakeItem> FRUITCAKE;
    public static Supplier<BlockItem> MILK_AND_COOKIES_PLATE;

    // Eastern European Feast, Samovar & Pech
    public static Supplier<com.christmassurvival.food.EasternFoodItem> OLIVIER_SALAD;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> HERRING_UNDER_FUR_COAT;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> KUTIA;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> PRYANIKI;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> COZONAC;
    public static Supplier<com.christmassurvival.food.BanitsaItem> BANITSA;
    public static Supplier<com.christmassurvival.food.SamovarTeaItem> SAMOVAR_TEA;
    public static Supplier<BlockItem> PITKA;
    public static Supplier<BlockItem> SAMOVAR;
    public static Supplier<BlockItem> PECH;
    public static Supplier<BlockItem> KAMENKA;
    public static Supplier<BlockItem> BANYA_BENCH;
    public static Supplier<BlockItem> USHAT;
    public static Supplier<BlockItem> BANYA_DOOR;
    public static Supplier<BlockItem> CHIMNEY;
    public static Supplier<Item> CLAY_POT;
    public static Supplier<com.christmassurvival.food.PechRawItem> RAW_BORSCHT;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> BORSCHT;
    public static Supplier<com.christmassurvival.food.PechRawItem> RAW_KASHA;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> KASHA;
    public static Supplier<com.christmassurvival.food.PechRawItem> RAW_PIROZHKI;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> PIROZHKI;
    public static Supplier<com.christmassurvival.food.PechRawItem> KARAVAI_DOUGH;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> KARAVAI;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> DRIED_FRUIT;
    public static Supplier<com.christmassurvival.food.PechRawItem> RAW_UZVAR;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> UZVAR;
    public static Supplier<com.christmassurvival.food.PechRawItem> BLINY_BATTER;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> BLINY;
    public static Supplier<com.christmassurvival.food.PechRawItem> KULICH_DOUGH;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> KULICH;
    public static Supplier<com.christmassurvival.item.VenikItem> VENIK;
    public static Supplier<com.christmassurvival.item.VenikItem> OAK_VENIK;
    public static Supplier<com.christmassurvival.item.VenikItem> NETTLE_VENIK;
    public static Supplier<BlockItem> GORKA_ICE;
    public static Supplier<BlockItem> GORKA_ICE_SLAB;
    public static Supplier<BlockItem> GORKA_ICE_STAIRS;

    // Winter Ice Fishing gear, fish, and culinary payoffs
    public static Supplier<com.christmassurvival.fishing.IceAugerItem> ICE_AUGER;
    public static Supplier<com.christmassurvival.fishing.IceFishingRodItem> ICE_FISHING_ROD;
    public static Supplier<com.christmassurvival.fishing.TipUpItem> TIP_UP;
    public static Supplier<com.christmassurvival.fishing.FishingLureItem> MORMYSHKA;
    public static Supplier<com.christmassurvival.fishing.FishingLureItem> BLESNA;
    public static Supplier<com.christmassurvival.fishing.FishingLureItem> STUKALKA;
    public static Supplier<BlockItem> ICE_STOOL;
    public static Supplier<com.christmassurvival.fishing.IceTentItem> ICE_FISHING_TENT;
    public static Supplier<BlockItem> FISH_TROPHY_PLAQUE;
    public static Supplier<com.christmassurvival.fishing.WinterFishItem> PERCH;
    public static Supplier<com.christmassurvival.fishing.WinterFishItem> FROST_SMELT;
    public static Supplier<com.christmassurvival.fishing.WinterFishItem> PIKE;
    public static Supplier<com.christmassurvival.fishing.WinterFishItem> BURBOT;
    public static Supplier<com.christmassurvival.fishing.WinterFishItem> STURGEON;
    public static Supplier<com.christmassurvival.fishing.CookedWinterFishItem> SMOKED_WINTER_FISH;
    public static Supplier<com.christmassurvival.fishing.CookedWinterFishItem> DRIED_WINTER_FISH;
    public static Supplier<com.christmassurvival.food.PechRawItem> RAW_UKHA;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> UKHA;
    public static Supplier<Item> BLACK_CAVIAR;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> CAVIAR_BLINY;
    public static Supplier<com.christmassurvival.food.PechRawItem> RAW_FISH_PIE;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> FISH_PIE;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> JELLIED_FISH;
    public static Supplier<Item> RAW_FISH_CUTLETS;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> FISH_CUTLETS;

    // Cozy Building, Winter Craft & Survival Loops
    public static Supplier<com.christmassurvival.item.CarvingChiselItem> ICE_CHISEL;
    public static Supplier<com.christmassurvival.item.CarvingChiselItem> SNOW_CHISEL;
    public static Supplier<com.christmassurvival.item.AuroraBrushItem> AURORA_BRUSH;
    public static Supplier<BlockItem> CARVED_ICE_LANTERN;
    public static Supplier<com.christmassurvival.item.WinterSculptureItem> ICE_SCULPTURE;
    public static Supplier<com.christmassurvival.item.WinterSculptureItem> SNOW_SCULPTURE;
    public static Supplier<BlockItem> CARVED_ICE;
    public static Supplier<BlockItem> CARVED_SNOW;
    public static Supplier<BlockItem> CHOPPING_BLOCK;
    public static Supplier<com.christmassurvival.item.FirewoodItem> SPLIT_FIREWOOD;
    public static Supplier<com.christmassurvival.item.FirewoodItem> SEASONED_FIREWOOD;
    public static Supplier<com.christmassurvival.item.SkiPolesItem> SKI_POLES;
    public static Supplier<Item> FRIENDLY_SNOWMAN_SPAWN_EGG;
    public static Supplier<Item> WINTER_PEDDLER_SPAWN_EGG;
    public static Supplier<BlockItem> CLEMENTINE_SAPLING;
    public static Supplier<BlockItem> CLEMENTINE_LEAVES;
    public static Supplier<BlockItem> ICE_CELLAR_BOX;
    public static Supplier<BlockItem> GREENHOUSE_HEATER;

    // Pillar IV: Rituals, Toys, Ice Sports & Mail
    public static Supplier<BlockItem> BRASS_GRAMOPHONE;
    public static Supplier<com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_SLEIGH_WALTZ;
    public static Supplier<com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_WINTER_BELL_CAROL;
    public static Supplier<com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_SNOWSTORM_LULLABY;
    public static Supplier<com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_HEARTH_POLKA;
    public static Supplier<com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_MIDNIGHT_CHIMES;
    public static Supplier<com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_TOY_SOLDIER_MARCH;
    public static Supplier<Item> MUSIC_DISC_CHRISTMAS_SURVIVAL;

    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.JukeboxSong> CHRISTMAS_SURVIVAL_SONG =
            net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.JUKEBOX_SONG,
                    com.christmassurvival.ChristmasSurvival.id("christmas_survival"));
    public static Supplier<com.christmassurvival.item.SparklerItem> SPARKLER;
    public static Supplier<com.christmassurvival.item.HandWarmerItem> HAND_WARMER;
    public static Supplier<com.christmassurvival.item.ChristmasCrackerItem> CHRISTMAS_CRACKER;
    public static Supplier<com.christmassurvival.item.PaperSkyLanternItem> PAPER_SKY_LANTERN;
    public static Supplier<com.christmassurvival.item.HockeyStickItem> HOCKEY_STICK;
    public static Supplier<com.christmassurvival.item.HockeyPuckItem> HOCKEY_PUCK;
    public static Supplier<BlockItem> HOCKEY_GOAL;
    public static Supplier<BlockItem> CURLING_HOUSE;
    public static Supplier<com.christmassurvival.item.RefereeWhistleItem> REFEREE_WHISTLE;
    public static Supplier<com.christmassurvival.item.RinkScraperItem> RINK_SCRAPER;
    public static Supplier<com.christmassurvival.item.CurlingStoneItem> CURLING_STONE_RED;
    public static Supplier<com.christmassurvival.item.CurlingStoneItem> CURLING_STONE_BLUE;
    public static Supplier<com.christmassurvival.item.WishlistLetterItem> WISHLIST_LETTER;
    public static Supplier<com.christmassurvival.item.DeniedLetterItem> DENIED_LETTER;
    public static Supplier<BlockItem> FESTIVE_MAILBOX;
    public static Supplier<BlockItem> ADVENT_CALENDAR;
    public static Supplier<BlockItem> MASLENITSA_EFFIGY;
    public static Supplier<Item> RAW_KHOLODETS;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> KHOLODETS;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> STROGANINA;
    public static Supplier<Item> PLOMBIR_MIX;
    public static Supplier<com.christmassurvival.food.EasternFoodItem> PLOMBIR;

    private ModItems() {}

    public static CursedCoalItem createCursedCoal() {
        return new CursedCoalItem(new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant());
    }

    public static SantasLedgerItem createSantasLedger() {
        return new SantasLedgerItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    public static com.christmassurvival.item.WinterAlmanacItem createWinterAlmanac() {
        return new com.christmassurvival.item.WinterAlmanacItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static CandyCaneItem createCandyCane() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(4)
                .saturationModifier(0.5f)
                .alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 8, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 4, 0), 0.75f)
                .build();
        return new CandyCaneItem(new Item.Properties().food(food));
    }

    public static com.christmassurvival.item.GarlandControllerItem createGarlandController() {
        return new com.christmassurvival.item.GarlandControllerItem(new Item.Properties().stacksTo(1));
    }

    public static IcicleSwordItem createIcicleSword() {
        return new IcicleSwordItem(new Item.Properties());
    }

    public static KrampusHornItem createKrampusHorn() {
        return new KrampusHornItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    public static FrostbloomFertilizerItem createFrostbloomFertilizer() {
        return new FrostbloomFertilizerItem(new Item.Properties().rarity(Rarity.RARE));
    }

    public static TreeDecorationItem createBaubles() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.BAUBLES, null, () -> ModBlocks.WALL_CHRISTMAS_BAUBLES.get());
    }

    public static TreeDecorationItem createOrnaments() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.ORNAMENTS, null, () -> ModBlocks.WALL_FESTIVE_ORNAMENTS.get());
    }

    public static TreeDecorationItem createSovietOrnaments() {
        return new TreeDecorationItem(new Item.Properties().rarity(Rarity.UNCOMMON), TreeDecorationSlot.ORNAMENTS, null, () -> ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS.get());
    }

    public static TreeDecorationItem createSmallStar() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.STAR, StarTier.SMALL_STAR);
    }

    public static TreeDecorationItem createGoldenStar() {
        return new TreeDecorationItem(new Item.Properties().rarity(Rarity.UNCOMMON), TreeDecorationSlot.STAR, StarTier.GOLDEN_STAR);
    }

    public static TreeDecorationItem createGrandStar() {
        return new TreeDecorationItem(new Item.Properties().rarity(Rarity.RARE), TreeDecorationSlot.STAR, StarTier.GRAND_STAR);
    }

    public static TreeDecorationItem createRedStar() {
        return new TreeDecorationItem(new Item.Properties().rarity(Rarity.UNCOMMON), TreeDecorationSlot.STAR, StarTier.RED_STAR);
    }

    public static TreeDecorationItem createTinsel() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.TINSEL, null, () -> ModBlocks.WALL_CHRISTMAS_TINSEL.get());
    }

    public static TreeDecorationItem createGarland() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.GARLAND, null, () -> ModBlocks.WALL_CHRISTMAS_GARLAND.get());
    }

    public static TreeDecorationItem createLights() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.LIGHTS, null, () -> ModBlocks.WALL_CHRISTMAS_LIGHTS.get());
    }

    public static TreeDecorationItem createBows() {
        return new TreeDecorationItem(new Item.Properties(), TreeDecorationSlot.BOWS, null, () -> ModBlocks.WALL_FESTIVE_BOWS.get());
    }

    public static SnowShovelItem createWoodenSnowShovel() {
        return new SnowShovelItem(Tiers.WOOD, SnowShovelItem.SWATH_WOOD, new Item.Properties());
    }

    public static SnowShovelItem createStoneSnowShovel() {
        return new SnowShovelItem(Tiers.STONE, SnowShovelItem.SWATH_STONE, new Item.Properties());
    }

    public static SnowShovelItem createIronSnowShovel() {
        return new SnowShovelItem(Tiers.IRON, SnowShovelItem.SWATH_IRON, new Item.Properties());
    }

    public static SnowShovelItem createGoldenSnowShovel() {
        return new SnowShovelItem(Tiers.GOLD, SnowShovelItem.SWATH_GOLD, new Item.Properties());
    }

    public static SnowShovelItem createDiamondSnowShovel() {
        return new SnowShovelItem(Tiers.DIAMOND, SnowShovelItem.SWATH_DIAMOND, new Item.Properties());
    }

    public static SnowShovelItem createNetheriteSnowShovel() {
        return new SnowShovelItem(Tiers.NETHERITE, SnowShovelItem.SWATH_NETHERITE, new Item.Properties().fireResistant());
    }

    public static com.christmassurvival.gift.PlayerGiftBoxItem createPlayerGiftBoxItem(com.christmassurvival.gift.PlayerGiftBoxBlock block) {
        Item.Properties props = new Item.Properties().stacksTo(1);
        if (block.getTier().isFireResistant()) {
            props = props.fireResistant().rarity(Rarity.RARE);
        } else if (block.getTier() == com.christmassurvival.gift.GiftBoxTier.IRON) {
            props = props.rarity(Rarity.UNCOMMON);
        }
        return new com.christmassurvival.gift.PlayerGiftBoxItem(block, props);
    }

    public static com.christmassurvival.gift.WrappingPaperItem createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle style) {
        return new com.christmassurvival.gift.WrappingPaperItem(style, new Item.Properties());
    }

    public static Item createUnfiredClayMug() {
        return new Item(new Item.Properties().stacksTo(16));
    }

    public static Item createCeramicMug() {
        return new com.christmassurvival.food.PlaceableVesselItem(new Item.Properties().stacksTo(16),
                com.christmassurvival.food.MugType.EMPTY, net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE,
                "tooltip.christmassurvival.placeable_mug");
    }

    public static WarmDrinkItem createHotCocoa() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(4).saturationModifier(0.5f).alwaysEdible().build();
        return new WarmDrinkItem(new Item.Properties().stacksTo(16).food(food),
                60f, 55f, 100f, false, false, "tooltip.christmassurvival.hot_cocoa");
    }

    public static Item createMarshmallow() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(2).saturationModifier(0.3f).fast().alwaysEdible().build();
        return new Item(new Item.Properties().food(food));
    }

    public static WarmDrinkItem createMarshmallowCocoa() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(6).saturationModifier(0.7f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 6, 0), 1.0f)
                .build();
        return new WarmDrinkItem(new Item.Properties().stacksTo(16).food(food),
                100f, 100f, 100f, false, false, "tooltip.christmassurvival.marshmallow_cocoa");
    }

    public static WarmDrinkItem createMulledCider() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(5).saturationModifier(0.5f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 30, 0), 1.0f)
                .build();
        return new WarmDrinkItem(new Item.Properties().stacksTo(16).food(food),
                50f, 60f, 60f, false, true, "tooltip.christmassurvival.mulled_cider");
    }

    public static WarmDrinkItem createPeppermintTea() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(3).saturationModifier(0.4f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 25, 0), 1.0f)
                .build();
        return new WarmDrinkItem(new Item.Properties().stacksTo(16).food(food),
                45f, 50f, 50f, false, false, "tooltip.christmassurvival.peppermint_tea");
    }

    public static WarmDrinkItem createEggnog() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(5).saturationModifier(0.6f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 5, 0), 1.0f)
                .build();
        return new WarmDrinkItem(new Item.Properties().stacksTo(16).food(food),
                40f, 45f, 40f, true, false, "tooltip.christmassurvival.eggnog");
    }

    public static Item createChestnut() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(1).saturationModifier(0.2f).fast().build();
        return new Item(new Item.Properties().food(food));
    }

    public static RoastedChestnutItem createRoastedChestnuts() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(5).saturationModifier(0.6f).fast().build();
        return new RoastedChestnutItem(new Item.Properties().food(food));
    }

    public static WarmPetTreatItem createWarmPetTreat() {
        return new WarmPetTreatItem(new Item.Properties());
    }

    public static Item createSugarCookie() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(3).saturationModifier(0.4f).fast().build();
        return new Item(new Item.Properties().food(food));
    }

    public static GingerbreadManItem createGingerbreadMan() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(5).saturationModifier(0.6f).build();
        return new GingerbreadManItem(new Item.Properties().food(food));
    }

    public static Item createClementine() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(3).saturationModifier(0.4f).fast().build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 0f, 0f, 0f, "tooltip.christmassurvival.clementine", null);
    }

    public static FruitcakeItem createFruitcake() {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(1).saturationModifier(0.1f).alwaysEdible().build();
        return new FruitcakeItem(new Item.Properties().stacksTo(1).food(food));
    }

    public static com.christmassurvival.food.EasternFoodItem createOlivierSalad() {
        FoodProperties food = new FoodProperties.Builder().nutrition(9).saturationModifier(0.8f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(1).food(food),
                true, 20f, 20f, 10f, "tooltip.christmassurvival.olivier_salad", null)
                .placeable(() -> ModBlocks.PLACED_OLIVIER_SALAD.get(), net.minecraft.sounds.SoundEvents.WOOD_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createHerringUnderFurCoat() {
        FoodProperties food = new FoodProperties.Builder().nutrition(10).saturationModifier(0.85f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(1).food(food),
                true, 20f, 25f, 10f, "tooltip.christmassurvival.herring_under_fur_coat", null)
                .placeable(() -> ModBlocks.PLACED_HERRING_UNDER_FUR_COAT.get(), net.minecraft.sounds.SoundEvents.WOOD_PLACE);
    }

    // ---- Russian stove dishes (they bake only in a pech) ----

    public static Item createClayPot() {
        return new com.christmassurvival.food.PlaceableVesselItem(new Item.Properties().stacksTo(16),
                () -> ModBlocks.PLACED_CLAY_POT.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE,
                "tooltip.christmassurvival.placeable_vessel");
    }

    public static com.christmassurvival.food.PechRawItem createPechRaw(int stack) {
        return new com.christmassurvival.food.PechRawItem(new Item.Properties().stacksTo(stack));
    }

    public static com.christmassurvival.food.EasternFoodItem createBorscht() {
        FoodProperties food = new FoodProperties.Builder().nutrition(10).saturationModifier(0.9f).alwaysEdible().build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 45f, 50f, 10f, "tooltip.christmassurvival.borscht", null).withContainer(() -> CLAY_POT.get())
                .placeable(() -> ModBlocks.PLACED_BORSCHT.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createKasha() {
        FoodProperties food = new FoodProperties.Builder().nutrition(8).saturationModifier(0.85f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 30f, 35f, 0f, "tooltip.christmassurvival.kasha", null).withContainer(() -> CLAY_POT.get())
                .placeable(() -> ModBlocks.PLACED_KASHA.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createPirozhki() {
        FoodProperties food = new FoodProperties.Builder().nutrition(6).saturationModifier(0.65f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 10f, 10f, 0f, "tooltip.christmassurvival.pirozhki", null);
    }

    public static com.christmassurvival.food.EasternFoodItem createKaravai() {
        FoodProperties food = new FoodProperties.Builder().nutrition(12).saturationModifier(0.9f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 8, 0), 1.0f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 15f, 20f, 0f, "tooltip.christmassurvival.karavai", null)
                .placeable(() -> ModBlocks.PLACED_KARAVAI.get(), net.minecraft.sounds.SoundEvents.WOOL_PLACE);
    }

    /** Apples and berries dried in a stove's niche: for uzvar and kulich. */
    public static com.christmassurvival.food.EasternFoodItem createDriedFruit() {
        FoodProperties food = new FoodProperties.Builder().nutrition(2).saturationModifier(0.4f).fast().build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 0f, 0f, 0f, "tooltip.christmassurvival.dried_fruit", null);
    }

    /** Uzvar: dried fruit stewed in a pot. Warms like tea; on Christmas Eve it is the drink of the holy supper. */
    public static com.christmassurvival.food.EasternFoodItem createUzvar() {
        FoodProperties food = new FoodProperties.Builder().nutrition(3).saturationModifier(0.5f).alwaysEdible().build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 40f, 45f, 15f, "tooltip.christmassurvival.uzvar", com.christmassurvival.food.FestiveFood::uzvar)
                .withContainer(() -> CLAY_POT.get()).drink()
                .placeable(() -> ModBlocks.PLACED_UZVAR.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    /** Bliny: thin pancakes, the sun of Maslenitsa week. */
    public static com.christmassurvival.food.EasternFoodItem createBliny() {
        FoodProperties food = new FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 10f, 15f, 0f, "tooltip.christmassurvival.bliny", com.christmassurvival.food.FestiveFood::bliny)
                .placeable(() -> ModBlocks.PLACED_BLINY.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    /** Kulich: the tall Easter bread with dried fruit and a white glaze. */
    public static com.christmassurvival.food.EasternFoodItem createKulich() {
        FoodProperties food = new FoodProperties.Builder().nutrition(12).saturationModifier(1.0f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 10f, 20f, 0f, "tooltip.christmassurvival.kulich", com.christmassurvival.food.FestiveFood::kulich)
                .placeable(() -> ModBlocks.PLACED_KULICH.get(), net.minecraft.sounds.SoundEvents.WOOL_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createKutia() {
        FoodProperties food = new FoodProperties.Builder().nutrition(7).saturationModifier(0.7f).alwaysEdible().build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(1).food(food),
                true, 35f, 40f, 20f, "tooltip.christmassurvival.kutia", sp -> {
            if (com.christmassurvival.season.EasternCalendar.isOrthodoxChristmasEve(
                    com.christmassurvival.season.EasternCalendar.today(sp.getServer()))) {
                com.christmassurvival.karma.KarmaManager.recordDeed(sp, com.christmassurvival.karma.DeedType.CHRISTMAS_EVE_KUTIA);
            }
        }).placeable(() -> ModBlocks.PLACED_KUTIA.get(), net.minecraft.sounds.SoundEvents.WOOD_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createPryaniki() {
        FoodProperties food = new FoodProperties.Builder().nutrition(5).saturationModifier(0.55f).fast().alwaysEdible().build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 10f, 10f, 0f, "tooltip.christmassurvival.pryaniki",
                sp -> com.christmassurvival.food.SamovarTeaBonus.recordPryanikEaten(sp, sp.level().getGameTime()));
    }

    public static com.christmassurvival.food.EasternFoodItem createCozonac() {
        FoodProperties food = new FoodProperties.Builder().nutrition(8).saturationModifier(0.75f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 25f, 30f, 10f, "tooltip.christmassurvival.cozonac", null)
                .placeable(() -> ModBlocks.PLACED_COZONAC.get(), net.minecraft.sounds.SoundEvents.WOOL_PLACE);
    }

    public static com.christmassurvival.food.BanitsaItem createBanitsa() {
        FoodProperties food = new FoodProperties.Builder().nutrition(7).saturationModifier(0.7f).alwaysEdible().build();
        return new com.christmassurvival.food.BanitsaItem(new Item.Properties().food(food));
    }

    public static com.christmassurvival.food.SamovarTeaItem createSamovarTea() {
        FoodProperties food = new FoodProperties.Builder().nutrition(3).saturationModifier(0.4f).alwaysEdible().build();
        return new com.christmassurvival.food.SamovarTeaItem(new Item.Properties().stacksTo(16).food(food));
    }

    public static com.christmassurvival.item.VenikItem createVenik() {
        return new com.christmassurvival.item.VenikItem(new Item.Properties().durability(32), com.christmassurvival.item.VenikItem.Kind.BIRCH);
    }

    public static com.christmassurvival.item.VenikItem createOakVenik() {
        return new com.christmassurvival.item.VenikItem(new Item.Properties().durability(48), com.christmassurvival.item.VenikItem.Kind.OAK);
    }

    public static com.christmassurvival.item.VenikItem createNettleVenik() {
        return new com.christmassurvival.item.VenikItem(new Item.Properties().durability(40), com.christmassurvival.item.VenikItem.Kind.NETTLE);
    }

    public static com.christmassurvival.item.PosokhItem createPosokh() {
        return new com.christmassurvival.item.PosokhItem(new Item.Properties().durability(128).rarity(Rarity.EPIC));
    }

    // ---- Winter Ice Fishing items ----

    public static com.christmassurvival.fishing.IceAugerItem createIceAuger() {
        return new com.christmassurvival.fishing.IceAugerItem(new Item.Properties().durability(192));
    }

    public static com.christmassurvival.fishing.IceFishingRodItem createIceFishingRod() {
        return new com.christmassurvival.fishing.IceFishingRodItem(new Item.Properties().durability(96));
    }

    public static com.christmassurvival.fishing.FishingLureItem createLure(com.christmassurvival.fishing.FishingLure lure) {
        return new com.christmassurvival.fishing.FishingLureItem(lure, new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.fishing.TipUpItem createTipUp() {
        return new com.christmassurvival.fishing.TipUpItem(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.fishing.IceTentItem createIceFishingTent() {
        return new com.christmassurvival.fishing.IceTentItem(new Item.Properties().stacksTo(1));
    }

    public static com.christmassurvival.fishing.WinterFishItem createWinterFish(
            com.christmassurvival.fishing.WinterFishSpecies species, int nutrition, Rarity rarity, String flavorKey) {
        FoodProperties food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.2f).build();
        return new com.christmassurvival.fishing.WinterFishItem(new Item.Properties().stacksTo(16).rarity(rarity).food(food),
                species, flavorKey);
    }

    public static com.christmassurvival.fishing.CookedWinterFishItem createSmokedWinterFish() {
        FoodProperties food = new FoodProperties.Builder().nutrition(8).saturationModifier(0.85f).build();
        return new com.christmassurvival.fishing.CookedWinterFishItem(
                new Item.Properties().stacksTo(16).food(food), false);
    }

    public static com.christmassurvival.fishing.CookedWinterFishItem createDriedWinterFish() {
        FoodProperties food = new FoodProperties.Builder().nutrition(7).saturationModifier(0.75f).fast()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 15, 0), 1.0f).build();
        return new com.christmassurvival.fishing.CookedWinterFishItem(
                new Item.Properties().stacksTo(16).food(food), true);
    }

    public static com.christmassurvival.food.EasternFoodItem createFishPie() {
        FoodProperties food = new FoodProperties.Builder().nutrition(14).saturationModifier(0.90f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 35f, 40f, 10f, "tooltip.christmassurvival.fish_pie", null)
                .placeable(() -> ModBlocks.PLACED_FISH_PIE.get(), net.minecraft.sounds.SoundEvents.WOOL_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createJelliedFish() {
        FoodProperties food = new FoodProperties.Builder().nutrition(10).saturationModifier(0.85f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 90, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 30, 0), 1.0f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                true, 0f, 0f, 0f, "tooltip.christmassurvival.jellied_fish", null)
                .placeable(() -> ModBlocks.PLACED_JELLIED_FISH.get(), net.minecraft.sounds.SoundEvents.WOOD_PLACE);
    }

    public static Item createRawFishCutlets() {
        FoodProperties food = new FoodProperties.Builder().nutrition(2).saturationModifier(0.25f).build();
        return new Item(new Item.Properties().food(food));
    }

    public static com.christmassurvival.food.EasternFoodItem createFishCutlets() {
        FoodProperties food = new FoodProperties.Builder().nutrition(7).saturationModifier(0.85f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().food(food),
                false, 20f, 25f, 5f, "tooltip.christmassurvival.fish_cutlets", null)
                .placeable(() -> ModBlocks.PLACED_FISH_CUTLETS.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createUkha() {
        FoodProperties food = new FoodProperties.Builder().nutrition(11).saturationModifier(0.9f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 6, 0), 1.0f).build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                false, 50f, 55f, 15f, "tooltip.christmassurvival.ukha", null)
                .withContainer(() -> CLAY_POT.get())
                .placeable(() -> ModBlocks.PLACED_UKHA.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    public static Item createBlackCaviar() {
        FoodProperties food = new FoodProperties.Builder().nutrition(4).saturationModifier(0.8f).alwaysEdible().fast().build();
        return new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).food(food));
    }

    public static com.christmassurvival.food.EasternFoodItem createCaviarBliny() {
        FoodProperties food = new FoodProperties.Builder().nutrition(12).saturationModifier(0.95f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 12, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 45, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.LUCK, 20 * 180, 0), 1.0f)
                .build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().rarity(Rarity.RARE).food(food),
                false, 20f, 30f, 10f, "tooltip.christmassurvival.caviar_bliny", com.christmassurvival.food.FestiveFood::bliny)
                .placeable(() -> ModBlocks.PLACED_CAVIAR_BLINY.get(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE);
    }

    public static Item createFestiveFeather() {
        return new Item(new Item.Properties().rarity(Rarity.UNCOMMON));
    }

    public static Item createShedAntler() {
        return new Item(new Item.Properties());
    }

    public static com.christmassurvival.item.WindUpKeyItem createWindUpKey() {
        return new com.christmassurvival.item.WindUpKeyItem(new Item.Properties().stacksTo(1));
    }

    public static com.christmassurvival.item.NutcrackerItem createNutcrackerItem() {
        return new com.christmassurvival.item.NutcrackerItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static Item createFrostlightShard() {
        return new Item(new Item.Properties().rarity(Rarity.UNCOMMON));
    }

    public static com.christmassurvival.item.CarvingChiselItem createIceChisel() {
        return new com.christmassurvival.item.CarvingChiselItem(
                com.christmassurvival.sculpt.SculptingRecipes.Material.ICE,
                new Item.Properties().durability(128));
    }

    public static com.christmassurvival.item.CarvingChiselItem createSnowChisel() {
        return new com.christmassurvival.item.CarvingChiselItem(
                com.christmassurvival.sculpt.SculptingRecipes.Material.SNOW,
                new Item.Properties().durability(128));
    }

    public static com.christmassurvival.item.WinterSculptureItem createIceSculptureItem() {
        return new com.christmassurvival.item.WinterSculptureItem(ModBlocks.ICE_SCULPTURE.get(), true, new Item.Properties());
    }

    public static com.christmassurvival.item.WinterSculptureItem createSnowSculptureItem() {
        return new com.christmassurvival.item.WinterSculptureItem(ModBlocks.SNOW_SCULPTURE.get(), false, new Item.Properties());
    }

    public static com.christmassurvival.item.FirewoodItem createSplitFirewood() {
        return new com.christmassurvival.item.FirewoodItem(false, new Item.Properties());
    }

    public static com.christmassurvival.item.FirewoodItem createSeasonedFirewood() {
        return new com.christmassurvival.item.FirewoodItem(true, new Item.Properties());
    }

    public static com.christmassurvival.item.SkiPolesItem createSkiPoles() {
        return new com.christmassurvival.item.SkiPolesItem(new Item.Properties().durability(160));
    }

    public static Item createRawKholodets() {
        return new Item(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.food.EasternFoodItem createKholodets() {
        FoodProperties food = new FoodProperties.Builder().nutrition(9).saturationModifier(0.85f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 35, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 10, 0), 1.0f)
                .build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                true, 5f, 5f, 0f, "tooltip.christmassurvival.kholodets", null)
                .placeable(() -> ModBlocks.PLACED_KHOLODETS.get(), net.minecraft.sounds.SoundEvents.WOOD_PLACE);
    }

    public static com.christmassurvival.food.EasternFoodItem createStroganina() {
        FoodProperties food = new FoodProperties.Builder().nutrition(8).saturationModifier(0.8f).alwaysEdible()
                .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 25, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 45, 0), 1.0f)
                .build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).food(food),
                true, 0f, 5f, 0f, "tooltip.christmassurvival.stroganina", null)
                .placeable(() -> ModBlocks.PLACED_STROGANINA.get(), net.minecraft.sounds.SoundEvents.GLASS_PLACE);
    }

    public static Item createPlombirMix() {
        return new Item(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.food.EasternFoodItem createPlombir() {
        FoodProperties food = new FoodProperties.Builder().nutrition(6).saturationModifier(0.75f).alwaysEdible().fast()
                .effect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 40, 0), 1.0f)
                .effect(new MobEffectInstance(MobEffects.LUCK, 20 * 60, 0), 1.0f)
                .build();
        return new com.christmassurvival.food.EasternFoodItem(new Item.Properties().stacksTo(16).food(food),
                true, 0f, 0f, 0f, "tooltip.christmassurvival.plombir", null);
    }

    public static Supplier<com.christmassurvival.item.MusicRollItem> musicRoll(com.christmassurvival.music.MusicTrack track) {
        if (track == null) return null;
        return switch (track) {
            case SLEIGH_WALTZ -> MUSIC_ROLL_SLEIGH_WALTZ;
            case WINTER_BELL_CAROL -> MUSIC_ROLL_WINTER_BELL_CAROL;
            case SNOWSTORM_LULLABY -> MUSIC_ROLL_SNOWSTORM_LULLABY;
            case HEARTH_POLKA -> MUSIC_ROLL_HEARTH_POLKA;
            case MIDNIGHT_CHIMES -> MUSIC_ROLL_MIDNIGHT_CHIMES;
            case TOY_SOLDIER_MARCH -> MUSIC_ROLL_TOY_SOLDIER_MARCH;
        };
    }

    public static com.christmassurvival.item.MusicRollItem createMusicRoll(com.christmassurvival.music.MusicTrack track) {
        return new com.christmassurvival.item.MusicRollItem(track, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    public static Item createChristmasSurvivalDisc() {
        return new Item(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.RARE)
                .jukeboxPlayable(CHRISTMAS_SURVIVAL_SONG));
    }

    public static com.christmassurvival.item.SparklerItem createSparkler() {
        return new com.christmassurvival.item.SparklerItem(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.item.HandWarmerItem createHandWarmer() {
        return new com.christmassurvival.item.HandWarmerItem(new Item.Properties().stacksTo(1));
    }

    public static com.christmassurvival.item.ChristmasCrackerItem createChristmasCracker() {
        return new com.christmassurvival.item.ChristmasCrackerItem(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.item.PaperSkyLanternItem createPaperSkyLantern() {
        return new com.christmassurvival.item.PaperSkyLanternItem(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.item.HockeyStickItem createHockeyStick() {
        return new com.christmassurvival.item.HockeyStickItem(new Item.Properties().stacksTo(1));
    }

    public static com.christmassurvival.item.HockeyPuckItem createHockeyPuck() {
        return new com.christmassurvival.item.HockeyPuckItem(new Item.Properties().stacksTo(16));
    }

    public static com.christmassurvival.item.CurlingStoneItem createCurlingStone(int team) {
        return new com.christmassurvival.item.CurlingStoneItem(team, new Item.Properties().stacksTo(4));
    }

    public static com.christmassurvival.item.RefereeWhistleItem createRefereeWhistle() {
        return new com.christmassurvival.item.RefereeWhistleItem(new Item.Properties().stacksTo(1));
    }

    public static com.christmassurvival.item.RinkScraperItem createRinkScraper() {
        return new com.christmassurvival.item.RinkScraperItem(new Item.Properties().stacksTo(1).durability(256));
    }

    public static com.christmassurvival.item.WishlistLetterItem createWishlistLetter() {
        return new com.christmassurvival.item.WishlistLetterItem(new Item.Properties().stacksTo(1));
    }

    public static com.christmassurvival.item.DeniedLetterItem createDeniedLetter() {
        return new com.christmassurvival.item.DeniedLetterItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }
}

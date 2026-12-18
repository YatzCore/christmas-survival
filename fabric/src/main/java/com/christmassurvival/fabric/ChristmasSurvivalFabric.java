package com.christmassurvival.fabric;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.ChristmasStockingBlock;
import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.block.FestiveSaplingBlock;
import com.christmassurvival.block.GiftBoxBlock;
import com.christmassurvival.block.GiftBoxBlockEntity;
import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.SnowloggedBlockEntity;
import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.block.WallLightsBlock;
import com.christmassurvival.block.WallLightsBlockEntity;
import com.christmassurvival.block.WallStrandBlock;
import com.christmassurvival.command.NaughtyCommand;
import com.christmassurvival.delivery.DeliveryManager;
import com.christmassurvival.entity.EvilSnowballEntity;
import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.item.CandyCaneItem;
import com.christmassurvival.item.IcicleSwordItem;
import com.christmassurvival.item.CursedCoalItem;
import com.christmassurvival.item.FestiveSaplingItem;
import com.christmassurvival.item.FrostbloomFertilizerItem;
import com.christmassurvival.item.KrampusHornItem;
import com.christmassurvival.item.SantasLedgerItem;
import com.christmassurvival.item.SnowShovelItem;
import com.christmassurvival.item.TreeDecorationItem;
import com.christmassurvival.network.RemoveTreeDecorationPayload;
import com.christmassurvival.network.ServerPacketHandlers;
import com.christmassurvival.network.SniperGlintPayload;
import com.christmassurvival.network.SyncLedgerPayload;
import com.christmassurvival.network.SyncSeasonStatePayload;
import com.christmassurvival.network.SyncTreeGuiPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModFeatures;
import com.christmassurvival.registry.ModStructures;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.surveillance.SurveillanceTracker;
import com.christmassurvival.worldgen.FestiveTreeFeature;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.GenerationStep;

public class ChristmasSurvivalFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ChristmasSurvival.init();
        registerContent();
        registerWorldgen();
        registerNetworking();
        registerEvents();
    }

    private void registerContent() {
        // Blocks
        ChristmasStockingBlock stocking = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("christmas_stocking"), ModBlocks.createStocking());
        ChristmasTreeBlock tree = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("christmas_tree"), ModBlocks.createChristmasTree());
        ChristmasTreePartBlock treePart = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("christmas_tree_part"), ModBlocks.createChristmasTreePart());
        FestiveSaplingBlock sapling = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("festive_sapling"), ModBlocks.createFestiveSapling());
        GiftBoxBlock giftBox = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("gift_box"), ModBlocks.createGiftBox());
        com.christmassurvival.gift.PlayerGiftBoxBlock paperGiftBox = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("paper_gift_box"), ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.PAPER));
        com.christmassurvival.gift.PlayerGiftBoxBlock woodenGiftBox = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wooden_gift_box"), ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.WOODEN));
        com.christmassurvival.gift.PlayerGiftBoxBlock ironGiftBox = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("iron_gift_box"), ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.IRON));
        com.christmassurvival.gift.PlayerGiftBoxBlock reinforcedGiftBox = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("reinforced_gift_box"), ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.REINFORCED));

        WallDecorBlock wreath = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("christmas_wreath"), ModBlocks.createChristmasWreath());
        WallLightsBlock wallLights = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_christmas_lights"), ModBlocks.createWallLights());
        WallStrandBlock wallGarland = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_christmas_garland"), ModBlocks.createWallGarland());
        WallStrandBlock wallTinsel = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_christmas_tinsel"), ModBlocks.createWallTinsel());
        WallDecorBlock wallBows = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_festive_bows"), ModBlocks.createWallBows());
        WallDecorBlock wallBaubles = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_christmas_baubles"), ModBlocks.createWallBaubles());
        WallDecorBlock wallOrnaments = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_festive_ornaments"), ModBlocks.createWallOrnaments());
        WallDecorBlock wallSovietOrnaments = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("wall_soviet_glass_ornaments"), ModBlocks.createWallSovietOrnaments());
        com.christmassurvival.block.GarlandLightNodeBlock garlandLightNode = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("garland_light_node"), ModBlocks.createGarlandLightNode());

        SnowloggedBlock snowlogged = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("snowlogged_block"), ModBlocks.createSnowloggedBlock());
        ThinIceBlock thinIce = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("thin_ice"), ModBlocks.createThinIce());
        LakeIceBlock lakeIce = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("lake_ice"), ModBlocks.createLakeIce());
        IcicleBlock icicle = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("icicle"), ModBlocks.createIcicle());
        com.christmassurvival.block.MilkAndCookiesPlateBlock milkPlate = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("milk_and_cookies_plate"), ModBlocks.createMilkAndCookiesPlate());
        com.christmassurvival.block.PitkaBlock pitka = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("pitka"), ModBlocks.createPitka());
        com.christmassurvival.block.SamovarBlock samovar = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("samovar"), ModBlocks.createSamovar());
        com.christmassurvival.block.PechBlock pech = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("pech"), ModBlocks.createPech());
        com.christmassurvival.block.KamenkaBlock kamenka = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("kamenka"), ModBlocks.createKamenka());
        com.christmassurvival.block.BanyaBenchBlock banyaBench = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("banya_bench"), ModBlocks.createBanyaBench());
        com.christmassurvival.block.UshatBlock ushat = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("ushat"), ModBlocks.createUshat());
        com.christmassurvival.block.BanyaDoorBlock banyaDoor = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("banya_door"), ModBlocks.createBanyaDoor());
        com.christmassurvival.block.ChimneyBlock chimney = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("chimney"), ModBlocks.createChimney());
        com.christmassurvival.block.ThermometerBlock thermometer = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("thermometer"), ModBlocks.createThermometer());
        ModBlocks.THERMOMETER = () -> thermometer;
        com.christmassurvival.block.GorkaIceBlock gorkaIce = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("gorka_ice"), ModBlocks.createGorkaIce());
        ModBlocks.GORKA_ICE = () -> gorkaIce;
        com.christmassurvival.block.GorkaIceSlabBlock gorkaIceSlab = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("gorka_ice_slab"), ModBlocks.createGorkaIceSlab());
        com.christmassurvival.block.GorkaIceStairsBlock gorkaIceStairs = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("gorka_ice_stairs"), ModBlocks.createGorkaIceStairs());

        com.christmassurvival.block.PlacedLoafBlock placedKaravai = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_karavai"), ModBlocks.createPlacedKaravai());
        com.christmassurvival.block.PlacedLoafBlock placedKulich = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_kulich"), ModBlocks.createPlacedKulich());
        com.christmassurvival.block.PlacedLoafBlock placedCozonac = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_cozonac"), ModBlocks.createPlacedCozonac());
        com.christmassurvival.block.PlacedLoafBlock placedBanitsa = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_banitsa"), ModBlocks.createPlacedBanitsa());
        com.christmassurvival.block.PlacedLoafBlock placedFruitcake = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_fruitcake"), ModBlocks.createPlacedFruitcake());
        com.christmassurvival.block.PlacedBlinyBlock placedBliny = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_bliny"), ModBlocks.createPlacedBliny());
        com.christmassurvival.block.PlacedDishBlock placedOlivierSalad = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_olivier_salad"), ModBlocks.createPlacedOlivierSalad());
        com.christmassurvival.block.PlacedDishBlock placedHerring = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_herring_under_fur_coat"), ModBlocks.createPlacedHerringUnderFurCoat());
        com.christmassurvival.block.PlacedDishBlock placedKutia = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_kutia"), ModBlocks.createPlacedKutia());
        com.christmassurvival.block.PlacedDishBlock placedBorscht = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_borscht"), ModBlocks.createPlacedBorscht());
        com.christmassurvival.block.PlacedDishBlock placedKasha = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_kasha"), ModBlocks.createPlacedKasha());
        com.christmassurvival.block.PlacedDishBlock placedUzvar = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_uzvar"), ModBlocks.createPlacedUzvar());
        com.christmassurvival.block.PlacedClayPotBlock placedClayPot = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_clay_pot"), ModBlocks.createPlacedClayPot());
        com.christmassurvival.block.MugClusterBlock placedMugs = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_mugs"), ModBlocks.createPlacedMugs());
        com.christmassurvival.fishing.IceHoleBlock iceHole = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_hole"), ModBlocks.createIceHole());
        com.christmassurvival.fishing.IceStoolBlock iceStool = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_stool"), ModBlocks.createIceStool());
        com.christmassurvival.fishing.IceTentBlock iceTent = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_tent"), ModBlocks.createIceTent());
        com.christmassurvival.fishing.IceTentPartBlock iceTentPart = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_tent_part"), ModBlocks.createIceTentPart());
        com.christmassurvival.fishing.FishTrophyPlaqueBlock fishTrophyPlaque = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("fish_trophy_plaque"), ModBlocks.createFishTrophyPlaque());
        com.christmassurvival.block.PlacedDishBlock placedUkha = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_ukha"), ModBlocks.createPlacedUkha());
        com.christmassurvival.block.PlacedBlinyBlock placedCaviarBliny = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_caviar_bliny"), ModBlocks.createPlacedCaviarBliny());
        com.christmassurvival.fishing.PlacedCookedFishBlock placedCookedFish = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_cooked_fish"), ModBlocks.createPlacedCookedFish());
        com.christmassurvival.block.PlacedLoafBlock placedFishPie = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_fish_pie"), ModBlocks.createPlacedFishPie());
        com.christmassurvival.block.PlacedDishBlock placedJelliedFish = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_jellied_fish"), ModBlocks.createPlacedJelliedFish());
        com.christmassurvival.block.PlacedBlinyBlock placedFishCutlets = Registry.register(BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_fish_cutlets"), ModBlocks.createPlacedFishCutlets());

        ModBlocks.CHRISTMAS_STOCKING = () -> stocking;
        ModBlocks.CHRISTMAS_TREE = () -> tree;
        ModBlocks.CHRISTMAS_TREE_PART = () -> treePart;
        ModBlocks.FESTIVE_SAPLING = () -> sapling;
        ModBlocks.GIFT_BOX = () -> giftBox;
        ModBlocks.PAPER_GIFT_BOX = () -> paperGiftBox;
        ModBlocks.WOODEN_GIFT_BOX = () -> woodenGiftBox;
        ModBlocks.IRON_GIFT_BOX = () -> ironGiftBox;
        ModBlocks.REINFORCED_GIFT_BOX = () -> reinforcedGiftBox;
        ModBlocks.CHRISTMAS_WREATH = () -> wreath;
        ModBlocks.WALL_CHRISTMAS_LIGHTS = () -> wallLights;
        ModBlocks.WALL_CHRISTMAS_GARLAND = () -> wallGarland;
        ModBlocks.WALL_CHRISTMAS_TINSEL = () -> wallTinsel;
        ModBlocks.WALL_FESTIVE_BOWS = () -> wallBows;
        ModBlocks.WALL_CHRISTMAS_BAUBLES = () -> wallBaubles;
        ModBlocks.WALL_FESTIVE_ORNAMENTS = () -> wallOrnaments;
        ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS = () -> wallSovietOrnaments;
        ModBlocks.GARLAND_LIGHT_NODE = () -> garlandLightNode;
        ModBlocks.SNOWLOGGED_BLOCK = () -> snowlogged;
        ModBlocks.THIN_ICE = () -> thinIce;
        ModBlocks.LAKE_ICE = () -> lakeIce;
        ModBlocks.ICICLE = () -> icicle;
        ModBlocks.MILK_AND_COOKIES_PLATE = () -> milkPlate;
        ModBlocks.PITKA = () -> pitka;
        ModBlocks.SAMOVAR = () -> samovar;
        ModBlocks.PECH = () -> pech;
        ModBlocks.KAMENKA = () -> kamenka;
        ModBlocks.BANYA_BENCH = () -> banyaBench;
        ModBlocks.USHAT = () -> ushat;
        ModBlocks.BANYA_DOOR = () -> banyaDoor;
        ModBlocks.CHIMNEY = () -> chimney;
        var pechRecipeType = Registry.register(BuiltInRegistries.RECIPE_TYPE, ChristmasSurvival.id("pech"),
                com.christmassurvival.registry.ModRecipeTypes.createPechType());
        com.christmassurvival.registry.ModRecipeTypes.PECH = () -> pechRecipeType;
        var pechRecipeSerializer = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ChristmasSurvival.id("pech"),
                com.christmassurvival.registry.ModRecipeTypes.createPechSerializer());
        com.christmassurvival.registry.ModRecipeTypes.PECH_SERIALIZER = () -> pechRecipeSerializer;
        var winterEventTrigger = Registry.register(BuiltInRegistries.TRIGGER_TYPES, ChristmasSurvival.id("winter_event"),
                com.christmassurvival.registry.ModCriteriaTriggers.createWinterEvent());
        com.christmassurvival.registry.ModCriteriaTriggers.WINTER_EVENT = () -> winterEventTrigger;
        net.minecraft.core.particles.SimpleParticleType banyaSteam = Registry.register(BuiltInRegistries.PARTICLE_TYPE, ChristmasSurvival.id("banya_steam"), com.christmassurvival.registry.ModParticles.simple());
        net.minecraft.core.particles.SimpleParticleType venikLeaf = Registry.register(BuiltInRegistries.PARTICLE_TYPE, ChristmasSurvival.id("venik_leaf"), com.christmassurvival.registry.ModParticles.simple());
        com.christmassurvival.registry.ModParticles.BANYA_STEAM = () -> banyaSteam;
        net.minecraft.core.particles.SimpleParticleType banyaSmoke = Registry.register(BuiltInRegistries.PARTICLE_TYPE, ChristmasSurvival.id("banya_smoke"), com.christmassurvival.registry.ModParticles.simple());
        com.christmassurvival.registry.ModParticles.BANYA_SMOKE = () -> banyaSmoke;
        com.christmassurvival.registry.ModParticles.VENIK_LEAF = () -> venikLeaf;
        ModBlocks.GORKA_ICE_SLAB = () -> gorkaIceSlab;
        ModBlocks.GORKA_ICE_STAIRS = () -> gorkaIceStairs;
        ModBlocks.PLACED_KARAVAI = () -> placedKaravai;
        ModBlocks.PLACED_KULICH = () -> placedKulich;
        ModBlocks.PLACED_COZONAC = () -> placedCozonac;
        ModBlocks.PLACED_BANITSA = () -> placedBanitsa;
        ModBlocks.PLACED_FRUITCAKE = () -> placedFruitcake;
        ModBlocks.PLACED_BLINY = () -> placedBliny;
        ModBlocks.PLACED_OLIVIER_SALAD = () -> placedOlivierSalad;
        ModBlocks.PLACED_HERRING_UNDER_FUR_COAT = () -> placedHerring;
        ModBlocks.PLACED_KUTIA = () -> placedKutia;
        ModBlocks.PLACED_BORSCHT = () -> placedBorscht;
        ModBlocks.PLACED_KASHA = () -> placedKasha;
        ModBlocks.PLACED_UZVAR = () -> placedUzvar;
        ModBlocks.PLACED_CLAY_POT = () -> placedClayPot;
        ModBlocks.PLACED_MUGS = () -> placedMugs;
        ModBlocks.ICE_HOLE = () -> iceHole;
        ModBlocks.ICE_STOOL = () -> iceStool;
        ModBlocks.ICE_TENT = () -> iceTent;
        ModBlocks.ICE_TENT_PART = () -> iceTentPart;
        ModBlocks.FISH_TROPHY_PLAQUE = () -> fishTrophyPlaque;
        ModBlocks.PLACED_UKHA = () -> placedUkha;
        ModBlocks.PLACED_CAVIAR_BLINY = () -> placedCaviarBliny;
        ModBlocks.PLACED_COOKED_FISH = () -> placedCookedFish;
        ModBlocks.PLACED_FISH_PIE = () -> placedFishPie;
        ModBlocks.PLACED_JELLIED_FISH = () -> placedJelliedFish;
        ModBlocks.PLACED_FISH_CUTLETS = () -> placedFishCutlets;

        // === Wildlife Blocks ===
        com.christmassurvival.block.BirdFeederBlock birdFeeder = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("bird_feeder"), ModBlocks.createBirdFeeder());
        ModBlocks.BIRD_FEEDER = () -> birdFeeder;
        com.christmassurvival.block.IceLanternBlock iceLantern = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_lantern"), ModBlocks.createIceLantern());
        ModBlocks.ICE_LANTERN = () -> iceLantern;

        // === Cozy Building, Winter Craft & Survival Loops ===
        com.christmassurvival.block.CarvedIceLanternBlock carvedIceLantern = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("carved_ice_lantern"), ModBlocks.createCarvedIceLantern());
        com.christmassurvival.block.WinterSculptureBlock iceSculpture = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_sculpture"), ModBlocks.createIceSculpture());
        com.christmassurvival.block.WinterSculptureBlock snowSculpture = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("snow_sculpture"), ModBlocks.createSnowSculpture());
        com.christmassurvival.block.CarvedVoxelBlock carvedIce = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("carved_ice"), ModBlocks.createCarvedIce());
        com.christmassurvival.block.CarvedVoxelBlock carvedSnow = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("carved_snow"), ModBlocks.createCarvedSnow());
        com.christmassurvival.block.ChoppingBlock choppingBlock = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("chopping_block"), ModBlocks.createChoppingBlock());
        com.christmassurvival.block.FirewoodPileBlock firewoodPile = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("firewood_pile"), ModBlocks.createFirewoodPile());
        com.christmassurvival.block.ClementineSaplingBlock clementineSapling = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("clementine_sapling"), ModBlocks.createClementineSapling());
        com.christmassurvival.block.ClementineLeavesBlock clementineLeaves = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("clementine_leaves"), ModBlocks.createClementineLeaves());
        com.christmassurvival.block.IceCellarBoxBlock iceCellarBox = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_cellar_box"), ModBlocks.createIceCellarBox());
        com.christmassurvival.block.IceCellarPartBlock iceCellarPart = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("ice_cellar_part"), ModBlocks.createIceCellarPart());
        com.christmassurvival.block.GreenhouseHeaterBlock greenhouseHeater = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("greenhouse_heater"), ModBlocks.createGreenhouseHeater());
        com.christmassurvival.block.BrassGramophoneBlock brassGramophone = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("brass_gramophone"), ModBlocks.createBrassGramophone());
        com.christmassurvival.block.HockeyGoalBlock hockeyGoal = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("hockey_goal"), ModBlocks.createHockeyGoal());
        com.christmassurvival.block.CurlingHouseBlock curlingHouse = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("curling_house"), ModBlocks.createCurlingHouse());
        com.christmassurvival.block.FestiveMailboxBlock festiveMailbox = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("festive_mailbox"), ModBlocks.createFestiveMailbox());
        com.christmassurvival.block.AdventCalendarBlock adventCalendar = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("advent_calendar"), ModBlocks.createAdventCalendar());
        com.christmassurvival.block.MaslenitsaEffigyBlock maslenitsaEffigy = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("maslenitsa_effigy"), ModBlocks.createMaslenitsaEffigy());
        com.christmassurvival.block.PlacedDishBlock placedStroganina = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_stroganina"), ModBlocks.createPlacedStroganina());
        com.christmassurvival.block.PlacedDishBlock placedKholodets = Registry.register(
                BuiltInRegistries.BLOCK, ChristmasSurvival.id("placed_kholodets"), ModBlocks.createPlacedKholodets());
        ModBlocks.CARVED_ICE_LANTERN = () -> carvedIceLantern;
        ModBlocks.ICE_SCULPTURE = () -> iceSculpture;
        ModBlocks.SNOW_SCULPTURE = () -> snowSculpture;
        ModBlocks.CARVED_ICE = () -> carvedIce;
        ModBlocks.CARVED_SNOW = () -> carvedSnow;
        ModBlocks.CHOPPING_BLOCK = () -> choppingBlock;
        ModBlocks.FIREWOOD_PILE = () -> firewoodPile;
        ModBlocks.CLEMENTINE_SAPLING = () -> clementineSapling;
        ModBlocks.CLEMENTINE_LEAVES = () -> clementineLeaves;
        ModBlocks.ICE_CELLAR_BOX = () -> iceCellarBox;
        ModBlocks.ICE_CELLAR_PART = () -> iceCellarPart;
        ModBlocks.GREENHOUSE_HEATER = () -> greenhouseHeater;
        ModBlocks.BRASS_GRAMOPHONE = () -> brassGramophone;
        ModBlocks.HOCKEY_GOAL = () -> hockeyGoal;
        ModBlocks.CURLING_HOUSE = () -> curlingHouse;
        ModBlocks.FESTIVE_MAILBOX = () -> festiveMailbox;
        ModBlocks.ADVENT_CALENDAR = () -> adventCalendar;
        ModBlocks.MASLENITSA_EFFIGY = () -> maslenitsaEffigy;
        ModBlocks.PLACED_STROGANINA = () -> placedStroganina;
        ModBlocks.PLACED_KHOLODETS = () -> placedKholodets;

        // Block Entities
        BlockEntityType<GiftBoxBlockEntity> giftBoxBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("gift_box"),
                BlockEntityType.Builder.of(GiftBoxBlockEntity::new, giftBox).build(null)
        );
        BlockEntityType<com.christmassurvival.gift.PlayerGiftBoxBlockEntity> playerGiftBoxBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("player_gift_box"),
                BlockEntityType.Builder.of(com.christmassurvival.gift.PlayerGiftBoxBlockEntity::new,
                        paperGiftBox, woodenGiftBox, ironGiftBox, reinforcedGiftBox).build(null)
        );
        BlockEntityType<ChristmasTreeBlockEntity> treeBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("christmas_tree"),
                BlockEntityType.Builder.of(ChristmasTreeBlockEntity::new, tree).build(null)
        );
        BlockEntityType<WallLightsBlockEntity> wallLightsBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("wall_christmas_lights"),
                BlockEntityType.Builder.of(WallLightsBlockEntity::new, wallLights).build(null)
        );
        BlockEntityType<SnowloggedBlockEntity> snowloggedBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("snowlogged_block"),
                BlockEntityType.Builder.of(SnowloggedBlockEntity::new, snowlogged).build(null)
        );
        BlockEntityType<com.christmassurvival.block.HangingDecorBlockEntity> hangingDecorBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("hanging_decor"),
                BlockEntityType.Builder.of(com.christmassurvival.block.HangingDecorBlockEntity::new,
                        stocking, wreath, wallBows, wallBaubles, wallOrnaments, wallSovietOrnaments).build(null)
        );
        ModBlockEntities.GIFT_BOX = () -> giftBoxBe;
        ModBlockEntities.PLAYER_GIFT_BOX = () -> playerGiftBoxBe;
        BlockEntityType<com.christmassurvival.block.PitkaBlockEntity> pitkaBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("pitka"),
                BlockEntityType.Builder.of(com.christmassurvival.block.PitkaBlockEntity::new, pitka).build(null));
        BlockEntityType<com.christmassurvival.block.SamovarBlockEntity> samovarBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("samovar"),
                BlockEntityType.Builder.of(com.christmassurvival.block.SamovarBlockEntity::new, samovar).build(null));
        BlockEntityType<com.christmassurvival.block.PechBlockEntity> pechBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("pech"),
                BlockEntityType.Builder.of(com.christmassurvival.block.PechBlockEntity::new, pech).build(null));
        BlockEntityType<com.christmassurvival.block.KamenkaBlockEntity> kamenkaBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("kamenka"),
                BlockEntityType.Builder.of(com.christmassurvival.block.KamenkaBlockEntity::new, kamenka).build(null));
        BlockEntityType<com.christmassurvival.block.MugClusterBlockEntity> mugClusterBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("mug_cluster"),
                BlockEntityType.Builder.of(com.christmassurvival.block.MugClusterBlockEntity::new, placedMugs).build(null));
        BlockEntityType<com.christmassurvival.fishing.IceHoleBlockEntity> iceHoleBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("ice_hole"),
                BlockEntityType.Builder.of(com.christmassurvival.fishing.IceHoleBlockEntity::new, iceHole).build(null));
        BlockEntityType<com.christmassurvival.fishing.IceTentBlockEntity> iceTentBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("ice_tent"),
                BlockEntityType.Builder.of(com.christmassurvival.fishing.IceTentBlockEntity::new, iceTent).build(null));
        BlockEntityType<com.christmassurvival.fishing.FishTrophyPlaqueBlockEntity> fishPlaqueBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("fish_trophy_plaque"),
                BlockEntityType.Builder.of(com.christmassurvival.fishing.FishTrophyPlaqueBlockEntity::new, fishTrophyPlaque).build(null));
        BlockEntityType<com.christmassurvival.fishing.PlacedCookedFishBlockEntity> placedCookedFishBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("placed_cooked_fish"),
                BlockEntityType.Builder.of(com.christmassurvival.fishing.PlacedCookedFishBlockEntity::new, placedCookedFish).build(null));
        ModBlockEntities.ICE_HOLE = () -> iceHoleBe;
        ModBlockEntities.ICE_TENT = () -> iceTentBe;
        ModBlockEntities.FISH_TROPHY_PLAQUE = () -> fishPlaqueBe;
        ModBlockEntities.PLACED_COOKED_FISH = () -> placedCookedFishBe;
        BlockEntityType<com.christmassurvival.block.BirdFeederBlockEntity> birdFeederBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("bird_feeder"),
                BlockEntityType.Builder.of(com.christmassurvival.block.BirdFeederBlockEntity::new, birdFeeder).build(null));
        ModBlockEntities.BIRD_FEEDER = () -> birdFeederBe;
        ModBlockEntities.PITKA = () -> pitkaBe;
        ModBlockEntities.SAMOVAR = () -> samovarBe;
        ModBlockEntities.PECH = () -> pechBe;
        BlockEntityType<com.christmassurvival.block.ThermometerBlockEntity> thermometerBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("thermometer"),
                BlockEntityType.Builder.of(com.christmassurvival.block.ThermometerBlockEntity::new, thermometer).build(null));
        ModBlockEntities.THERMOMETER = () -> thermometerBe;
        ModBlockEntities.KAMENKA = () -> kamenkaBe;
        ModBlockEntities.MUG_CLUSTER = () -> mugClusterBe;
        BlockEntityType<com.christmassurvival.block.CarvedVoxelBlockEntity> carvedVoxelBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("carved_voxel"),
                BlockEntityType.Builder.of(com.christmassurvival.block.CarvedVoxelBlockEntity::new, carvedIce, carvedSnow).build(null));
        ModBlockEntities.CARVED_VOXEL = () -> carvedVoxelBe;
        BlockEntityType<com.christmassurvival.block.PresetSculptureBlockEntity> presetSculptureBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("preset_sculpture"),
                BlockEntityType.Builder.of(com.christmassurvival.block.PresetSculptureBlockEntity::new, iceSculpture, snowSculpture).build(null));
        ModBlockEntities.PRESET_SCULPTURE = () -> presetSculptureBe;
        BlockEntityType<com.christmassurvival.block.ChoppingBlockEntity> choppingBlockBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("chopping_block"),
                BlockEntityType.Builder.of(com.christmassurvival.block.ChoppingBlockEntity::new, choppingBlock).build(null));
        ModBlockEntities.CHOPPING_BLOCK = () -> choppingBlockBe;
        BlockEntityType<com.christmassurvival.block.IceCellarBoxBlockEntity> iceCellarBoxBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("ice_cellar_box"),
                BlockEntityType.Builder.of(com.christmassurvival.block.IceCellarBoxBlockEntity::new, iceCellarBox).build(null));
        ModBlockEntities.ICE_CELLAR_BOX = () -> iceCellarBoxBe;
        BlockEntityType<com.christmassurvival.block.IceCellarPartBlockEntity> iceCellarPartBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("ice_cellar_part"),
                BlockEntityType.Builder.of(com.christmassurvival.block.IceCellarPartBlockEntity::new, iceCellarPart).build(null));
        ModBlockEntities.ICE_CELLAR_PART = () -> iceCellarPartBe;
        BlockEntityType<com.christmassurvival.block.GreenhouseHeaterBlockEntity> greenhouseHeaterBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("greenhouse_heater"),
                BlockEntityType.Builder.of(com.christmassurvival.block.GreenhouseHeaterBlockEntity::new, greenhouseHeater).build(null));
        ModBlockEntities.GREENHOUSE_HEATER = () -> greenhouseHeaterBe;
        BlockEntityType<com.christmassurvival.block.BrassGramophoneBlockEntity> brassGramophoneBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("brass_gramophone"),
                BlockEntityType.Builder.of(com.christmassurvival.block.BrassGramophoneBlockEntity::new, brassGramophone).build(null));
        ModBlockEntities.BRASS_GRAMOPHONE = () -> brassGramophoneBe;
        BlockEntityType<com.christmassurvival.block.HockeyGoalBlockEntity> hockeyGoalBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("hockey_goal"),
                BlockEntityType.Builder.of(com.christmassurvival.block.HockeyGoalBlockEntity::new, hockeyGoal).build(null));
        ModBlockEntities.HOCKEY_GOAL = () -> hockeyGoalBe;
        BlockEntityType<com.christmassurvival.block.FestiveMailboxBlockEntity> festiveMailboxBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("festive_mailbox"),
                BlockEntityType.Builder.of(com.christmassurvival.block.FestiveMailboxBlockEntity::new, festiveMailbox).build(null));
        ModBlockEntities.FESTIVE_MAILBOX = () -> festiveMailboxBe;
        BlockEntityType<com.christmassurvival.block.AdventCalendarBlockEntity> adventCalendarBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("advent_calendar"),
                BlockEntityType.Builder.of(com.christmassurvival.block.AdventCalendarBlockEntity::new, adventCalendar).build(null));
        ModBlockEntities.ADVENT_CALENDAR = () -> adventCalendarBe;
        BlockEntityType<com.christmassurvival.block.MaslenitsaEffigyBlockEntity> maslenitsaEffigyBe = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ChristmasSurvival.id("maslenitsa_effigy"),
                BlockEntityType.Builder.of(com.christmassurvival.block.MaslenitsaEffigyBlockEntity::new, maslenitsaEffigy).build(null));
        ModBlockEntities.MASLENITSA_EFFIGY = () -> maslenitsaEffigyBe;

        net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> hardened = Registry.registerForHolder(
                BuiltInRegistries.MOB_EFFECT,
                ChristmasSurvival.id("hardened"),
                new com.christmassurvival.effect.HardenedMobEffect());
        com.christmassurvival.registry.ModEffects.HARDENED = () -> hardened;
        net.minecraft.world.inventory.MenuType<com.christmassurvival.gift.GiftPackingMenu> giftPackingMenu = Registry.register(
                BuiltInRegistries.MENU,
                ChristmasSurvival.id("gift_packing"),
                new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.gift.GiftPackingMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET)
        );
        com.christmassurvival.registry.ModMenus.GIFT_PACKING = () -> giftPackingMenu;
        net.minecraft.world.inventory.MenuType<com.christmassurvival.block.PechMenu> pechMenu = Registry.register(BuiltInRegistries.MENU,
                ChristmasSurvival.id("pech"),
                new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.block.PechMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        com.christmassurvival.registry.ModMenus.PECH = () -> pechMenu;
        net.minecraft.world.inventory.MenuType<com.christmassurvival.fishing.RodTackleMenu> rodTackleMenu = Registry.register(BuiltInRegistries.MENU,
                ChristmasSurvival.id("rod_tackle"),
                new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.fishing.RodTackleMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        com.christmassurvival.registry.ModMenus.ROD_TACKLE = () -> rodTackleMenu;
        net.minecraft.world.inventory.MenuType<com.christmassurvival.sculpt.SculptingMenu> sculptingMenu = Registry.register(BuiltInRegistries.MENU,
                ChristmasSurvival.id("sculpting"),
                new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.sculpt.SculptingMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        com.christmassurvival.registry.ModMenus.SCULPTING = () -> sculptingMenu;
        net.minecraft.world.inventory.MenuType<com.christmassurvival.block.AdventCalendarMenu> adventMenu = Registry.register(BuiltInRegistries.MENU,
                ChristmasSurvival.id("advent_calendar"),
                new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.block.AdventCalendarMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        com.christmassurvival.registry.ModMenus.ADVENT_CALENDAR = () -> adventMenu;
        ModBlockEntities.CHRISTMAS_TREE = () -> treeBe;
        ModBlockEntities.WALL_LIGHTS = () -> wallLightsBe;
        ModBlockEntities.SNOWLOGGED = () -> snowloggedBe;
        ModBlockEntities.HANGING_DECOR = () -> hangingDecorBe;

        // Features
        // === Structures ===
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, ChristmasSurvival.id(ModStructures.ID), ModStructures.TYPE);
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, ChristmasSurvival.id(ModStructures.ID), ModStructures.PIECE);

        FestiveTreeFeature treeFeature = Registry.register(BuiltInRegistries.FEATURE, ChristmasSurvival.id("festive_tree"), ModFeatures.createFestiveTreeFeature());
        ModFeatures.FESTIVE_TREE = () -> treeFeature;

        // Custom Winter Weather & Ambience Sounds
        SoundEvent winterBreeze = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.winter_breeze"), ModSounds.create("ambient.winter_breeze"));
        SoundEvent blizzardHowl = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.blizzard_howl"), ModSounds.create("ambient.blizzard_howl"));
        SoundEvent blizzardIndoor = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.blizzard_indoor"), ModSounds.create("ambient.blizzard_indoor"));
        SoundEvent blizzardGust = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.blizzard_gust"), ModSounds.create("ambient.blizzard_gust"));
        SoundEvent winterCalmChime = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.winter_calm_chime"), ModSounds.create("ambient.winter_calm_chime"));
        ModSounds.WINTER_BREEZE_LOOP = () -> winterBreeze;
        ModSounds.BLIZZARD_HOWL_LOOP = () -> blizzardHowl;
        ModSounds.BLIZZARD_INDOOR_LOOP = () -> blizzardIndoor;
        ModSounds.BLIZZARD_GUST = () -> blizzardGust;
        ModSounds.WINTER_CALM_CHIME = () -> winterCalmChime;
        SoundEvent sleighBells = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.sleigh_bells"), ModSounds.create("ambient.sleigh_bells"));
        SoundEvent santaHoHoHo = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ambient.santa_ho_ho_ho"), ModSounds.create("ambient.santa_ho_ho_ho"));
        ModSounds.SLEIGH_BELLS = () -> sleighBells;
        ModSounds.SANTA_HO_HO_HO = () -> santaHoHoHo;
        SoundEvent mSleighWaltz = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ritual.gramophone.sleigh_waltz"), ModSounds.create("ritual.gramophone.sleigh_waltz"));
        SoundEvent mWinterCarol = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ritual.gramophone.winter_bell_carol"), ModSounds.create("ritual.gramophone.winter_bell_carol"));
        SoundEvent mSnowLullaby = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ritual.gramophone.snowstorm_lullaby"), ModSounds.create("ritual.gramophone.snowstorm_lullaby"));
        SoundEvent mHearthPolka = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ritual.gramophone.hearth_polka"), ModSounds.create("ritual.gramophone.hearth_polka"));
        SoundEvent mMidnightChimes = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ritual.gramophone.midnight_chimes"), ModSounds.create("ritual.gramophone.midnight_chimes"));
        SoundEvent mToySoldier = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("ritual.gramophone.toy_soldier_march"), ModSounds.create("ritual.gramophone.toy_soldier_march"));
        SoundEvent mThemeBg = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("music.christmas_survival_theme"), ModSounds.create("music.christmas_survival_theme"));
        SoundEvent mDiscTheme = Registry.register(BuiltInRegistries.SOUND_EVENT, ChristmasSurvival.id("music_disc.christmas_survival"), ModSounds.create("music_disc.christmas_survival"));
        ModSounds.MUSIC_SLEIGH_WALTZ = () -> mSleighWaltz;
        ModSounds.MUSIC_WINTER_BELL_CAROL = () -> mWinterCarol;
        ModSounds.MUSIC_SNOWSTORM_LULLABY = () -> mSnowLullaby;
        ModSounds.MUSIC_HEARTH_POLKA = () -> mHearthPolka;
        ModSounds.MUSIC_MIDNIGHT_CHIMES = () -> mMidnightChimes;
        ModSounds.MUSIC_TOY_SOLDIER_MARCH = () -> mToySoldier;
        ModSounds.MUSIC_CHRISTMAS_SURVIVAL_THEME = () -> mThemeBg;
        ModSounds.MUSIC_DISC_CHRISTMAS_SURVIVAL = () -> mDiscTheme;

        // Entities
        EntityType<EvilSnowmanEntity> evilSnowman = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("evil_snowman"), ModEntities.evilSnowmanBuilder().build());
        EntityType<EvilSnowballEntity> evilSnowball = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("evil_snowball"), ModEntities.evilSnowballBuilder().build());
        EntityType<KrampusEntity> krampus = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("krampus"), ModEntities.krampusBuilder().build());
        EntityType<com.christmassurvival.entity.ThrownFruitcakeEntity> thrownFruitcake = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("thrown_fruitcake"), ModEntities.thrownFruitcakeBuilder().build());
        EntityType<com.christmassurvival.entity.moroz.DedMorozEntity> dedMoroz = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("ded_moroz"), ModEntities.dedMorozBuilder().build());
        EntityType<com.christmassurvival.entity.moroz.SnegurochkaEntity> snegurochka = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("snegurochka"), ModEntities.snegurochkaBuilder().build());
        EntityType<com.christmassurvival.entity.moroz.MorozTroikaEntity> morozTroika = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("moroz_troika"), ModEntities.morozTroikaBuilder().build());

        ModEntities.EVIL_SNOWMAN = () -> evilSnowman;
        ModEntities.EVIL_SNOWBALL = () -> evilSnowball;
        ModEntities.KRAMPUS = () -> krampus;
        ModEntities.THROWN_FRUITCAKE = () -> thrownFruitcake;
        ModEntities.DED_MOROZ = () -> dedMoroz;
        ModEntities.SNEGUROCHKA = () -> snegurochka;
        EntityType<com.christmassurvival.entity.SeatEntity> seat = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("seat"), ModEntities.seatBuilder().build());
        ModEntities.SEAT = () -> seat;
        ModEntities.MOROZ_TROIKA = () -> morozTroika;

        FabricDefaultAttributeRegistry.register(evilSnowman, EvilSnowmanEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(krampus, KrampusEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(dedMoroz, com.christmassurvival.entity.moroz.DedMorozEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(snegurochka, com.christmassurvival.entity.moroz.SnegurochkaEntity.createAttributes());

        // === Wildlife Entities ===
        EntityType<com.christmassurvival.entity.wildlife.BullfinchEntity> bullfinch = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("bullfinch"), ModEntities.bullfinchBuilder().build());
        ModEntities.BULLFINCH = () -> bullfinch;
        FabricDefaultAttributeRegistry.register(bullfinch, com.christmassurvival.entity.wildlife.BullfinchEntity.createAttributes());
        net.minecraft.world.entity.SpawnPlacements.register(bullfinch,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.christmassurvival.entity.wildlife.BullfinchEntity::checkBullfinchSpawnRules);
        EntityType<com.christmassurvival.entity.wildlife.WildReindeerEntity> reindeer = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("reindeer"), ModEntities.reindeerBuilder().build());
        ModEntities.REINDEER = () -> reindeer;
        FabricDefaultAttributeRegistry.register(reindeer, com.christmassurvival.entity.wildlife.WildReindeerEntity.createAttributes());
        net.minecraft.world.entity.SpawnPlacements.register(reindeer,
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.christmassurvival.entity.wildlife.WildReindeerEntity::checkReindeerSpawnRules);
        EntityType<com.christmassurvival.entity.wildlife.HearthSpiritEntity> domovoi = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("domovoi"), ModEntities.hearthSpiritBuilder().build());
        EntityType<com.christmassurvival.entity.wildlife.HearthSpiritEntity> bannik = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("bannik"), ModEntities.hearthSpiritBuilder().build());
        ModEntities.DOMOVOI = () -> domovoi;
        ModEntities.BANNIK = () -> bannik;
        FabricDefaultAttributeRegistry.register(domovoi, com.christmassurvival.entity.wildlife.HearthSpiritEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(bannik, com.christmassurvival.entity.wildlife.HearthSpiritEntity.createAttributes());
        EntityType<com.christmassurvival.entity.wildlife.NutcrackerEntity> nutcracker = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("nutcracker"), ModEntities.nutcrackerBuilder().build());
        ModEntities.NUTCRACKER = () -> nutcracker;
        FabricDefaultAttributeRegistry.register(nutcracker, com.christmassurvival.entity.wildlife.NutcrackerEntity.createAttributes());
        EntityType<com.christmassurvival.entity.wildlife.BlizzWispEntity> blizzWisp = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("blizz_wisp"), ModEntities.blizzWispBuilder().build());
        ModEntities.BLIZZ_WISP = () -> blizzWisp;
        FabricDefaultAttributeRegistry.register(blizzWisp, com.christmassurvival.entity.wildlife.BlizzWispEntity.createAttributes());
        EntityType<com.christmassurvival.entity.wildlife.FriendlySnowmanEntity> friendlySnowman = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("friendly_snowman"), ModEntities.friendlySnowmanBuilder().build());
        ModEntities.FRIENDLY_SNOWMAN = () -> friendlySnowman;
        FabricDefaultAttributeRegistry.register(friendlySnowman, com.christmassurvival.entity.wildlife.FriendlySnowmanEntity.createAttributes());
        EntityType<com.christmassurvival.entity.WinterPeddlerEntity> winterPeddler = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("winter_peddler"), ModEntities.winterPeddlerBuilder().build());
        ModEntities.WINTER_PEDDLER = () -> winterPeddler;
        FabricDefaultAttributeRegistry.register(winterPeddler, com.christmassurvival.entity.WinterPeddlerEntity.createAttributes());
        EntityType<com.christmassurvival.entity.SkyLanternEntity> skyLantern = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("sky_lantern"), ModEntities.skyLanternBuilder().build());
        EntityType<com.christmassurvival.entity.HockeyPuckEntity> hockeyPuck = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("hockey_puck"), ModEntities.hockeyPuckBuilder().build());
        EntityType<com.christmassurvival.entity.CurlingStoneEntity> curlingStone = Registry.register(
                BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("curling_stone"), ModEntities.curlingStoneBuilder().build());
        ModEntities.SKY_LANTERN = () -> skyLantern;
        ModEntities.HOCKEY_PUCK = () -> hockeyPuck;
        ModEntities.CURLING_STONE = () -> curlingStone;

        // Items
        BlockItem stockingItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_stocking"), new BlockItem(stocking, new Item.Properties()));
        BlockItem wreathItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_wreath"), new BlockItem(wreath, new Item.Properties()));
        BlockItem icicleItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("icicle"), new BlockItem(icicle, new Item.Properties()));
        BlockItem treeItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_tree"), new BlockItem(tree, new Item.Properties()));
        FestiveSaplingItem saplingItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("festive_sapling"), new FestiveSaplingItem(sapling, new Item.Properties()));
        BlockItem giftBoxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("gift_box"), new BlockItem(giftBox, new Item.Properties()));
        com.christmassurvival.gift.PlayerGiftBoxItem paperGiftBoxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("paper_gift_box"), ModItems.createPlayerGiftBoxItem(paperGiftBox));
        com.christmassurvival.gift.PlayerGiftBoxItem woodenGiftBoxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("wooden_gift_box"), ModItems.createPlayerGiftBoxItem(woodenGiftBox));
        com.christmassurvival.gift.PlayerGiftBoxItem ironGiftBoxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("iron_gift_box"), ModItems.createPlayerGiftBoxItem(ironGiftBox));
        com.christmassurvival.gift.PlayerGiftBoxItem reinforcedGiftBoxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("reinforced_gift_box"), ModItems.createPlayerGiftBoxItem(reinforcedGiftBox));
        com.christmassurvival.gift.WrappingPaperItem redWrappingPaper = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("red_wrapping_paper"), ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.RED));
        com.christmassurvival.gift.WrappingPaperItem greenWrappingPaper = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("green_wrapping_paper"), ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.GREEN));
        com.christmassurvival.gift.WrappingPaperItem blueWrappingPaper = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("blue_wrapping_paper"), ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.BLUE));
        com.christmassurvival.gift.WrappingPaperItem goldWrappingPaper = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("gold_wrapping_paper"), ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.GOLD));

        CursedCoalItem cursedCoal = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("cursed_coal"), ModItems.createCursedCoal());
        SantasLedgerItem ledger = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("santas_ledger"), ModItems.createSantasLedger());
        com.christmassurvival.item.WinterAlmanacItem winterAlmanac = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("winter_almanac"), ModItems.createWinterAlmanac());
        CandyCaneItem candyCane = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("candy_cane"), ModItems.createCandyCane());
        KrampusHornItem krampusHorn = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("krampus_horn"), ModItems.createKrampusHorn());
        FrostbloomFertilizerItem fertilizer = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("frostbloom_fertilizer"), ModItems.createFrostbloomFertilizer());

        TreeDecorationItem baubles = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_baubles"), ModItems.createBaubles());
        TreeDecorationItem ornaments = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("festive_ornaments"), ModItems.createOrnaments());
        TreeDecorationItem sovietOrnaments = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("soviet_glass_ornaments"), ModItems.createSovietOrnaments());
        TreeDecorationItem smallStar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("small_star"), ModItems.createSmallStar());
        TreeDecorationItem goldenStar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("golden_star"), ModItems.createGoldenStar());
        TreeDecorationItem grandStar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("grand_star"), ModItems.createGrandStar());
        TreeDecorationItem redStar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("red_star"), ModItems.createRedStar());
        TreeDecorationItem tinsel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_tinsel"), ModItems.createTinsel());
        TreeDecorationItem garland = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_garland"), ModItems.createGarland());
        TreeDecorationItem lights = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_lights"), ModItems.createLights());
        TreeDecorationItem bows = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("festive_bows"), ModItems.createBows());

        SnowShovelItem woodenSnowShovel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("wooden_snow_shovel"), ModItems.createWoodenSnowShovel());
        SnowShovelItem stoneSnowShovel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("stone_snow_shovel"), ModItems.createStoneSnowShovel());
        SnowShovelItem ironSnowShovel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("iron_snow_shovel"), ModItems.createIronSnowShovel());
        SnowShovelItem goldenSnowShovel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("golden_snow_shovel"), ModItems.createGoldenSnowShovel());
        SnowShovelItem diamondSnowShovel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("diamond_snow_shovel"), ModItems.createDiamondSnowShovel());
        SnowShovelItem netheriteSnowShovel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("netherite_snow_shovel"), ModItems.createNetheriteSnowShovel());

        Item evilSnowmanEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("evil_snowman_spawn_egg"), new SpawnEggItem(evilSnowman, 0xDCE8F2, 0xB30000, new Item.Properties()));
        Item krampusEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("krampus_spawn_egg"), new SpawnEggItem(krampus, 0x2B1616, 0x9E1B1B, new Item.Properties()));
        Item dedMorozEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ded_moroz_spawn_egg"), new SpawnEggItem(dedMoroz, 0x1E469C, 0xE6F2FF, new Item.Properties()));
        com.christmassurvival.item.PosokhItem posokh = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("posokh"), ModItems.createPosokh());

        ModItems.CHRISTMAS_STOCKING = () -> stockingItem;
        ModItems.CHRISTMAS_WREATH = () -> wreathItem;
        ModItems.ICICLE = () -> icicleItem;
        ModItems.CHRISTMAS_TREE = () -> treeItem;
        ModItems.FESTIVE_SAPLING = () -> saplingItem;
        ModItems.GIFT_BOX = () -> giftBoxItem;
        ModItems.PAPER_GIFT_BOX = () -> paperGiftBoxItem;
        ModItems.WOODEN_GIFT_BOX = () -> woodenGiftBoxItem;
        ModItems.IRON_GIFT_BOX = () -> ironGiftBoxItem;
        ModItems.REINFORCED_GIFT_BOX = () -> reinforcedGiftBoxItem;
        ModItems.RED_WRAPPING_PAPER = () -> redWrappingPaper;
        ModItems.GREEN_WRAPPING_PAPER = () -> greenWrappingPaper;
        ModItems.BLUE_WRAPPING_PAPER = () -> blueWrappingPaper;
        ModItems.GOLD_WRAPPING_PAPER = () -> goldWrappingPaper;
        ModItems.CURSED_COAL = () -> cursedCoal;
        ModItems.SANTAS_LEDGER = () -> ledger;
        ModItems.WINTER_ALMANAC = () -> winterAlmanac;
        ModItems.CANDY_CANE = () -> candyCane;
        IcicleSwordItem icicleSword = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("icicle_sword"), ModItems.createIcicleSword());
        ModItems.ICICLE_SWORD = () -> icicleSword;
        ModItems.KRAMPUS_HORN = () -> krampusHorn;
        com.christmassurvival.item.GarlandControllerItem garlandController = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("garland_controller"), ModItems.createGarlandController());
        ModItems.GARLAND_CONTROLLER = () -> garlandController;
        ModItems.FROSTBLOOM_FERTILIZER = () -> fertilizer;
        ModItems.CHRISTMAS_BAUBLES = () -> baubles;
        ModItems.FESTIVE_ORNAMENTS = () -> ornaments;
        ModItems.SOVIET_GLASS_ORNAMENTS = () -> sovietOrnaments;
        ModItems.SMALL_STAR = () -> smallStar;
        ModItems.GOLDEN_STAR = () -> goldenStar;
        ModItems.GRAND_STAR = () -> grandStar;
        ModItems.RED_STAR = () -> redStar;
        ModItems.CHRISTMAS_TINSEL = () -> tinsel;
        ModItems.CHRISTMAS_GARLAND = () -> garland;
        ModItems.CHRISTMAS_LIGHTS = () -> lights;
        ModItems.FESTIVE_BOWS = () -> bows;
        ModItems.WOODEN_SNOW_SHOVEL = () -> woodenSnowShovel;
        ModItems.STONE_SNOW_SHOVEL = () -> stoneSnowShovel;
        ModItems.IRON_SNOW_SHOVEL = () -> ironSnowShovel;
        ModItems.GOLDEN_SNOW_SHOVEL = () -> goldenSnowShovel;
        ModItems.DIAMOND_SNOW_SHOVEL = () -> diamondSnowShovel;
        ModItems.NETHERITE_SNOW_SHOVEL = () -> netheriteSnowShovel;
        ModItems.EVIL_SNOWMAN_SPAWN_EGG = () -> evilSnowmanEgg;
        ModItems.KRAMPUS_SPAWN_EGG = () -> krampusEgg;
        ModItems.DED_MOROZ_SPAWN_EGG = () -> dedMorozEgg;
        ModItems.POSOKH = () -> posokh;

        // === Wildlife Items ===
        BlockItem birdFeederItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("bird_feeder"),
                new BlockItem(birdFeeder, new Item.Properties()));
        Item festiveFeather = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("festive_feather"),
                ModItems.createFestiveFeather());
        Item bullfinchEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("bullfinch_spawn_egg"),
                new SpawnEggItem(bullfinch, 0xC8342A, 0x4A5260, new Item.Properties()));
        ModItems.BIRD_FEEDER = () -> birdFeederItem;
        ModItems.FESTIVE_FEATHER = () -> festiveFeather;
        ModItems.BULLFINCH_SPAWN_EGG = () -> bullfinchEgg;
        Item shedAntler = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("shed_antler"),
                ModItems.createShedAntler());
        Item reindeerEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("reindeer_spawn_egg"),
                new SpawnEggItem(reindeer, 0x6D4A32, 0xDCD5CC, new Item.Properties()));
        ModItems.SHED_ANTLER = () -> shedAntler;
        ModItems.REINDEER_SPAWN_EGG = () -> reindeerEgg;
        Item domovoiEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("domovoi_spawn_egg"),
                new SpawnEggItem(domovoi, 0x8F4E2E, 0xE6C999, new Item.Properties()));
        Item bannikEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("bannik_spawn_egg"),
                new SpawnEggItem(bannik, 0x5E8C4A, 0xDCE8EE, new Item.Properties()));
        ModItems.DOMOVOI_SPAWN_EGG = () -> domovoiEgg;
        ModItems.BANNIK_SPAWN_EGG = () -> bannikEgg;
        com.christmassurvival.item.WindUpKeyItem windUpKey = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("wind_up_key"),
                ModItems.createWindUpKey());
        com.christmassurvival.item.NutcrackerItem nutcrackerItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("nutcracker"),
                ModItems.createNutcrackerItem());
        Item nutcrackerEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("nutcracker_spawn_egg"),
                new SpawnEggItem(nutcracker, 0xA61E24, 0xE5C158, new Item.Properties()));
        ModItems.WIND_UP_KEY = () -> windUpKey;
        ModItems.NUTCRACKER = () -> nutcrackerItem;
        ModItems.NUTCRACKER_SPAWN_EGG = () -> nutcrackerEgg;
        BlockItem iceLanternItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_lantern"),
                new BlockItem(iceLantern, new Item.Properties()));
        Item frostlightShard = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("frostlight_shard"),
                ModItems.createFrostlightShard());
        Item blizzWispEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("blizz_wisp_spawn_egg"),
                new SpawnEggItem(blizzWisp, 0x3D8AD4, 0xDDF4FF, new Item.Properties()));
        ModItems.ICE_LANTERN = () -> iceLanternItem;
        ModItems.FROSTLIGHT_SHARD = () -> frostlightShard;
        ModItems.BLIZZ_WISP_SPAWN_EGG = () -> blizzWispEgg;

        Item unfiredClayMug = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("unfired_clay_mug"), ModItems.createUnfiredClayMug());
        Item ceramicMug = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ceramic_mug"), ModItems.createCeramicMug());
        com.christmassurvival.food.WarmDrinkItem hotCocoa = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("hot_cocoa"), ModItems.createHotCocoa());
        Item marshmallow = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("marshmallow"), ModItems.createMarshmallow());
        com.christmassurvival.food.WarmDrinkItem marshmallowCocoa = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("marshmallow_cocoa"), ModItems.createMarshmallowCocoa());
        com.christmassurvival.food.WarmDrinkItem mulledCider = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("mulled_cider"), ModItems.createMulledCider());
        com.christmassurvival.food.WarmDrinkItem peppermintTea = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("peppermint_tea"), ModItems.createPeppermintTea());
        com.christmassurvival.food.WarmDrinkItem eggnog = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("eggnog"), ModItems.createEggnog());
        Item chestnut = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("chestnut"), ModItems.createChestnut());
        com.christmassurvival.food.RoastedChestnutItem roastedChestnuts = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("roasted_chestnuts"), ModItems.createRoastedChestnuts());
        com.christmassurvival.food.WarmPetTreatItem warmPetTreat = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("warm_pet_treat"), ModItems.createWarmPetTreat());
        Item sugarCookie = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("sugar_cookie"), ModItems.createSugarCookie());
        com.christmassurvival.food.GingerbreadManItem gingerbreadMan = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("gingerbread_man"), ModItems.createGingerbreadMan());
        Item clementine = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("clementine"), ModItems.createClementine());
        com.christmassurvival.food.FruitcakeItem fruitcake = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("fruitcake"), ModItems.createFruitcake());
        BlockItem milkPlateItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("milk_and_cookies_plate"), new BlockItem(milkPlate, new Item.Properties()));
        com.christmassurvival.food.EasternFoodItem olivierSalad = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("olivier_salad"), ModItems.createOlivierSalad());
        com.christmassurvival.food.EasternFoodItem herringUnderFurCoat = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("herring_under_fur_coat"), ModItems.createHerringUnderFurCoat());
        com.christmassurvival.food.EasternFoodItem kutia = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("kutia"), ModItems.createKutia());
        com.christmassurvival.food.EasternFoodItem pryaniki = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("pryaniki"), ModItems.createPryaniki());
        com.christmassurvival.food.EasternFoodItem cozonac = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("cozonac"), ModItems.createCozonac());
        com.christmassurvival.food.BanitsaItem banitsa = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("banitsa"), ModItems.createBanitsa());
        com.christmassurvival.food.SamovarTeaItem samovarTea = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("samovar_tea"), ModItems.createSamovarTea());
        BlockItem pitkaItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("pitka"), new BlockItem(pitka, new Item.Properties()));
        BlockItem samovarItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("samovar"), new BlockItem(samovar, new Item.Properties()));
        BlockItem pechItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("pech"), new BlockItem(pech, new Item.Properties()));
        BlockItem kamenkaItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("kamenka"), new BlockItem(kamenka, new Item.Properties()));
        BlockItem banyaBenchItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("banya_bench"), new BlockItem(banyaBench, new Item.Properties()));
        BlockItem ushatItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ushat"), new BlockItem(ushat, new Item.Properties()));
        BlockItem banyaDoorItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("banya_door"),
                new net.minecraft.world.item.DoubleHighBlockItem(banyaDoor, new Item.Properties()));
        BlockItem chimneyItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("chimney"), new BlockItem(chimney, new Item.Properties()));
        Item clayPot = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("clay_pot"), ModItems.createClayPot());
        com.christmassurvival.food.PechRawItem rawBorscht = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_borscht"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem borscht = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("borscht"), ModItems.createBorscht());
        com.christmassurvival.food.PechRawItem rawKasha = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_kasha"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem kasha = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("kasha"), ModItems.createKasha());
        com.christmassurvival.food.PechRawItem rawPirozhki = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_pirozhki"), ModItems.createPechRaw(64));
        com.christmassurvival.food.EasternFoodItem pirozhki = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("pirozhki"), ModItems.createPirozhki());
        com.christmassurvival.food.PechRawItem karavaiDough = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("karavai_dough"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem karavai = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("karavai"), ModItems.createKaravai());
        com.christmassurvival.food.EasternFoodItem driedFruit = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("dried_fruit"), ModItems.createDriedFruit());
        com.christmassurvival.food.PechRawItem rawUzvar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_uzvar"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem uzvar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("uzvar"), ModItems.createUzvar());
        com.christmassurvival.food.PechRawItem blinyBatter = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("bliny_batter"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem bliny = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("bliny"), ModItems.createBliny());
        com.christmassurvival.food.PechRawItem kulichDough = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("kulich_dough"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem kulich = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("kulich"), ModItems.createKulich());
        com.christmassurvival.item.VenikItem venik = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("venik"), ModItems.createVenik());
        com.christmassurvival.item.VenikItem oakVenik = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("oak_venik"), ModItems.createOakVenik());
        com.christmassurvival.item.VenikItem nettleVenik = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("nettle_venik"), ModItems.createNettleVenik());
        BlockItem gorkaIceItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("gorka_ice"), new BlockItem(gorkaIce, new Item.Properties()));
        BlockItem gorkaIceSlabItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("gorka_ice_slab"), new BlockItem(gorkaIceSlab, new Item.Properties()));
        BlockItem gorkaIceStairsItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("gorka_ice_stairs"), new BlockItem(gorkaIceStairs, new Item.Properties()));
        com.christmassurvival.fishing.IceAugerItem iceAuger = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_auger"), ModItems.createIceAuger());
        com.christmassurvival.fishing.IceFishingRodItem iceFishingRod = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_fishing_rod"), ModItems.createIceFishingRod());
        com.christmassurvival.fishing.TipUpItem tipUp = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("tip_up"), ModItems.createTipUp());
        com.christmassurvival.fishing.FishingLureItem mormyshka = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("mormyshka"), ModItems.createLure(com.christmassurvival.fishing.FishingLure.MORMYSHKA));
        com.christmassurvival.fishing.FishingLureItem blesna = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("blesna"), ModItems.createLure(com.christmassurvival.fishing.FishingLure.BLESNA));
        com.christmassurvival.fishing.FishingLureItem stukalka = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("stukalka"), ModItems.createLure(com.christmassurvival.fishing.FishingLure.STUKALKA));
        BlockItem iceStoolItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_stool"), new BlockItem(iceStool, new Item.Properties()));
        com.christmassurvival.fishing.IceTentItem iceFishingTent = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_fishing_tent"), ModItems.createIceFishingTent());
        BlockItem fishTrophyPlaqueItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("fish_trophy_plaque"), new BlockItem(fishTrophyPlaque, new Item.Properties()));
        com.christmassurvival.fishing.WinterFishItem perch = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("perch"),
                ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.PERCH, 2, net.minecraft.world.item.Rarity.COMMON, "tooltip.christmassurvival.perch"));
        com.christmassurvival.fishing.WinterFishItem frostSmelt = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("frost_smelt"),
                ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.FROST_SMELT, 1, net.minecraft.world.item.Rarity.COMMON, "tooltip.christmassurvival.frost_smelt"));
        com.christmassurvival.fishing.WinterFishItem pike = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("pike"),
                ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.PIKE, 3, net.minecraft.world.item.Rarity.UNCOMMON, "tooltip.christmassurvival.pike"));
        com.christmassurvival.fishing.WinterFishItem burbot = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("burbot"),
                ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.BURBOT, 3, net.minecraft.world.item.Rarity.UNCOMMON, "tooltip.christmassurvival.burbot"));
        com.christmassurvival.fishing.WinterFishItem sturgeon = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("sturgeon"),
                ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.STURGEON, 4, net.minecraft.world.item.Rarity.RARE, "tooltip.christmassurvival.sturgeon"));
        com.christmassurvival.fishing.CookedWinterFishItem smokedWinterFish = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("smoked_winter_fish"), ModItems.createSmokedWinterFish());
        com.christmassurvival.fishing.CookedWinterFishItem driedWinterFish = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("dried_winter_fish"), ModItems.createDriedWinterFish());
        com.christmassurvival.food.PechRawItem rawUkha = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_ukha"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem ukha = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ukha"), ModItems.createUkha());
        Item blackCaviar = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("black_caviar"), ModItems.createBlackCaviar());
        com.christmassurvival.food.EasternFoodItem caviarBliny = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("caviar_bliny"), ModItems.createCaviarBliny());
        com.christmassurvival.food.PechRawItem rawFishPie = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_fish_pie"), ModItems.createPechRaw(16));
        com.christmassurvival.food.EasternFoodItem fishPie = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("fish_pie"), ModItems.createFishPie());
        com.christmassurvival.food.EasternFoodItem jelliedFish = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("jellied_fish"), ModItems.createJelliedFish());
        Item rawFishCutlets = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_fish_cutlets"), ModItems.createRawFishCutlets());
        com.christmassurvival.food.EasternFoodItem fishCutlets = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("fish_cutlets"), ModItems.createFishCutlets());

        ModItems.UNFIRED_CLAY_MUG = () -> unfiredClayMug;
        ModItems.CERAMIC_MUG = () -> ceramicMug;
        ModItems.HOT_COCOA = () -> hotCocoa;
        ModItems.MARSHMALLOW = () -> marshmallow;
        ModItems.MARSHMALLOW_COCOA = () -> marshmallowCocoa;
        ModItems.MULLED_CIDER = () -> mulledCider;
        ModItems.PEPPERMINT_TEA = () -> peppermintTea;
        ModItems.EGGNOG = () -> eggnog;
        ModItems.CHESTNUT = () -> chestnut;
        ModItems.ROASTED_CHESTNUTS = () -> roastedChestnuts;
        ModItems.WARM_PET_TREAT = () -> warmPetTreat;
        ModItems.SUGAR_COOKIE = () -> sugarCookie;
        ModItems.GINGERBREAD_MAN = () -> gingerbreadMan;
        ModItems.CLEMENTINE = () -> clementine;
        ModItems.FRUITCAKE = () -> fruitcake;
        ModItems.MILK_AND_COOKIES_PLATE = () -> milkPlateItem;
        ModItems.OLIVIER_SALAD = () -> olivierSalad;
        ModItems.HERRING_UNDER_FUR_COAT = () -> herringUnderFurCoat;
        ModItems.KUTIA = () -> kutia;
        ModItems.PRYANIKI = () -> pryaniki;
        ModItems.COZONAC = () -> cozonac;
        ModItems.BANITSA = () -> banitsa;
        ModItems.SAMOVAR_TEA = () -> samovarTea;
        ModItems.PITKA = () -> pitkaItem;
        ModItems.SAMOVAR = () -> samovarItem;
        ModItems.PECH = () -> pechItem;
        ModItems.KAMENKA = () -> kamenkaItem;
        ModItems.BANYA_BENCH = () -> banyaBenchItem;
        ModItems.USHAT = () -> ushatItem;
        ModItems.BANYA_DOOR = () -> banyaDoorItem;
        ModItems.CHIMNEY = () -> chimneyItem;
        ModItems.CLAY_POT = () -> clayPot;
        ModItems.RAW_BORSCHT = () -> rawBorscht;
        ModItems.BORSCHT = () -> borscht;
        ModItems.RAW_KASHA = () -> rawKasha;
        ModItems.KASHA = () -> kasha;
        ModItems.RAW_PIROZHKI = () -> rawPirozhki;
        ModItems.PIROZHKI = () -> pirozhki;
        ModItems.KARAVAI_DOUGH = () -> karavaiDough;
        ModItems.KARAVAI = () -> karavai;
        ModItems.DRIED_FRUIT = () -> driedFruit;
        ModItems.RAW_UZVAR = () -> rawUzvar;
        ModItems.UZVAR = () -> uzvar;
        ModItems.BLINY_BATTER = () -> blinyBatter;
        ModItems.BLINY = () -> bliny;
        ModItems.KULICH_DOUGH = () -> kulichDough;
        ModItems.KULICH = () -> kulich;
        ModItems.VENIK = () -> venik;
        ModItems.OAK_VENIK = () -> oakVenik;
        ModItems.NETTLE_VENIK = () -> nettleVenik;
        ModItems.GORKA_ICE = () -> gorkaIceItem;
        ModItems.GORKA_ICE_SLAB = () -> gorkaIceSlabItem;
        ModItems.GORKA_ICE_STAIRS = () -> gorkaIceStairsItem;
        ModItems.ICE_AUGER = () -> iceAuger;
        ModItems.ICE_FISHING_ROD = () -> iceFishingRod;
        ModItems.TIP_UP = () -> tipUp;
        ModItems.MORMYSHKA = () -> mormyshka;
        ModItems.BLESNA = () -> blesna;
        ModItems.STUKALKA = () -> stukalka;
        ModItems.ICE_STOOL = () -> iceStoolItem;
        ModItems.ICE_FISHING_TENT = () -> iceFishingTent;
        ModItems.FISH_TROPHY_PLAQUE = () -> fishTrophyPlaqueItem;
        ModItems.PERCH = () -> perch;
        ModItems.FROST_SMELT = () -> frostSmelt;
        ModItems.PIKE = () -> pike;
        ModItems.BURBOT = () -> burbot;
        ModItems.STURGEON = () -> sturgeon;
        ModItems.SMOKED_WINTER_FISH = () -> smokedWinterFish;
        ModItems.DRIED_WINTER_FISH = () -> driedWinterFish;
        ModItems.RAW_UKHA = () -> rawUkha;
        ModItems.UKHA = () -> ukha;
        ModItems.BLACK_CAVIAR = () -> blackCaviar;
        ModItems.CAVIAR_BLINY = () -> caviarBliny;
        ModItems.RAW_FISH_PIE = () -> rawFishPie;
        ModItems.FISH_PIE = () -> fishPie;
        ModItems.JELLIED_FISH = () -> jelliedFish;
        ModItems.RAW_FISH_CUTLETS = () -> rawFishCutlets;
        ModItems.FISH_CUTLETS = () -> fishCutlets;

        // Cozy Building, Winter Craft & Survival Loops Items
        com.christmassurvival.item.CarvingChiselItem iceChisel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_chisel"), ModItems.createIceChisel());
        com.christmassurvival.item.CarvingChiselItem snowChisel = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("snow_chisel"), ModItems.createSnowChisel());
        var auroraBrush = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("aurora_brush"), new com.christmassurvival.item.AuroraBrushItem());
        BlockItem carvedIceLanternItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("carved_ice_lantern"), new BlockItem(carvedIceLantern, new Item.Properties()));
        com.christmassurvival.item.WinterSculptureItem iceSculptureItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_sculpture"), new com.christmassurvival.item.WinterSculptureItem(iceSculpture, true, new Item.Properties()));
        com.christmassurvival.item.WinterSculptureItem snowSculptureItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("snow_sculpture"), new com.christmassurvival.item.WinterSculptureItem(snowSculpture, false, new Item.Properties()));
        BlockItem carvedIceItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("carved_ice"), new BlockItem(carvedIce, new Item.Properties().stacksTo(1)));
        BlockItem carvedSnowItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("carved_snow"), new BlockItem(carvedSnow, new Item.Properties().stacksTo(1)));
        BlockItem choppingBlockItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("chopping_block"), new BlockItem(choppingBlock, new Item.Properties()));
        com.christmassurvival.item.FirewoodItem splitFirewood = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("split_firewood"), ModItems.createSplitFirewood());
        com.christmassurvival.item.FirewoodItem seasonedFirewood = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("seasoned_firewood"), ModItems.createSeasonedFirewood());
        com.christmassurvival.item.SkiPolesItem skiPoles = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ski_poles"), ModItems.createSkiPoles());
        Item friendlySnowmanEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("friendly_snowman_spawn_egg"),
                new SpawnEggItem(friendlySnowman, 0xEFF7FF, 0xDF7126, new Item.Properties()));
        Item winterPeddlerEgg = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("winter_peddler_spawn_egg"),
                new SpawnEggItem(winterPeddler, 0x7C1C24, 0xE2B84A, new Item.Properties()));
        BlockItem clementineSaplingItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("clementine_sapling"), new BlockItem(clementineSapling, new Item.Properties()));
        BlockItem clementineLeavesItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("clementine_leaves"), new BlockItem(clementineLeaves, new Item.Properties()));
        BlockItem iceCellarBoxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ice_cellar_box"), new BlockItem(iceCellarBox, new Item.Properties()));
        BlockItem greenhouseHeaterItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("greenhouse_heater"), new BlockItem(greenhouseHeater, new Item.Properties()));
        Item rawKholodets = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("raw_kholodets"), ModItems.createRawKholodets());
        com.christmassurvival.food.EasternFoodItem kholodets = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("kholodets"), ModItems.createKholodets());
        com.christmassurvival.food.EasternFoodItem stroganina = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("stroganina"), ModItems.createStroganina());
        Item plombirMix = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("plombir_mix"), ModItems.createPlombirMix());
        com.christmassurvival.food.EasternFoodItem plombir = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("plombir"), ModItems.createPlombir());

        ModItems.ICE_CHISEL = () -> iceChisel;
        ModItems.SNOW_CHISEL = () -> snowChisel;
        ModItems.AURORA_BRUSH = () -> auroraBrush;
        ModItems.CARVED_ICE_LANTERN = () -> carvedIceLanternItem;
        ModItems.ICE_SCULPTURE = () -> iceSculptureItem;
        ModItems.SNOW_SCULPTURE = () -> snowSculptureItem;
        ModItems.CARVED_ICE = () -> carvedIceItem;
        ModItems.CARVED_SNOW = () -> carvedSnowItem;
        ModItems.CHOPPING_BLOCK = () -> choppingBlockItem;
        ModItems.SPLIT_FIREWOOD = () -> splitFirewood;
        ModItems.SEASONED_FIREWOOD = () -> seasonedFirewood;
        ModItems.SKI_POLES = () -> skiPoles;
        ModItems.FRIENDLY_SNOWMAN_SPAWN_EGG = () -> friendlySnowmanEgg;
        ModItems.WINTER_PEDDLER_SPAWN_EGG = () -> winterPeddlerEgg;
        ModItems.CLEMENTINE_SAPLING = () -> clementineSaplingItem;
        ModItems.CLEMENTINE_LEAVES = () -> clementineLeavesItem;
        ModItems.ICE_CELLAR_BOX = () -> iceCellarBoxItem;
        ModItems.GREENHOUSE_HEATER = () -> greenhouseHeaterItem;
        ModItems.RAW_KHOLODETS = () -> rawKholodets;
        ModItems.KHOLODETS = () -> kholodets;
        ModItems.STROGANINA = () -> stroganina;
        ModItems.PLOMBIR_MIX = () -> plombirMix;
        ModItems.PLOMBIR = () -> plombir;

        BlockItem brassGramophoneItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("brass_gramophone"), new BlockItem(brassGramophone, new Item.Properties()));
        var rWaltz = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_roll_sleigh_waltz"), ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.SLEIGH_WALTZ));
        var rCarol = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_roll_winter_bell_carol"), ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.WINTER_BELL_CAROL));
        var rLullaby = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_roll_snowstorm_lullaby"), ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.SNOWSTORM_LULLABY));
        var rPolka = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_roll_hearth_polka"), ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.HEARTH_POLKA));
        var rChimes = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_roll_midnight_chimes"), ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.MIDNIGHT_CHIMES));
        var rMarch = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_roll_toy_soldier_march"), ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.TOY_SOLDIER_MARCH));
        Item musicDiscChristmasSurvival = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("music_disc_christmas_survival"), ModItems.createChristmasSurvivalDisc());
        var sparklerItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("sparkler"), ModItems.createSparkler());
        var handWarmerItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("hand_warmer"), ModItems.createHandWarmer());
        var crackerItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("christmas_cracker"), ModItems.createChristmasCracker());
        var skyLanternItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("paper_sky_lantern"), ModItems.createPaperSkyLantern());
        var hockeyStickItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("hockey_stick"), ModItems.createHockeyStick());
        var hockeyPuckItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("hockey_puck"), ModItems.createHockeyPuck());
        BlockItem hockeyGoalItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("hockey_goal"), new BlockItem(hockeyGoal, new Item.Properties()));
        BlockItem curlingHouseItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("curling_house"), new BlockItem(curlingHouse, new Item.Properties()));
        var refereeWhistleItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("referee_whistle"), ModItems.createRefereeWhistle());
        var rinkScraperItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("rink_scraper"), ModItems.createRinkScraper());
        var curlingRedItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("curling_stone_red"), ModItems.createCurlingStone(0));
        var curlingBlueItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("curling_stone_blue"), ModItems.createCurlingStone(1));
        var wishlistItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("wishlist_letter"), ModItems.createWishlistLetter());
        var deniedItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("denied_letter"), ModItems.createDeniedLetter());
        BlockItem mailboxItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("festive_mailbox"), new BlockItem(festiveMailbox, new Item.Properties()));
        BlockItem adventItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("advent_calendar"), new BlockItem(adventCalendar, new Item.Properties()));
        BlockItem maslenitsaItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("maslenitsa_effigy"), new BlockItem(maslenitsaEffigy, new Item.Properties()));
        ModItems.BRASS_GRAMOPHONE = () -> brassGramophoneItem;
        ModItems.MUSIC_ROLL_SLEIGH_WALTZ = () -> rWaltz;
        ModItems.MUSIC_ROLL_WINTER_BELL_CAROL = () -> rCarol;
        ModItems.MUSIC_ROLL_SNOWSTORM_LULLABY = () -> rLullaby;
        ModItems.MUSIC_ROLL_HEARTH_POLKA = () -> rPolka;
        ModItems.MUSIC_ROLL_MIDNIGHT_CHIMES = () -> rChimes;
        ModItems.MUSIC_ROLL_TOY_SOLDIER_MARCH = () -> rMarch;
        ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL = () -> musicDiscChristmasSurvival;
        ModItems.SPARKLER = () -> sparklerItem;
        ModItems.HAND_WARMER = () -> handWarmerItem;
        ModItems.CHRISTMAS_CRACKER = () -> crackerItem;
        ModItems.PAPER_SKY_LANTERN = () -> skyLanternItem;
        ModItems.HOCKEY_STICK = () -> hockeyStickItem;
        ModItems.HOCKEY_PUCK = () -> hockeyPuckItem;
        ModItems.HOCKEY_GOAL = () -> hockeyGoalItem;
        ModItems.CURLING_HOUSE = () -> curlingHouseItem;
        ModItems.REFEREE_WHISTLE = () -> refereeWhistleItem;
        ModItems.RINK_SCRAPER = () -> rinkScraperItem;
        ModItems.CURLING_STONE_RED = () -> curlingRedItem;
        ModItems.CURLING_STONE_BLUE = () -> curlingBlueItem;
        ModItems.WISHLIST_LETTER = () -> wishlistItem;
        ModItems.DENIED_LETTER = () -> deniedItem;
        ModItems.FESTIVE_MAILBOX = () -> mailboxItem;
        ModItems.ADVENT_CALENDAR = () -> adventItem;
        ModItems.MASLENITSA_EFFIGY = () -> maslenitsaItem;

        FuelRegistry.INSTANCE.add(cursedCoal, 1600);
        FuelRegistry.INSTANCE.add(splitFirewood, 350);
        FuelRegistry.INSTANCE.add(seasonedFirewood, 550);

        // Festive wearables (armor materials -> data components -> items)
        FabricWearables.register();

        // Sled
        EntityType<com.christmassurvival.vehicle.SledEntity> sledType = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("sled"), com.christmassurvival.vehicle.ModVehicles.sledBuilder().build());
        com.christmassurvival.vehicle.ModVehicles.SLED = () -> sledType;
        com.christmassurvival.vehicle.SledItem sledItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("sled"), com.christmassurvival.vehicle.ModVehicles.createSledItem());
        com.christmassurvival.vehicle.ModVehicles.SLED_ITEM = () -> sledItem;
        EntityType<com.christmassurvival.vehicle.SleighEntity> sleighType = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("sleigh"), com.christmassurvival.vehicle.ModVehicles.sleighBuilder().build());
        com.christmassurvival.vehicle.ModVehicles.SLEIGH = () -> sleighType;
        EntityType<com.christmassurvival.vehicle.ChestSleighEntity> chestSleighType = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("chest_sleigh"), com.christmassurvival.vehicle.ModVehicles.chestSleighBuilder().build());
        com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH = () -> chestSleighType;
        EntityType<com.christmassurvival.vehicle.SantaSleighEntity> santaSleighType = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("santa_sleigh"), com.christmassurvival.vehicle.ModVehicles.santaSleighBuilder().build());
        com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH = () -> santaSleighType;
        com.christmassurvival.vehicle.SledItem sleighItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("sleigh"), com.christmassurvival.vehicle.ModVehicles.createSleighItem());
        com.christmassurvival.vehicle.ModVehicles.SLEIGH_ITEM = () -> sleighItem;
        com.christmassurvival.vehicle.SledItem chestSleighItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("chest_sleigh"), com.christmassurvival.vehicle.ModVehicles.createChestSleighItem());
        com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH_ITEM = () -> chestSleighItem;
        com.christmassurvival.vehicle.SledItem santaSleighItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("santa_sleigh"), com.christmassurvival.vehicle.ModVehicles.createSantaSleighItem());
        com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH_ITEM = () -> santaSleighItem;
        EntityType<com.christmassurvival.vehicle.LedyankaEntity> ledyankaType = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("ledyanka"), com.christmassurvival.vehicle.ModVehicles.ledyankaBuilder().build());
        com.christmassurvival.vehicle.ModVehicles.LEDYANKA = () -> ledyankaType;
        com.christmassurvival.vehicle.SledItem ledyankaItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("ledyanka"), com.christmassurvival.vehicle.ModVehicles.createLedyankaItem());
        com.christmassurvival.vehicle.ModVehicles.LEDYANKA_ITEM = () -> ledyankaItem;
        EntityType<com.christmassurvival.vehicle.TroikaEntity> troikaType = Registry.register(BuiltInRegistries.ENTITY_TYPE, ChristmasSurvival.id("troika"), com.christmassurvival.vehicle.ModVehicles.troikaBuilder().build());
        com.christmassurvival.vehicle.ModVehicles.TROIKA = () -> troikaType;
        com.christmassurvival.vehicle.SledItem troikaItem = Registry.register(BuiltInRegistries.ITEM, ChristmasSurvival.id("troika_sleigh"), com.christmassurvival.vehicle.ModVehicles.createTroikaItem());
        com.christmassurvival.vehicle.ModVehicles.TROIKA_ITEM = () -> troikaItem;
        if (Services.PLATFORM.isModLoaded("accessories")) {
            com.christmassurvival.compat.accessories.AccessoriesCompat.init();
        }

        for (com.christmassurvival.registry.ModCreativeTabs.TabDef tabDef : com.christmassurvival.registry.ModCreativeTabs.entries()) {
            Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ChristmasSurvival.id(tabDef.id()),
                    com.christmassurvival.registry.ModCreativeTabs.buildTab(tabDef));
        }
    }

    private void registerWorldgen() {
        var snowySelector = BiomeSelectors.includeByKey(Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.SNOWY_PLAINS);
        for (String name : new String[]{"festive_tree_small", "festive_tree_medium", "festive_tree_big", "festive_tree_huge"}) {
            BiomeModifications.addFeature(
                    snowySelector,
                    GenerationStep.Decoration.VEGETAL_DECORATION,
                    ResourceKey.create(Registries.PLACED_FEATURE, ChristmasSurvival.id(name))
            );
        }

        // === Wildlife Spawns ===
        var birdBiomes = BiomeSelectors.includeByKey(
                Biomes.SNOWY_TAIGA, Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA,
                Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.SNOWY_PLAINS, Biomes.GROVE, Biomes.WINDSWEPT_FOREST);
        BiomeModifications.addSpawn(birdBiomes, net.minecraft.world.entity.MobCategory.CREATURE,
                ModEntities.BULLFINCH.get(), 10, 2, 4);
        var reindeerBiomes = BiomeSelectors.includeByKey(
                Biomes.SNOWY_TAIGA, Biomes.SNOWY_PLAINS, Biomes.GROVE,
                Biomes.ICE_SPIKES, Biomes.SNOWY_SLOPES, Biomes.FROZEN_PEAKS);
        BiomeModifications.addSpawn(reindeerBiomes, net.minecraft.world.entity.MobCategory.CREATURE,
                ModEntities.REINDEER.get(), 8, 2, 5);
    }

    private void registerNetworking() {
        PayloadTypeRegistry.playS2C().register(SniperGlintPayload.TYPE, SniperGlintPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncKarmaTiersPayload.TYPE, com.christmassurvival.network.SyncKarmaTiersPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncLedgerPayload.TYPE, SyncLedgerPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncTreeGuiPayload.TYPE, SyncTreeGuiPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncSeasonStatePayload.TYPE, SyncSeasonStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncThermalStatePayload.TYPE, com.christmassurvival.network.SyncThermalStatePayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncBanyaPayload.TYPE, com.christmassurvival.network.SyncBanyaPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncFrozenMobPayload.TYPE, com.christmassurvival.network.SyncFrozenMobPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncAirTempPayload.TYPE, com.christmassurvival.network.SyncAirTempPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.YolkaShowPayload.TYPE, com.christmassurvival.network.YolkaShowPayload.STREAM_CODEC);

        PayloadTypeRegistry.playC2S().register(RemoveTreeDecorationPayload.TYPE, RemoveTreeDecorationPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RemoveTreeDecorationPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleRemoveTreeDecoration(context.player(), payload)));

        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncLightGroupsPayload.TYPE, com.christmassurvival.network.SyncLightGroupsPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.LightPasswordPromptPayload.TYPE, com.christmassurvival.network.LightPasswordPromptPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.OpenLightControllerPayload.TYPE, com.christmassurvival.network.OpenLightControllerPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.UpdateLightGroupPayload.TYPE, com.christmassurvival.network.UpdateLightGroupPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.LinkWithPasswordPayload.TYPE, com.christmassurvival.network.LinkWithPasswordPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.UpdateLightGroupPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleUpdateLightGroup(context.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.LinkWithPasswordPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleLinkWithPassword(context.player(), payload)));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SledInputPayload.TYPE, com.christmassurvival.network.SledInputPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SledInputPayload.TYPE, (payload, context) ->
                context.server().execute(() -> com.christmassurvival.vehicle.SledEntity.onInputPacket(context.player(), payload.bits())));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SledCrashPayload.TYPE, com.christmassurvival.network.SledCrashPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SledCrashPayload.TYPE, (payload, context) ->
                context.server().execute(() -> com.christmassurvival.vehicle.SledEntity.onCrashPacket(context.player(), payload.lostSpeed())));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.OpenSackPayload.TYPE, com.christmassurvival.network.OpenSackPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.OpenSackPayload.TYPE, (payload, context) ->
                context.server().execute(() -> com.christmassurvival.wearable.SantasSack.openWorn(context.player())));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SealGiftPayload.TYPE, com.christmassurvival.network.SealGiftPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SealGiftPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleSealGift(context.player(), payload)));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SaveGiftDraftPayload.TYPE, com.christmassurvival.network.SaveGiftDraftPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SaveGiftDraftPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleSaveGiftDraft(context.player(), payload)));
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncGarlandSpansPayload.TYPE, com.christmassurvival.network.SyncGarlandSpansPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncPendingAnchorPayload.TYPE, com.christmassurvival.network.SyncPendingAnchorPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.GarlandActionPayload.TYPE, com.christmassurvival.network.GarlandActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.GarlandActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleGarlandAction(context.player(), payload)));
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncIceFishingPayload.TYPE, com.christmassurvival.network.SyncIceFishingPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.IceFishingReelPayload.TYPE, com.christmassurvival.network.IceFishingReelPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.IceFishingReelPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleIceFishingReel(context.player(), payload)));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SelectSculpturePayload.TYPE, com.christmassurvival.network.SelectSculpturePayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SelectSculpturePayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleSelectSculpture(context.player(), payload)));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.CarveVoxelPayload.TYPE, com.christmassurvival.network.CarveVoxelPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.CarveVoxelPayload.TYPE, (payload, context) ->
                context.server().execute(() -> com.christmassurvival.item.CarvingChiselItem.applyServerCarve(context.player(), payload)));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SelectPaintPayload.TYPE, com.christmassurvival.network.SelectPaintPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SelectPaintPayload.TYPE, (payload, context) ->
                context.server().execute(() -> payload.handle(context.player())));
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncMusicShowPayload.TYPE, com.christmassurvival.network.SyncMusicShowPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncAdventCalendarPayload.TYPE, com.christmassurvival.network.SyncAdventCalendarPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncCelebrationPayload.TYPE, com.christmassurvival.network.SyncCelebrationPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SaveWishlistLetterPayload.TYPE, com.christmassurvival.network.SaveWishlistLetterPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SaveWishlistLetterPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleSaveWishlistLetter(context.player(), payload)));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.AdventCalendarActionPayload.TYPE, com.christmassurvival.network.AdventCalendarActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.AdventCalendarActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> ServerPacketHandlers.handleAdventCalendarAction(context.player(), payload)));
        PayloadTypeRegistry.playS2C().register(com.christmassurvival.network.SyncSportsMatchPayload.TYPE, com.christmassurvival.network.SyncSportsMatchPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.SportsMatchActionPayload.TYPE, com.christmassurvival.network.SportsMatchActionPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SportsMatchActionPayload.TYPE, (payload, context) ->
                context.server().execute(() -> com.christmassurvival.sports.SportsMatchManager.handleAction(context.player(), payload.actionId())));
        PayloadTypeRegistry.playC2S().register(com.christmassurvival.network.HockeyStickSwingPayload.TYPE, com.christmassurvival.network.HockeyStickSwingPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.HockeyStickSwingPayload.TYPE, (payload, context) ->
                context.server().execute(() -> com.christmassurvival.item.HockeyStickItem.tryShootPuck(context.player().level(), context.player(), payload.slapshot())));
    }

    private void registerEvents() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            NaughtyCommand.register(dispatcher);
            com.christmassurvival.command.MorozCommand.register(dispatcher);
        });

        net.fabricmc.fabric.api.message.v1.ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String raw = message.signedContent();
            sender.server.execute(() -> com.christmassurvival.chat.ChatHooks.onChat(sender, raw));
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                SurveillanceTracker.onBlockBroken(serverPlayer, serverLevel, pos, state);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer deadPlayer) {
                com.christmassurvival.entity.moroz.MorozFreezeManager.thaw(deadPlayer);
            }
            ServerPlayer killer = null;
            if (damageSource.getEntity() instanceof ServerPlayer sp) {
                killer = sp;
            } else if (entity.getKillCredit() instanceof ServerPlayer sp) {
                killer = sp;
            }
            if (killer != null) {
                SurveillanceTracker.onEntityKilled(killer, entity);
            }
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (damageTaken > 0 && source.getEntity() instanceof ServerPlayer attacker) {
                SurveillanceTracker.onEntityHurt(attacker, entity);
            }
        });

        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            InteractionResult gorka = com.christmassurvival.block.GorkaIceBuilder.onUseBlock(player, world, hand, hitResult);
            if (gorka != InteractionResult.PASS) return gorka;
            return com.christmassurvival.entity.wildlife.FriendlySnowmanBuilder.onUseBlock(player, world, hand, hitResult);
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            InteractionResult food = com.christmassurvival.food.FoodEntityInteraction.onInteract(player, hand, entity);
            if (food != InteractionResult.PASS) return food;
            InteractionResult gift = com.christmassurvival.gift.GiftEntityInteraction.onInteract(player, hand, entity);
            if (gift != InteractionResult.PASS) return gift;
            InteractionResult gear = com.christmassurvival.wearable.PetGear.onInteract(player, hand, entity);
            if (gear != InteractionResult.PASS) return gear;
            if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                SurveillanceTracker.onInteractEntity(serverPlayer, entity, player.getItemInHand(hand));
            }
            return InteractionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            com.christmassurvival.entity.moroz.MorozFreezeManager.thaw(handler.getPlayer());
            ChristmasSeason.syncToPlayer(handler.getPlayer());
            com.christmassurvival.lights.LightNetwork.syncAll(handler.getPlayer());
            com.christmassurvival.karma.KarmaTierSync.onJoin(handler.getPlayer());
            com.christmassurvival.garland.GarlandManager.syncAllToPlayer(handler.getPlayer());
            com.christmassurvival.thermal.ThermalManager.syncPlayerOnJoin(handler.getPlayer());
            com.christmassurvival.season.WinterPrelude.onPlayerJoin(handler.getPlayer(),
                    com.christmassurvival.karma.NaughtyListSavedData.get(server));
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> {
                    com.christmassurvival.garland.GarlandManager.syncAllToPlayer(player);
                    com.christmassurvival.thermal.ThermalManager.syncPlayerOnJoin(player);
                });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            com.christmassurvival.karma.KarmaTierSync.onLeave(handler.getPlayer());
            com.christmassurvival.wearable.WearableEffects.onLeave(handler.getPlayer());
            com.christmassurvival.garland.GarlandManager.onPlayerDisconnect(handler.getPlayer());
            com.christmassurvival.thermal.ThermalManager.onLeave(handler.getPlayer());
            com.christmassurvival.food.SamovarTeaBonus.onLeave(handler.getPlayer());
            com.christmassurvival.entity.moroz.MorozFreezeManager.thaw(handler.getPlayer());
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            com.christmassurvival.lights.LightMembers.clear();
            com.christmassurvival.lights.LightShowOverride.clearServer();
            com.christmassurvival.lights.YolkaShow.clear();
            com.christmassurvival.season.EasternCalendar.clearOverride();
            com.christmassurvival.season.MorozVisitManager.clear();
            com.christmassurvival.entity.moroz.MorozFreezeManager.clear();
            com.christmassurvival.food.SamovarTeaBonus.clear();
            com.christmassurvival.block.PechSleepTracker.clear();
            com.christmassurvival.karma.KarmaTierSync.clear();
            com.christmassurvival.wearable.WearableEffects.clear();
            com.christmassurvival.thermal.ThermalManager.clear();
            com.christmassurvival.thermal.GreenhouseManager.clear();
        });

        ServerTickEvents.END_WORLD_TICK.register(com.christmassurvival.garland.GarlandManager::tickServer);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            SurveillanceTracker.onServerTick(server);
            ChristmasSeasonManager.onServerTick(server);
            com.christmassurvival.season.MorozVisitManager.tickServer(server);
            com.christmassurvival.entity.moroz.MorozFreezeManager.tickServer(server);
            com.christmassurvival.fishing.IceFishingManager.onServerTick(server);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                DeliveryManager.onPlayerTick(player);
                com.christmassurvival.wearable.WearableEffects.onPlayerTick(player);
            }
        });

        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayer serverPlayer) {
                DeliveryManager.onPlayerWakeUp(serverPlayer);
            }
        });
    }
}

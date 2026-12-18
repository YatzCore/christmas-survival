package com.christmassurvival.neoforge;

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
import com.christmassurvival.client.ClientPacketHandlers;
import com.christmassurvival.command.NaughtyCommand;
import com.christmassurvival.delivery.DeliveryManager;
import com.christmassurvival.entity.EvilSnowballEntity;
import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.item.CandyCaneItem;
import com.christmassurvival.item.CursedCoalItem;
import com.christmassurvival.item.FestiveSaplingItem;
import com.christmassurvival.item.FrostbloomFertilizerItem;
import com.christmassurvival.item.IcicleSwordItem;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ChristmasSurvival.MOD_ID)
public class ChristmasSurvivalNeoForge {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ChristmasSurvival.MOD_ID);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> BANYA_STEAM =
            PARTICLES.register("banya_steam", com.christmassurvival.registry.ModParticles::simple);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> BANYA_SMOKE =
            PARTICLES.register("banya_smoke", com.christmassurvival.registry.ModParticles::simple);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> VENIK_LEAF =
            PARTICLES.register("venik_leaf", com.christmassurvival.registry.ModParticles::simple);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ChristmasSurvival.MOD_ID);

    public static final DeferredHolder<Block, ChristmasStockingBlock> CHRISTMAS_STOCKING = BLOCKS.register("christmas_stocking", ModBlocks::createStocking);
    public static final DeferredHolder<Block, ChristmasTreeBlock> CHRISTMAS_TREE = BLOCKS.register("christmas_tree", ModBlocks::createChristmasTree);
    public static final DeferredHolder<Block, ChristmasTreePartBlock> CHRISTMAS_TREE_PART = BLOCKS.register("christmas_tree_part", ModBlocks::createChristmasTreePart);
    public static final DeferredHolder<Block, FestiveSaplingBlock> FESTIVE_SAPLING = BLOCKS.register("festive_sapling", ModBlocks::createFestiveSapling);
    public static final DeferredHolder<Block, GiftBoxBlock> GIFT_BOX = BLOCKS.register("gift_box", ModBlocks::createGiftBox);
    public static final DeferredHolder<Block, com.christmassurvival.gift.PlayerGiftBoxBlock> PAPER_GIFT_BOX = BLOCKS.register("paper_gift_box", () -> ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.PAPER));
    public static final DeferredHolder<Block, com.christmassurvival.gift.PlayerGiftBoxBlock> WOODEN_GIFT_BOX = BLOCKS.register("wooden_gift_box", () -> ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.WOODEN));
    public static final DeferredHolder<Block, com.christmassurvival.gift.PlayerGiftBoxBlock> IRON_GIFT_BOX = BLOCKS.register("iron_gift_box", () -> ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.IRON));
    public static final DeferredHolder<Block, com.christmassurvival.gift.PlayerGiftBoxBlock> REINFORCED_GIFT_BOX = BLOCKS.register("reinforced_gift_box", () -> ModBlocks.createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier.REINFORCED));

    public static final DeferredHolder<Block, WallDecorBlock> CHRISTMAS_WREATH = BLOCKS.register("christmas_wreath", ModBlocks::createChristmasWreath);
    public static final DeferredHolder<Block, WallLightsBlock> WALL_CHRISTMAS_LIGHTS = BLOCKS.register("wall_christmas_lights", ModBlocks::createWallLights);
    public static final DeferredHolder<Block, WallStrandBlock> WALL_CHRISTMAS_GARLAND = BLOCKS.register("wall_christmas_garland", ModBlocks::createWallGarland);
    public static final DeferredHolder<Block, WallStrandBlock> WALL_CHRISTMAS_TINSEL = BLOCKS.register("wall_christmas_tinsel", ModBlocks::createWallTinsel);
    public static final DeferredHolder<Block, WallDecorBlock> WALL_FESTIVE_BOWS = BLOCKS.register("wall_festive_bows", ModBlocks::createWallBows);
    public static final DeferredHolder<Block, WallDecorBlock> WALL_CHRISTMAS_BAUBLES = BLOCKS.register("wall_christmas_baubles", ModBlocks::createWallBaubles);
    public static final DeferredHolder<Block, WallDecorBlock> WALL_FESTIVE_ORNAMENTS = BLOCKS.register("wall_festive_ornaments", ModBlocks::createWallOrnaments);
    public static final DeferredHolder<Block, WallDecorBlock> WALL_SOVIET_GLASS_ORNAMENTS = BLOCKS.register("wall_soviet_glass_ornaments", ModBlocks::createWallSovietOrnaments);
    public static final DeferredHolder<Block, com.christmassurvival.block.GarlandLightNodeBlock> GARLAND_LIGHT_NODE = BLOCKS.register("garland_light_node", ModBlocks::createGarlandLightNode);

    public static final DeferredHolder<Block, SnowloggedBlock> SNOWLOGGED_BLOCK = BLOCKS.register("snowlogged_block", ModBlocks::createSnowloggedBlock);
    public static final DeferredHolder<Block, ThinIceBlock> THIN_ICE = BLOCKS.register("thin_ice", ModBlocks::createThinIce);
    public static final DeferredHolder<Block, LakeIceBlock> LAKE_ICE = BLOCKS.register("lake_ice", ModBlocks::createLakeIce);
    public static final DeferredHolder<Block, IcicleBlock> ICICLE = BLOCKS.register("icicle", ModBlocks::createIcicle);
    public static final DeferredHolder<Block, com.christmassurvival.block.MilkAndCookiesPlateBlock> MILK_AND_COOKIES_PLATE = BLOCKS.register("milk_and_cookies_plate", ModBlocks::createMilkAndCookiesPlate);
    public static final DeferredHolder<Block, com.christmassurvival.block.PitkaBlock> PITKA = BLOCKS.register("pitka", ModBlocks::createPitka);
    public static final DeferredHolder<Block, com.christmassurvival.block.SamovarBlock> SAMOVAR = BLOCKS.register("samovar", ModBlocks::createSamovar);
    public static final DeferredHolder<Block, com.christmassurvival.block.PechBlock> PECH = BLOCKS.register("pech", ModBlocks::createPech);
    public static final DeferredHolder<Block, com.christmassurvival.block.KamenkaBlock> KAMENKA = BLOCKS.register("kamenka", ModBlocks::createKamenka);
    public static final DeferredHolder<Block, com.christmassurvival.block.BanyaBenchBlock> BANYA_BENCH = BLOCKS.register("banya_bench", ModBlocks::createBanyaBench);
    public static final DeferredHolder<Block, com.christmassurvival.block.UshatBlock> USHAT = BLOCKS.register("ushat", ModBlocks::createUshat);
    public static final DeferredHolder<Block, com.christmassurvival.block.BanyaDoorBlock> BANYA_DOOR = BLOCKS.register("banya_door", ModBlocks::createBanyaDoor);
    public static final DeferredHolder<Block, com.christmassurvival.block.ChimneyBlock> CHIMNEY = BLOCKS.register("chimney", ModBlocks::createChimney);
    public static final DeferredHolder<Block, com.christmassurvival.block.ThermometerBlock> THERMOMETER = BLOCKS.register("thermometer", ModBlocks::createThermometer);
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, ChristmasSurvival.MOD_ID);
    public static final DeferredRegister<net.minecraft.advancements.CriterionTrigger<?>> TRIGGER_TYPES =
            DeferredRegister.create(Registries.TRIGGER_TYPE, ChristmasSurvival.MOD_ID);
    public static final DeferredHolder<net.minecraft.advancements.CriterionTrigger<?>, com.christmassurvival.advancement.WinterEventTrigger> WINTER_EVENT_TRIGGER =
            TRIGGER_TYPES.register("winter_event", com.christmassurvival.registry.ModCriteriaTriggers::createWinterEvent);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeType<?>, net.minecraft.world.item.crafting.RecipeType<com.christmassurvival.food.PechRecipe>> PECH_RECIPE_TYPE =
            RECIPE_TYPES.register("pech", com.christmassurvival.registry.ModRecipeTypes::createPechType);
    public static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>, net.minecraft.world.item.crafting.RecipeSerializer<com.christmassurvival.food.PechRecipe>> PECH_RECIPE_SERIALIZER =
            NeoForgeWearables.RECIPE_SERIALIZERS.register("pech", com.christmassurvival.registry.ModRecipeTypes::createPechSerializer);
    public static final DeferredHolder<Block, com.christmassurvival.block.GorkaIceBlock> GORKA_ICE = BLOCKS.register("gorka_ice", ModBlocks::createGorkaIce);
    public static final DeferredHolder<Block, com.christmassurvival.block.GorkaIceSlabBlock> GORKA_ICE_SLAB = BLOCKS.register("gorka_ice_slab", ModBlocks::createGorkaIceSlab);
    public static final DeferredHolder<Block, com.christmassurvival.block.GorkaIceStairsBlock> GORKA_ICE_STAIRS = BLOCKS.register("gorka_ice_stairs", ModBlocks::createGorkaIceStairs);

    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedLoafBlock> PLACED_KARAVAI = BLOCKS.register("placed_karavai", ModBlocks::createPlacedKaravai);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedLoafBlock> PLACED_KULICH = BLOCKS.register("placed_kulich", ModBlocks::createPlacedKulich);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedLoafBlock> PLACED_COZONAC = BLOCKS.register("placed_cozonac", ModBlocks::createPlacedCozonac);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedLoafBlock> PLACED_BANITSA = BLOCKS.register("placed_banitsa", ModBlocks::createPlacedBanitsa);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedLoafBlock> PLACED_FRUITCAKE = BLOCKS.register("placed_fruitcake", ModBlocks::createPlacedFruitcake);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedBlinyBlock> PLACED_BLINY = BLOCKS.register("placed_bliny", ModBlocks::createPlacedBliny);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_OLIVIER_SALAD = BLOCKS.register("placed_olivier_salad", ModBlocks::createPlacedOlivierSalad);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_HERRING_UNDER_FUR_COAT = BLOCKS.register("placed_herring_under_fur_coat", ModBlocks::createPlacedHerringUnderFurCoat);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_KUTIA = BLOCKS.register("placed_kutia", ModBlocks::createPlacedKutia);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_BORSCHT = BLOCKS.register("placed_borscht", ModBlocks::createPlacedBorscht);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_KASHA = BLOCKS.register("placed_kasha", ModBlocks::createPlacedKasha);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_UZVAR = BLOCKS.register("placed_uzvar", ModBlocks::createPlacedUzvar);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedClayPotBlock> PLACED_CLAY_POT = BLOCKS.register("placed_clay_pot", ModBlocks::createPlacedClayPot);
    public static final DeferredHolder<Block, com.christmassurvival.block.MugClusterBlock> PLACED_MUGS = BLOCKS.register("placed_mugs", ModBlocks::createPlacedMugs);
    public static final DeferredHolder<Block, com.christmassurvival.fishing.IceHoleBlock> ICE_HOLE = BLOCKS.register("ice_hole", ModBlocks::createIceHole);
    public static final DeferredHolder<Block, com.christmassurvival.fishing.IceStoolBlock> ICE_STOOL = BLOCKS.register("ice_stool", ModBlocks::createIceStool);
    public static final DeferredHolder<Block, com.christmassurvival.fishing.IceTentBlock> ICE_TENT = BLOCKS.register("ice_tent", ModBlocks::createIceTent);
    public static final DeferredHolder<Block, com.christmassurvival.fishing.IceTentPartBlock> ICE_TENT_PART = BLOCKS.register("ice_tent_part", ModBlocks::createIceTentPart);
    public static final DeferredHolder<Block, com.christmassurvival.fishing.FishTrophyPlaqueBlock> FISH_TROPHY_PLAQUE = BLOCKS.register("fish_trophy_plaque", ModBlocks::createFishTrophyPlaque);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_UKHA = BLOCKS.register("placed_ukha", ModBlocks::createPlacedUkha);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedBlinyBlock> PLACED_CAVIAR_BLINY = BLOCKS.register("placed_caviar_bliny", ModBlocks::createPlacedCaviarBliny);
    public static final DeferredHolder<Block, com.christmassurvival.fishing.PlacedCookedFishBlock> PLACED_COOKED_FISH = BLOCKS.register("placed_cooked_fish", ModBlocks::createPlacedCookedFish);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedLoafBlock> PLACED_FISH_PIE = BLOCKS.register("placed_fish_pie", ModBlocks::createPlacedFishPie);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_JELLIED_FISH = BLOCKS.register("placed_jellied_fish", ModBlocks::createPlacedJelliedFish);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedBlinyBlock> PLACED_FISH_CUTLETS = BLOCKS.register("placed_fish_cutlets", ModBlocks::createPlacedFishCutlets);
    // === Wildlife Blocks ===
    public static final DeferredHolder<Block, com.christmassurvival.block.BirdFeederBlock> BIRD_FEEDER = BLOCKS.register("bird_feeder", ModBlocks::createBirdFeeder);
    public static final DeferredHolder<Block, com.christmassurvival.block.IceLanternBlock> ICE_LANTERN = BLOCKS.register("ice_lantern", ModBlocks::createIceLantern);
    // === Cozy Building, Winter Craft & Survival Loops ===
    public static final DeferredHolder<Block, com.christmassurvival.block.CarvedIceLanternBlock> CARVED_ICE_LANTERN = BLOCKS.register("carved_ice_lantern", ModBlocks::createCarvedIceLantern);
    public static final DeferredHolder<Block, com.christmassurvival.block.WinterSculptureBlock> ICE_SCULPTURE = BLOCKS.register("ice_sculpture", ModBlocks::createIceSculpture);
    public static final DeferredHolder<Block, com.christmassurvival.block.WinterSculptureBlock> SNOW_SCULPTURE = BLOCKS.register("snow_sculpture", ModBlocks::createSnowSculpture);
    public static final DeferredHolder<Block, com.christmassurvival.block.CarvedVoxelBlock> CARVED_ICE = BLOCKS.register("carved_ice", ModBlocks::createCarvedIce);
    public static final DeferredHolder<Block, com.christmassurvival.block.CarvedVoxelBlock> CARVED_SNOW = BLOCKS.register("carved_snow", ModBlocks::createCarvedSnow);
    public static final DeferredHolder<Block, com.christmassurvival.block.ChoppingBlock> CHOPPING_BLOCK = BLOCKS.register("chopping_block", ModBlocks::createChoppingBlock);
    public static final DeferredHolder<Block, com.christmassurvival.block.FirewoodPileBlock> FIREWOOD_PILE = BLOCKS.register("firewood_pile", ModBlocks::createFirewoodPile);
    public static final DeferredHolder<Block, com.christmassurvival.block.ClementineSaplingBlock> CLEMENTINE_SAPLING = BLOCKS.register("clementine_sapling", ModBlocks::createClementineSapling);
    public static final DeferredHolder<Block, com.christmassurvival.block.ClementineLeavesBlock> CLEMENTINE_LEAVES = BLOCKS.register("clementine_leaves", ModBlocks::createClementineLeaves);
    public static final DeferredHolder<Block, com.christmassurvival.block.IceCellarBoxBlock> ICE_CELLAR_BOX = BLOCKS.register("ice_cellar_box", ModBlocks::createIceCellarBox);
    public static final DeferredHolder<Block, com.christmassurvival.block.IceCellarPartBlock> ICE_CELLAR_PART = BLOCKS.register("ice_cellar_part", ModBlocks::createIceCellarPart);
    public static final DeferredHolder<Block, com.christmassurvival.block.GreenhouseHeaterBlock> GREENHOUSE_HEATER = BLOCKS.register("greenhouse_heater", ModBlocks::createGreenhouseHeater);
    public static final DeferredHolder<Block, com.christmassurvival.block.BrassGramophoneBlock> BRASS_GRAMOPHONE = BLOCKS.register("brass_gramophone", ModBlocks::createBrassGramophone);
    public static final DeferredHolder<Block, com.christmassurvival.block.HockeyGoalBlock> HOCKEY_GOAL = BLOCKS.register("hockey_goal", ModBlocks::createHockeyGoal);
    public static final DeferredHolder<Block, com.christmassurvival.block.CurlingHouseBlock> CURLING_HOUSE = BLOCKS.register("curling_house", ModBlocks::createCurlingHouse);
    public static final DeferredHolder<Block, com.christmassurvival.block.FestiveMailboxBlock> FESTIVE_MAILBOX = BLOCKS.register("festive_mailbox", ModBlocks::createFestiveMailbox);
    public static final DeferredHolder<Block, com.christmassurvival.block.AdventCalendarBlock> ADVENT_CALENDAR = BLOCKS.register("advent_calendar", ModBlocks::createAdventCalendar);
    public static final DeferredHolder<Block, com.christmassurvival.block.MaslenitsaEffigyBlock> MASLENITSA_EFFIGY = BLOCKS.register("maslenitsa_effigy", ModBlocks::createMaslenitsaEffigy);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_STROGANINA = BLOCKS.register("placed_stroganina", ModBlocks::createPlacedStroganina);
    public static final DeferredHolder<Block, com.christmassurvival.block.PlacedDishBlock> PLACED_KHOLODETS = BLOCKS.register("placed_kholodets", ModBlocks::createPlacedKholodets);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GiftBoxBlockEntity>> GIFT_BOX_BE =
            BLOCK_ENTITIES.register("gift_box", () -> BlockEntityType.Builder.of(GiftBoxBlockEntity::new, GIFT_BOX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.gift.PlayerGiftBoxBlockEntity>> PLAYER_GIFT_BOX_BE =
            BLOCK_ENTITIES.register("player_gift_box", () -> BlockEntityType.Builder.of(com.christmassurvival.gift.PlayerGiftBoxBlockEntity::new,
                    PAPER_GIFT_BOX.get(), WOODEN_GIFT_BOX.get(), IRON_GIFT_BOX.get(), REINFORCED_GIFT_BOX.get()).build(null));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.christmassurvival.gift.GiftPackingMenu>> GIFT_PACKING_MENU =
            MENUS.register("gift_packing", () -> new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.gift.GiftPackingMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.christmassurvival.block.PechMenu>> PECH_MENU =
            MENUS.register("pech", () -> new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.block.PechMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.christmassurvival.fishing.RodTackleMenu>> ROD_TACKLE_MENU =
            MENUS.register("rod_tackle", () -> new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.fishing.RodTackleMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.christmassurvival.sculpt.SculptingMenu>> SCULPTING_MENU =
            MENUS.register("sculpting", () -> new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.sculpt.SculptingMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.christmassurvival.block.AdventCalendarMenu>> ADVENT_CALENDAR_MENU =
            MENUS.register("advent_calendar", () -> new net.minecraft.world.inventory.MenuType<>(com.christmassurvival.block.AdventCalendarMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChristmasTreeBlockEntity>> CHRISTMAS_TREE_BE =
            BLOCK_ENTITIES.register("christmas_tree", () -> BlockEntityType.Builder.of(ChristmasTreeBlockEntity::new, CHRISTMAS_TREE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WallLightsBlockEntity>> WALL_LIGHTS_BE =
            BLOCK_ENTITIES.register("wall_christmas_lights", () -> BlockEntityType.Builder.of(WallLightsBlockEntity::new, WALL_CHRISTMAS_LIGHTS.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SnowloggedBlockEntity>> SNOWLOGGED_BE =
            BLOCK_ENTITIES.register("snowlogged_block", () -> BlockEntityType.Builder.of(SnowloggedBlockEntity::new, SNOWLOGGED_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.HangingDecorBlockEntity>> HANGING_DECOR_BE =
            BLOCK_ENTITIES.register("hanging_decor", () -> BlockEntityType.Builder.of(com.christmassurvival.block.HangingDecorBlockEntity::new,
                    CHRISTMAS_STOCKING.get(), CHRISTMAS_WREATH.get(), WALL_FESTIVE_BOWS.get(),
                    WALL_CHRISTMAS_BAUBLES.get(), WALL_FESTIVE_ORNAMENTS.get(), WALL_SOVIET_GLASS_ORNAMENTS.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.PitkaBlockEntity>> PITKA_BE =
            BLOCK_ENTITIES.register("pitka", () -> BlockEntityType.Builder.of(com.christmassurvival.block.PitkaBlockEntity::new, PITKA.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.SamovarBlockEntity>> SAMOVAR_BE =
            BLOCK_ENTITIES.register("samovar", () -> BlockEntityType.Builder.of(com.christmassurvival.block.SamovarBlockEntity::new, SAMOVAR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.ThermometerBlockEntity>> THERMOMETER_BE =
            BLOCK_ENTITIES.register("thermometer", () -> BlockEntityType.Builder.of(com.christmassurvival.block.ThermometerBlockEntity::new, THERMOMETER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.PechBlockEntity>> PECH_BE =
            BLOCK_ENTITIES.register("pech", () -> BlockEntityType.Builder.of(com.christmassurvival.block.PechBlockEntity::new, PECH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.KamenkaBlockEntity>> KAMENKA_BE =
            BLOCK_ENTITIES.register("kamenka", () -> BlockEntityType.Builder.of(com.christmassurvival.block.KamenkaBlockEntity::new, KAMENKA.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.MugClusterBlockEntity>> MUG_CLUSTER_BE =
            BLOCK_ENTITIES.register("mug_cluster", () -> BlockEntityType.Builder.of(com.christmassurvival.block.MugClusterBlockEntity::new, PLACED_MUGS.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.fishing.IceHoleBlockEntity>> ICE_HOLE_BE =
            BLOCK_ENTITIES.register("ice_hole", () -> BlockEntityType.Builder.of(com.christmassurvival.fishing.IceHoleBlockEntity::new, ICE_HOLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.fishing.IceTentBlockEntity>> ICE_TENT_BE =
            BLOCK_ENTITIES.register("ice_tent", () -> BlockEntityType.Builder.of(com.christmassurvival.fishing.IceTentBlockEntity::new, ICE_TENT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.fishing.FishTrophyPlaqueBlockEntity>> FISH_TROPHY_PLAQUE_BE =
            BLOCK_ENTITIES.register("fish_trophy_plaque", () -> BlockEntityType.Builder.of(com.christmassurvival.fishing.FishTrophyPlaqueBlockEntity::new, FISH_TROPHY_PLAQUE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.fishing.PlacedCookedFishBlockEntity>> PLACED_COOKED_FISH_BE =
            BLOCK_ENTITIES.register("placed_cooked_fish", () -> BlockEntityType.Builder.of(com.christmassurvival.fishing.PlacedCookedFishBlockEntity::new, PLACED_COOKED_FISH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.BirdFeederBlockEntity>> BIRD_FEEDER_BE =
            BLOCK_ENTITIES.register("bird_feeder", () -> BlockEntityType.Builder.of(com.christmassurvival.block.BirdFeederBlockEntity::new, BIRD_FEEDER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.CarvedVoxelBlockEntity>> CARVED_VOXEL_BE =
            BLOCK_ENTITIES.register("carved_voxel", () -> BlockEntityType.Builder.of(com.christmassurvival.block.CarvedVoxelBlockEntity::new, CARVED_ICE.get(), CARVED_SNOW.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.PresetSculptureBlockEntity>> PRESET_SCULPTURE_BE =
            BLOCK_ENTITIES.register("preset_sculpture", () -> BlockEntityType.Builder.of(com.christmassurvival.block.PresetSculptureBlockEntity::new, ICE_SCULPTURE.get(), SNOW_SCULPTURE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.ChoppingBlockEntity>> CHOPPING_BLOCK_BE =
            BLOCK_ENTITIES.register("chopping_block", () -> BlockEntityType.Builder.of(com.christmassurvival.block.ChoppingBlockEntity::new, CHOPPING_BLOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.IceCellarBoxBlockEntity>> ICE_CELLAR_BOX_BE =
            BLOCK_ENTITIES.register("ice_cellar_box", () -> BlockEntityType.Builder.of(com.christmassurvival.block.IceCellarBoxBlockEntity::new, ICE_CELLAR_BOX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.IceCellarPartBlockEntity>> ICE_CELLAR_PART_BE =
            BLOCK_ENTITIES.register("ice_cellar_part", () -> BlockEntityType.Builder.of(com.christmassurvival.block.IceCellarPartBlockEntity::new, ICE_CELLAR_PART.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.GreenhouseHeaterBlockEntity>> GREENHOUSE_HEATER_BE =
            BLOCK_ENTITIES.register("greenhouse_heater", () -> BlockEntityType.Builder.of(com.christmassurvival.block.GreenhouseHeaterBlockEntity::new, GREENHOUSE_HEATER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.BrassGramophoneBlockEntity>> BRASS_GRAMOPHONE_BE =
            BLOCK_ENTITIES.register("brass_gramophone", () -> BlockEntityType.Builder.of(com.christmassurvival.block.BrassGramophoneBlockEntity::new, BRASS_GRAMOPHONE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.HockeyGoalBlockEntity>> HOCKEY_GOAL_BE =
            BLOCK_ENTITIES.register("hockey_goal", () -> BlockEntityType.Builder.of(com.christmassurvival.block.HockeyGoalBlockEntity::new, HOCKEY_GOAL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.FestiveMailboxBlockEntity>> FESTIVE_MAILBOX_BE =
            BLOCK_ENTITIES.register("festive_mailbox", () -> BlockEntityType.Builder.of(com.christmassurvival.block.FestiveMailboxBlockEntity::new, FESTIVE_MAILBOX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.AdventCalendarBlockEntity>> ADVENT_CALENDAR_BE =
            BLOCK_ENTITIES.register("advent_calendar", () -> BlockEntityType.Builder.of(com.christmassurvival.block.AdventCalendarBlockEntity::new, ADVENT_CALENDAR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.christmassurvival.block.MaslenitsaEffigyBlockEntity>> MASLENITSA_EFFIGY_BE =
            BLOCK_ENTITIES.register("maslenitsa_effigy", () -> BlockEntityType.Builder.of(com.christmassurvival.block.MaslenitsaEffigyBlockEntity::new, MASLENITSA_EFFIGY.get()).build(null));
    public static final DeferredRegister<net.minecraft.world.effect.MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, ChristmasSurvival.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.effect.MobEffect, com.christmassurvival.effect.HardenedMobEffect> HARDENED_EFFECT =
            MOB_EFFECTS.register("hardened", com.christmassurvival.effect.HardenedMobEffect::new);

    public static final DeferredHolder<Feature<?>, FestiveTreeFeature> FESTIVE_TREE_FEATURE =
            FEATURES.register("festive_tree", ModFeatures::createFestiveTreeFeature);

    public static final DeferredHolder<SoundEvent, SoundEvent> WINTER_BREEZE_LOOP =
            SOUNDS.register("ambient.winter_breeze", () -> ModSounds.create("ambient.winter_breeze"));
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_HOWL_LOOP =
            SOUNDS.register("ambient.blizzard_howl", () -> ModSounds.create("ambient.blizzard_howl"));
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_INDOOR_LOOP =
            SOUNDS.register("ambient.blizzard_indoor", () -> ModSounds.create("ambient.blizzard_indoor"));
    public static final DeferredHolder<SoundEvent, SoundEvent> BLIZZARD_GUST =
            SOUNDS.register("ambient.blizzard_gust", () -> ModSounds.create("ambient.blizzard_gust"));
    public static final DeferredHolder<SoundEvent, SoundEvent> WINTER_CALM_CHIME =
            SOUNDS.register("ambient.winter_calm_chime", () -> ModSounds.create("ambient.winter_calm_chime"));
    public static final DeferredHolder<SoundEvent, SoundEvent> SLEIGH_BELLS =
            SOUNDS.register("ambient.sleigh_bells", () -> ModSounds.create("ambient.sleigh_bells"));
    public static final DeferredHolder<SoundEvent, SoundEvent> SANTA_HO_HO_HO =
            SOUNDS.register("ambient.santa_ho_ho_ho", () -> ModSounds.create("ambient.santa_ho_ho_ho"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SLEIGH_WALTZ =
            SOUNDS.register("ritual.gramophone.sleigh_waltz", () -> ModSounds.create("ritual.gramophone.sleigh_waltz"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_WINTER_BELL_CAROL =
            SOUNDS.register("ritual.gramophone.winter_bell_carol", () -> ModSounds.create("ritual.gramophone.winter_bell_carol"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SNOWSTORM_LULLABY =
            SOUNDS.register("ritual.gramophone.snowstorm_lullaby", () -> ModSounds.create("ritual.gramophone.snowstorm_lullaby"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_HEARTH_POLKA =
            SOUNDS.register("ritual.gramophone.hearth_polka", () -> ModSounds.create("ritual.gramophone.hearth_polka"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_MIDNIGHT_CHIMES =
            SOUNDS.register("ritual.gramophone.midnight_chimes", () -> ModSounds.create("ritual.gramophone.midnight_chimes"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_TOY_SOLDIER_MARCH =
            SOUNDS.register("ritual.gramophone.toy_soldier_march", () -> ModSounds.create("ritual.gramophone.toy_soldier_march"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_CHRISTMAS_SURVIVAL_THEME =
            SOUNDS.register("music.christmas_survival_theme", () -> ModSounds.create("music.christmas_survival_theme"));
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DISC_CHRISTMAS_SURVIVAL_SOUND =
            SOUNDS.register("music_disc.christmas_survival", () -> ModSounds.create("music_disc.christmas_survival"));

    public static final DeferredHolder<EntityType<?>, EntityType<EvilSnowmanEntity>> EVIL_SNOWMAN =
            ENTITIES.register("evil_snowman", () -> ModEntities.evilSnowmanBuilder().build("evil_snowman"));
    public static final DeferredHolder<EntityType<?>, EntityType<EvilSnowballEntity>> EVIL_SNOWBALL =
            ENTITIES.register("evil_snowball", () -> ModEntities.evilSnowballBuilder().build("evil_snowball"));
    public static final DeferredHolder<EntityType<?>, EntityType<KrampusEntity>> KRAMPUS =
            ENTITIES.register("krampus", () -> ModEntities.krampusBuilder().build("krampus"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.ThrownFruitcakeEntity>> THROWN_FRUITCAKE =
            ENTITIES.register("thrown_fruitcake", () -> ModEntities.thrownFruitcakeBuilder().build("thrown_fruitcake"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.moroz.DedMorozEntity>> DED_MOROZ =
            ENTITIES.register("ded_moroz", () -> ModEntities.dedMorozBuilder().build("ded_moroz"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.moroz.SnegurochkaEntity>> SNEGUROCHKA =
            ENTITIES.register("snegurochka", () -> ModEntities.snegurochkaBuilder().build("snegurochka"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.SeatEntity>> SEAT =
            ENTITIES.register("seat", () -> ModEntities.seatBuilder().build("seat"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.moroz.MorozTroikaEntity>> MOROZ_TROIKA =
            ENTITIES.register("moroz_troika", () -> ModEntities.morozTroikaBuilder().build("moroz_troika"));
    // === Wildlife Entities ===
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.BullfinchEntity>> BULLFINCH =
            ENTITIES.register("bullfinch", () -> ModEntities.bullfinchBuilder().build("bullfinch"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.WildReindeerEntity>> REINDEER =
            ENTITIES.register("reindeer", () -> ModEntities.reindeerBuilder().build("reindeer"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.HearthSpiritEntity>> DOMOVOI =
            ENTITIES.register("domovoi", () -> ModEntities.hearthSpiritBuilder().build("domovoi"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.HearthSpiritEntity>> BANNIK =
            ENTITIES.register("bannik", () -> ModEntities.hearthSpiritBuilder().build("bannik"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.NutcrackerEntity>> NUTCRACKER =
            ENTITIES.register("nutcracker", () -> ModEntities.nutcrackerBuilder().build("nutcracker"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.BlizzWispEntity>> BLIZZ_WISP =
            ENTITIES.register("blizz_wisp", () -> ModEntities.blizzWispBuilder().build("blizz_wisp"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.wildlife.FriendlySnowmanEntity>> FRIENDLY_SNOWMAN =
            ENTITIES.register("friendly_snowman", () -> ModEntities.friendlySnowmanBuilder().build("friendly_snowman"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.WinterPeddlerEntity>> WINTER_PEDDLER =
            ENTITIES.register("winter_peddler", () -> ModEntities.winterPeddlerBuilder().build("winter_peddler"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.SkyLanternEntity>> SKY_LANTERN =
            ENTITIES.register("sky_lantern", () -> ModEntities.skyLanternBuilder().build("sky_lantern"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.HockeyPuckEntity>> HOCKEY_PUCK =
            ENTITIES.register("hockey_puck", () -> ModEntities.hockeyPuckBuilder().build("hockey_puck"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.entity.CurlingStoneEntity>> CURLING_STONE =
            ENTITIES.register("curling_stone", () -> ModEntities.curlingStoneBuilder().build("curling_stone"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.vehicle.SledEntity>> SLED =
            ENTITIES.register("sled", () -> com.christmassurvival.vehicle.ModVehicles.sledBuilder().build("sled"));
    public static final DeferredHolder<Item, com.christmassurvival.vehicle.SledItem> SLED_ITEM =
            ITEMS.register("sled", com.christmassurvival.vehicle.ModVehicles::createSledItem);
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.vehicle.SleighEntity>> SLEIGH =
            ENTITIES.register("sleigh", () -> com.christmassurvival.vehicle.ModVehicles.sleighBuilder().build("sleigh"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.vehicle.ChestSleighEntity>> CHEST_SLEIGH =
            ENTITIES.register("chest_sleigh", () -> com.christmassurvival.vehicle.ModVehicles.chestSleighBuilder().build("chest_sleigh"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.vehicle.SantaSleighEntity>> SANTA_SLEIGH =
            ENTITIES.register("santa_sleigh", () -> com.christmassurvival.vehicle.ModVehicles.santaSleighBuilder().build("santa_sleigh"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.vehicle.LedyankaEntity>> LEDYANKA =
            ENTITIES.register("ledyanka", () -> com.christmassurvival.vehicle.ModVehicles.ledyankaBuilder().build("ledyanka"));
    public static final DeferredHolder<EntityType<?>, EntityType<com.christmassurvival.vehicle.TroikaEntity>> TROIKA =
            ENTITIES.register("troika", () -> com.christmassurvival.vehicle.ModVehicles.troikaBuilder().build("troika"));
    public static final DeferredHolder<Item, com.christmassurvival.vehicle.SledItem> SLEIGH_ITEM =
            ITEMS.register("sleigh", com.christmassurvival.vehicle.ModVehicles::createSleighItem);
    public static final DeferredHolder<Item, com.christmassurvival.vehicle.SledItem> CHEST_SLEIGH_ITEM =
            ITEMS.register("chest_sleigh", com.christmassurvival.vehicle.ModVehicles::createChestSleighItem);
    public static final DeferredHolder<Item, com.christmassurvival.vehicle.SledItem> SANTA_SLEIGH_ITEM =
            ITEMS.register("santa_sleigh", com.christmassurvival.vehicle.ModVehicles::createSantaSleighItem);
    public static final DeferredHolder<Item, com.christmassurvival.vehicle.SledItem> LEDYANKA_ITEM =
            ITEMS.register("ledyanka", com.christmassurvival.vehicle.ModVehicles::createLedyankaItem);
    public static final DeferredHolder<Item, com.christmassurvival.vehicle.SledItem> TROIKA_ITEM =
            ITEMS.register("troika_sleigh", com.christmassurvival.vehicle.ModVehicles::createTroikaItem);

    public static final DeferredHolder<Item, BlockItem> CHRISTMAS_STOCKING_ITEM = ITEMS.register("christmas_stocking", () -> new BlockItem(CHRISTMAS_STOCKING.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CHRISTMAS_WREATH_ITEM = ITEMS.register("christmas_wreath", () -> new BlockItem(CHRISTMAS_WREATH.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ICICLE_ITEM = ITEMS.register("icicle", () -> new BlockItem(ICICLE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CHRISTMAS_TREE_ITEM = ITEMS.register("christmas_tree", () -> new BlockItem(CHRISTMAS_TREE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, FestiveSaplingItem> FESTIVE_SAPLING_ITEM = ITEMS.register("festive_sapling", () -> new FestiveSaplingItem(FESTIVE_SAPLING.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> GIFT_BOX_ITEM = ITEMS.register("gift_box", () -> new BlockItem(GIFT_BOX.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.gift.PlayerGiftBoxItem> PAPER_GIFT_BOX_ITEM = ITEMS.register("paper_gift_box", () -> ModItems.createPlayerGiftBoxItem(PAPER_GIFT_BOX.get()));
    public static final DeferredHolder<Item, com.christmassurvival.gift.PlayerGiftBoxItem> WOODEN_GIFT_BOX_ITEM = ITEMS.register("wooden_gift_box", () -> ModItems.createPlayerGiftBoxItem(WOODEN_GIFT_BOX.get()));
    public static final DeferredHolder<Item, com.christmassurvival.gift.PlayerGiftBoxItem> IRON_GIFT_BOX_ITEM = ITEMS.register("iron_gift_box", () -> ModItems.createPlayerGiftBoxItem(IRON_GIFT_BOX.get()));
    public static final DeferredHolder<Item, com.christmassurvival.gift.PlayerGiftBoxItem> REINFORCED_GIFT_BOX_ITEM = ITEMS.register("reinforced_gift_box", () -> ModItems.createPlayerGiftBoxItem(REINFORCED_GIFT_BOX.get()));
    public static final DeferredHolder<Item, com.christmassurvival.gift.WrappingPaperItem> RED_WRAPPING_PAPER = ITEMS.register("red_wrapping_paper", () -> ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.RED));
    public static final DeferredHolder<Item, com.christmassurvival.gift.WrappingPaperItem> GREEN_WRAPPING_PAPER = ITEMS.register("green_wrapping_paper", () -> ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.GREEN));
    public static final DeferredHolder<Item, com.christmassurvival.gift.WrappingPaperItem> BLUE_WRAPPING_PAPER = ITEMS.register("blue_wrapping_paper", () -> ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.BLUE));
    public static final DeferredHolder<Item, com.christmassurvival.gift.WrappingPaperItem> GOLD_WRAPPING_PAPER = ITEMS.register("gold_wrapping_paper", () -> ModItems.createWrappingPaper(com.christmassurvival.gift.GiftWrapStyle.GOLD));

    public static final DeferredHolder<Item, CursedCoalItem> CURSED_COAL = ITEMS.register("cursed_coal", ModItems::createCursedCoal);
    public static final DeferredHolder<Item, SantasLedgerItem> SANTAS_LEDGER = ITEMS.register("santas_ledger", ModItems::createSantasLedger);
    public static final DeferredHolder<Item, com.christmassurvival.item.WinterAlmanacItem> WINTER_ALMANAC = ITEMS.register("winter_almanac", ModItems::createWinterAlmanac);
    public static final DeferredHolder<Item, CandyCaneItem> CANDY_CANE = ITEMS.register("candy_cane", ModItems::createCandyCane);
    public static final DeferredHolder<Item, IcicleSwordItem> ICICLE_SWORD = ITEMS.register("icicle_sword", ModItems::createIcicleSword);
    public static final DeferredHolder<Item, KrampusHornItem> KRAMPUS_HORN = ITEMS.register("krampus_horn", ModItems::createKrampusHorn);
    public static final DeferredHolder<Item, com.christmassurvival.item.GarlandControllerItem> GARLAND_CONTROLLER = ITEMS.register("garland_controller", ModItems::createGarlandController);
    public static final DeferredHolder<Item, FrostbloomFertilizerItem> FROSTBLOOM_FERTILIZER = ITEMS.register("frostbloom_fertilizer", ModItems::createFrostbloomFertilizer);

    public static final DeferredHolder<Item, TreeDecorationItem> CHRISTMAS_BAUBLES = ITEMS.register("christmas_baubles", ModItems::createBaubles);
    public static final DeferredHolder<Item, TreeDecorationItem> FESTIVE_ORNAMENTS = ITEMS.register("festive_ornaments", ModItems::createOrnaments);
    public static final DeferredHolder<Item, TreeDecorationItem> SOVIET_GLASS_ORNAMENTS = ITEMS.register("soviet_glass_ornaments", ModItems::createSovietOrnaments);
    public static final DeferredHolder<Item, TreeDecorationItem> SMALL_STAR = ITEMS.register("small_star", ModItems::createSmallStar);
    public static final DeferredHolder<Item, TreeDecorationItem> GOLDEN_STAR = ITEMS.register("golden_star", ModItems::createGoldenStar);
    public static final DeferredHolder<Item, TreeDecorationItem> GRAND_STAR = ITEMS.register("grand_star", ModItems::createGrandStar);
    public static final DeferredHolder<Item, TreeDecorationItem> RED_STAR = ITEMS.register("red_star", ModItems::createRedStar);
    public static final DeferredHolder<Item, TreeDecorationItem> CHRISTMAS_TINSEL = ITEMS.register("christmas_tinsel", ModItems::createTinsel);
    public static final DeferredHolder<Item, TreeDecorationItem> CHRISTMAS_GARLAND = ITEMS.register("christmas_garland", ModItems::createGarland);
    public static final DeferredHolder<Item, TreeDecorationItem> CHRISTMAS_LIGHTS = ITEMS.register("christmas_lights", ModItems::createLights);
    public static final DeferredHolder<Item, TreeDecorationItem> FESTIVE_BOWS = ITEMS.register("festive_bows", ModItems::createBows);

    public static final DeferredHolder<Item, SnowShovelItem> WOODEN_SNOW_SHOVEL = ITEMS.register("wooden_snow_shovel", ModItems::createWoodenSnowShovel);
    public static final DeferredHolder<Item, SnowShovelItem> STONE_SNOW_SHOVEL = ITEMS.register("stone_snow_shovel", ModItems::createStoneSnowShovel);
    public static final DeferredHolder<Item, SnowShovelItem> IRON_SNOW_SHOVEL = ITEMS.register("iron_snow_shovel", ModItems::createIronSnowShovel);
    public static final DeferredHolder<Item, SnowShovelItem> GOLDEN_SNOW_SHOVEL = ITEMS.register("golden_snow_shovel", ModItems::createGoldenSnowShovel);
    public static final DeferredHolder<Item, SnowShovelItem> DIAMOND_SNOW_SHOVEL = ITEMS.register("diamond_snow_shovel", ModItems::createDiamondSnowShovel);
    public static final DeferredHolder<Item, SnowShovelItem> NETHERITE_SNOW_SHOVEL = ITEMS.register("netherite_snow_shovel", ModItems::createNetheriteSnowShovel);

    public static final DeferredHolder<Item, Item> EVIL_SNOWMAN_SPAWN_EGG = ITEMS.register("evil_snowman_spawn_egg",
            () -> new DeferredSpawnEggItem(EVIL_SNOWMAN, 0xDCE8F2, 0xB30000, new Item.Properties()));
    public static final DeferredHolder<Item, Item> KRAMPUS_SPAWN_EGG = ITEMS.register("krampus_spawn_egg",
            () -> new DeferredSpawnEggItem(KRAMPUS, 0x2B1616, 0x9E1B1B, new Item.Properties()));
    public static final DeferredHolder<Item, Item> DED_MOROZ_SPAWN_EGG = ITEMS.register("ded_moroz_spawn_egg",
            () -> new DeferredSpawnEggItem(DED_MOROZ, 0x1E469C, 0xE6F2FF, new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.PosokhItem> POSOKH =
            ITEMS.register("posokh", ModItems::createPosokh);
    // === Wildlife Items ===
    public static final DeferredHolder<Item, BlockItem> BIRD_FEEDER_ITEM = ITEMS.register("bird_feeder",
            () -> new BlockItem(BIRD_FEEDER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> FESTIVE_FEATHER = ITEMS.register("festive_feather", ModItems::createFestiveFeather);
    public static final DeferredHolder<Item, Item> BULLFINCH_SPAWN_EGG = ITEMS.register("bullfinch_spawn_egg",
            () -> new DeferredSpawnEggItem(BULLFINCH, 0xC8342A, 0x4A5260, new Item.Properties()));
    public static final DeferredHolder<Item, Item> SHED_ANTLER = ITEMS.register("shed_antler", ModItems::createShedAntler);
    public static final DeferredHolder<Item, Item> REINDEER_SPAWN_EGG = ITEMS.register("reindeer_spawn_egg",
            () -> new DeferredSpawnEggItem(REINDEER, 0x6D4A32, 0xDCD5CC, new Item.Properties()));
    public static final DeferredHolder<Item, Item> DOMOVOI_SPAWN_EGG = ITEMS.register("domovoi_spawn_egg",
            () -> new DeferredSpawnEggItem(DOMOVOI, 0x8F4E2E, 0xE6C999, new Item.Properties()));
    public static final DeferredHolder<Item, Item> BANNIK_SPAWN_EGG = ITEMS.register("bannik_spawn_egg",
            () -> new DeferredSpawnEggItem(BANNIK, 0x5E8C4A, 0xDCE8EE, new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.WindUpKeyItem> WIND_UP_KEY = ITEMS.register("wind_up_key",
            ModItems::createWindUpKey);
    public static final DeferredHolder<Item, com.christmassurvival.item.NutcrackerItem> NUTCRACKER_ITEM = ITEMS.register("nutcracker",
            ModItems::createNutcrackerItem);
    public static final DeferredHolder<Item, Item> NUTCRACKER_SPAWN_EGG = ITEMS.register("nutcracker_spawn_egg",
            () -> new DeferredSpawnEggItem(NUTCRACKER, 0xA61E24, 0xE5C158, new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ICE_LANTERN_ITEM = ITEMS.register("ice_lantern",
            () -> new BlockItem(ICE_LANTERN.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> FROSTLIGHT_SHARD = ITEMS.register("frostlight_shard",
            ModItems::createFrostlightShard);
    public static final DeferredHolder<Item, Item> BLIZZ_WISP_SPAWN_EGG = ITEMS.register("blizz_wisp_spawn_egg",
            () -> new DeferredSpawnEggItem(BLIZZ_WISP, 0x3D8AD4, 0xDDF4FF, new Item.Properties()));

    public static final DeferredHolder<Item, Item> UNFIRED_CLAY_MUG = ITEMS.register("unfired_clay_mug", ModItems::createUnfiredClayMug);
    public static final DeferredHolder<Item, Item> CERAMIC_MUG = ITEMS.register("ceramic_mug", ModItems::createCeramicMug);
    public static final DeferredHolder<Item, com.christmassurvival.food.WarmDrinkItem> HOT_COCOA = ITEMS.register("hot_cocoa", ModItems::createHotCocoa);
    public static final DeferredHolder<Item, Item> MARSHMALLOW = ITEMS.register("marshmallow", ModItems::createMarshmallow);
    public static final DeferredHolder<Item, com.christmassurvival.food.WarmDrinkItem> MARSHMALLOW_COCOA = ITEMS.register("marshmallow_cocoa", ModItems::createMarshmallowCocoa);
    public static final DeferredHolder<Item, com.christmassurvival.food.WarmDrinkItem> MULLED_CIDER = ITEMS.register("mulled_cider", ModItems::createMulledCider);
    public static final DeferredHolder<Item, com.christmassurvival.food.WarmDrinkItem> PEPPERMINT_TEA = ITEMS.register("peppermint_tea", ModItems::createPeppermintTea);
    public static final DeferredHolder<Item, com.christmassurvival.food.WarmDrinkItem> EGGNOG = ITEMS.register("eggnog", ModItems::createEggnog);
    public static final DeferredHolder<Item, Item> CHESTNUT = ITEMS.register("chestnut", ModItems::createChestnut);
    public static final DeferredHolder<Item, com.christmassurvival.food.RoastedChestnutItem> ROASTED_CHESTNUTS = ITEMS.register("roasted_chestnuts", ModItems::createRoastedChestnuts);
    public static final DeferredHolder<Item, com.christmassurvival.food.WarmPetTreatItem> WARM_PET_TREAT = ITEMS.register("warm_pet_treat", ModItems::createWarmPetTreat);
    public static final DeferredHolder<Item, Item> SUGAR_COOKIE = ITEMS.register("sugar_cookie", ModItems::createSugarCookie);
    public static final DeferredHolder<Item, com.christmassurvival.food.GingerbreadManItem> GINGERBREAD_MAN = ITEMS.register("gingerbread_man", ModItems::createGingerbreadMan);
    public static final DeferredHolder<Item, Item> CLEMENTINE = ITEMS.register("clementine", ModItems::createClementine);
    public static final DeferredHolder<Item, com.christmassurvival.food.FruitcakeItem> FRUITCAKE = ITEMS.register("fruitcake", ModItems::createFruitcake);
    public static final DeferredHolder<Item, BlockItem> MILK_AND_COOKIES_PLATE_ITEM = ITEMS.register("milk_and_cookies_plate",
            () -> new BlockItem(MILK_AND_COOKIES_PLATE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> OLIVIER_SALAD = ITEMS.register("olivier_salad", ModItems::createOlivierSalad);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> HERRING_UNDER_FUR_COAT = ITEMS.register("herring_under_fur_coat", ModItems::createHerringUnderFurCoat);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> KUTIA = ITEMS.register("kutia", ModItems::createKutia);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> PRYANIKI = ITEMS.register("pryaniki", ModItems::createPryaniki);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> COZONAC = ITEMS.register("cozonac", ModItems::createCozonac);
    public static final DeferredHolder<Item, com.christmassurvival.food.BanitsaItem> BANITSA = ITEMS.register("banitsa", ModItems::createBanitsa);
    public static final DeferredHolder<Item, com.christmassurvival.food.SamovarTeaItem> SAMOVAR_TEA = ITEMS.register("samovar_tea", ModItems::createSamovarTea);
    public static final DeferredHolder<Item, BlockItem> PITKA_ITEM = ITEMS.register("pitka",
            () -> new BlockItem(PITKA.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> SAMOVAR_ITEM = ITEMS.register("samovar",
            () -> new BlockItem(SAMOVAR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> PECH_ITEM = ITEMS.register("pech",
            () -> new BlockItem(PECH.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> KAMENKA_ITEM = ITEMS.register("kamenka",
            () -> new BlockItem(KAMENKA.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> BANYA_BENCH_ITEM = ITEMS.register("banya_bench",
            () -> new BlockItem(BANYA_BENCH.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> USHAT_ITEM = ITEMS.register("ushat",
            () -> new BlockItem(USHAT.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> BANYA_DOOR_ITEM = ITEMS.register("banya_door",
            () -> new net.minecraft.world.item.DoubleHighBlockItem(BANYA_DOOR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CHIMNEY_ITEM = ITEMS.register("chimney",
            () -> new BlockItem(CHIMNEY.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> CLAY_POT = ITEMS.register("clay_pot", ModItems::createClayPot);
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> RAW_BORSCHT = ITEMS.register("raw_borscht", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> BORSCHT = ITEMS.register("borscht", ModItems::createBorscht);
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> RAW_KASHA = ITEMS.register("raw_kasha", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> KASHA = ITEMS.register("kasha", ModItems::createKasha);
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> RAW_PIROZHKI = ITEMS.register("raw_pirozhki", () -> ModItems.createPechRaw(64));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> PIROZHKI = ITEMS.register("pirozhki", ModItems::createPirozhki);
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> KARAVAI_DOUGH = ITEMS.register("karavai_dough", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> KARAVAI = ITEMS.register("karavai", ModItems::createKaravai);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> DRIED_FRUIT = ITEMS.register("dried_fruit", () -> ModItems.createDriedFruit());
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> RAW_UZVAR = ITEMS.register("raw_uzvar", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> UZVAR = ITEMS.register("uzvar", () -> ModItems.createUzvar());
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> BLINY_BATTER = ITEMS.register("bliny_batter", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> BLINY = ITEMS.register("bliny", () -> ModItems.createBliny());
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> KULICH_DOUGH = ITEMS.register("kulich_dough", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> KULICH = ITEMS.register("kulich", () -> ModItems.createKulich());
    public static final DeferredHolder<Item, com.christmassurvival.item.VenikItem> VENIK = ITEMS.register("venik", ModItems::createVenik);
    public static final DeferredHolder<Item, com.christmassurvival.item.VenikItem> OAK_VENIK = ITEMS.register("oak_venik", ModItems::createOakVenik);
    public static final DeferredHolder<Item, com.christmassurvival.item.VenikItem> NETTLE_VENIK = ITEMS.register("nettle_venik", ModItems::createNettleVenik);
    public static final DeferredHolder<Item, BlockItem> GORKA_ICE_ITEM = ITEMS.register("gorka_ice",
            () -> new BlockItem(GORKA_ICE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> GORKA_ICE_SLAB_ITEM = ITEMS.register("gorka_ice_slab",
            () -> new BlockItem(GORKA_ICE_SLAB.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> GORKA_ICE_STAIRS_ITEM = ITEMS.register("gorka_ice_stairs",
            () -> new BlockItem(GORKA_ICE_STAIRS.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.IceAugerItem> ICE_AUGER = ITEMS.register("ice_auger", ModItems::createIceAuger);
    public static final DeferredHolder<Item, com.christmassurvival.fishing.IceFishingRodItem> ICE_FISHING_ROD = ITEMS.register("ice_fishing_rod", ModItems::createIceFishingRod);
    public static final DeferredHolder<Item, com.christmassurvival.fishing.TipUpItem> TIP_UP = ITEMS.register("tip_up", ModItems::createTipUp);
    public static final DeferredHolder<Item, com.christmassurvival.fishing.FishingLureItem> MORMYSHKA = ITEMS.register("mormyshka", () -> ModItems.createLure(com.christmassurvival.fishing.FishingLure.MORMYSHKA));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.FishingLureItem> BLESNA = ITEMS.register("blesna", () -> ModItems.createLure(com.christmassurvival.fishing.FishingLure.BLESNA));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.FishingLureItem> STUKALKA = ITEMS.register("stukalka", () -> ModItems.createLure(com.christmassurvival.fishing.FishingLure.STUKALKA));
    public static final DeferredHolder<Item, BlockItem> ICE_STOOL_ITEM = ITEMS.register("ice_stool", () -> new BlockItem(ICE_STOOL.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.IceTentItem> ICE_FISHING_TENT = ITEMS.register("ice_fishing_tent", ModItems::createIceFishingTent);
    public static final DeferredHolder<Item, BlockItem> FISH_TROPHY_PLAQUE_ITEM = ITEMS.register("fish_trophy_plaque", () -> new BlockItem(FISH_TROPHY_PLAQUE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.WinterFishItem> PERCH = ITEMS.register("perch",
            () -> ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.PERCH, 2, net.minecraft.world.item.Rarity.COMMON, "tooltip.christmassurvival.perch"));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.WinterFishItem> FROST_SMELT = ITEMS.register("frost_smelt",
            () -> ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.FROST_SMELT, 1, net.minecraft.world.item.Rarity.COMMON, "tooltip.christmassurvival.frost_smelt"));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.WinterFishItem> PIKE = ITEMS.register("pike",
            () -> ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.PIKE, 3, net.minecraft.world.item.Rarity.UNCOMMON, "tooltip.christmassurvival.pike"));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.WinterFishItem> BURBOT = ITEMS.register("burbot",
            () -> ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.BURBOT, 3, net.minecraft.world.item.Rarity.UNCOMMON, "tooltip.christmassurvival.burbot"));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.WinterFishItem> STURGEON = ITEMS.register("sturgeon",
            () -> ModItems.createWinterFish(com.christmassurvival.fishing.WinterFishSpecies.STURGEON, 4, net.minecraft.world.item.Rarity.RARE, "tooltip.christmassurvival.sturgeon"));
    public static final DeferredHolder<Item, com.christmassurvival.fishing.CookedWinterFishItem> SMOKED_WINTER_FISH = ITEMS.register("smoked_winter_fish", ModItems::createSmokedWinterFish);
    public static final DeferredHolder<Item, com.christmassurvival.fishing.CookedWinterFishItem> DRIED_WINTER_FISH = ITEMS.register("dried_winter_fish", ModItems::createDriedWinterFish);
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> RAW_UKHA = ITEMS.register("raw_ukha", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> UKHA = ITEMS.register("ukha", ModItems::createUkha);
    public static final DeferredHolder<Item, Item> BLACK_CAVIAR = ITEMS.register("black_caviar", ModItems::createBlackCaviar);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> CAVIAR_BLINY = ITEMS.register("caviar_bliny", ModItems::createCaviarBliny);
    public static final DeferredHolder<Item, com.christmassurvival.food.PechRawItem> RAW_FISH_PIE = ITEMS.register("raw_fish_pie", () -> ModItems.createPechRaw(16));
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> FISH_PIE = ITEMS.register("fish_pie", ModItems::createFishPie);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> JELLIED_FISH = ITEMS.register("jellied_fish", ModItems::createJelliedFish);
    public static final DeferredHolder<Item, Item> RAW_FISH_CUTLETS = ITEMS.register("raw_fish_cutlets", ModItems::createRawFishCutlets);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> FISH_CUTLETS = ITEMS.register("fish_cutlets", ModItems::createFishCutlets);

    // === Cozy Building, Winter Craft & Survival Loops Items ===
    public static final DeferredHolder<Item, com.christmassurvival.item.CarvingChiselItem> ICE_CHISEL = ITEMS.register("ice_chisel", ModItems::createIceChisel);
    public static final DeferredHolder<Item, com.christmassurvival.item.CarvingChiselItem> SNOW_CHISEL = ITEMS.register("snow_chisel", ModItems::createSnowChisel);
    public static final DeferredHolder<Item, com.christmassurvival.item.AuroraBrushItem> AURORA_BRUSH = ITEMS.register("aurora_brush", com.christmassurvival.item.AuroraBrushItem::new);
    public static final DeferredHolder<Item, BlockItem> CARVED_ICE_LANTERN_ITEM = ITEMS.register("carved_ice_lantern", () -> new BlockItem(CARVED_ICE_LANTERN.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.WinterSculptureItem> ICE_SCULPTURE_ITEM = ITEMS.register("ice_sculpture", () -> new com.christmassurvival.item.WinterSculptureItem(ICE_SCULPTURE.get(), true, new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.WinterSculptureItem> SNOW_SCULPTURE_ITEM = ITEMS.register("snow_sculpture", () -> new com.christmassurvival.item.WinterSculptureItem(SNOW_SCULPTURE.get(), false, new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CARVED_ICE_ITEM = ITEMS.register("carved_ice", () -> new BlockItem(CARVED_ICE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, BlockItem> CARVED_SNOW_ITEM = ITEMS.register("carved_snow", () -> new BlockItem(CARVED_SNOW.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, BlockItem> CHOPPING_BLOCK_ITEM = ITEMS.register("chopping_block", () -> new BlockItem(CHOPPING_BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.FirewoodItem> SPLIT_FIREWOOD = ITEMS.register("split_firewood", ModItems::createSplitFirewood);
    public static final DeferredHolder<Item, com.christmassurvival.item.FirewoodItem> SEASONED_FIREWOOD = ITEMS.register("seasoned_firewood", ModItems::createSeasonedFirewood);
    public static final DeferredHolder<Item, com.christmassurvival.item.SkiPolesItem> SKI_POLES = ITEMS.register("ski_poles", ModItems::createSkiPoles);
    public static final DeferredHolder<Item, Item> FRIENDLY_SNOWMAN_SPAWN_EGG = ITEMS.register("friendly_snowman_spawn_egg",
            () -> new DeferredSpawnEggItem(FRIENDLY_SNOWMAN, 0xEFF7FF, 0xDF7126, new Item.Properties()));
    public static final DeferredHolder<Item, Item> WINTER_PEDDLER_SPAWN_EGG = ITEMS.register("winter_peddler_spawn_egg",
            () -> new DeferredSpawnEggItem(WINTER_PEDDLER, 0x7C1C24, 0xE2B84A, new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CLEMENTINE_SAPLING_ITEM = ITEMS.register("clementine_sapling", () -> new BlockItem(CLEMENTINE_SAPLING.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CLEMENTINE_LEAVES_ITEM = ITEMS.register("clementine_leaves", () -> new BlockItem(CLEMENTINE_LEAVES.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ICE_CELLAR_BOX_ITEM = ITEMS.register("ice_cellar_box", () -> new BlockItem(ICE_CELLAR_BOX.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> GREENHOUSE_HEATER_ITEM = ITEMS.register("greenhouse_heater", () -> new BlockItem(GREENHOUSE_HEATER.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> BRASS_GRAMOPHONE_ITEM = ITEMS.register("brass_gramophone", () -> new BlockItem(BRASS_GRAMOPHONE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_SLEIGH_WALTZ = ITEMS.register("music_roll_sleigh_waltz", () -> ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.SLEIGH_WALTZ));
    public static final DeferredHolder<Item, com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_WINTER_BELL_CAROL = ITEMS.register("music_roll_winter_bell_carol", () -> ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.WINTER_BELL_CAROL));
    public static final DeferredHolder<Item, com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_SNOWSTORM_LULLABY = ITEMS.register("music_roll_snowstorm_lullaby", () -> ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.SNOWSTORM_LULLABY));
    public static final DeferredHolder<Item, com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_HEARTH_POLKA = ITEMS.register("music_roll_hearth_polka", () -> ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.HEARTH_POLKA));
    public static final DeferredHolder<Item, com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_MIDNIGHT_CHIMES = ITEMS.register("music_roll_midnight_chimes", () -> ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.MIDNIGHT_CHIMES));
    public static final DeferredHolder<Item, com.christmassurvival.item.MusicRollItem> MUSIC_ROLL_TOY_SOLDIER_MARCH = ITEMS.register("music_roll_toy_soldier_march", () -> ModItems.createMusicRoll(com.christmassurvival.music.MusicTrack.TOY_SOLDIER_MARCH));
    public static final DeferredHolder<Item, Item> MUSIC_DISC_CHRISTMAS_SURVIVAL = ITEMS.register("music_disc_christmas_survival", ModItems::createChristmasSurvivalDisc);
    public static final DeferredHolder<Item, com.christmassurvival.item.SparklerItem> SPARKLER = ITEMS.register("sparkler", ModItems::createSparkler);
    public static final DeferredHolder<Item, com.christmassurvival.item.HandWarmerItem> HAND_WARMER = ITEMS.register("hand_warmer", ModItems::createHandWarmer);
    public static final DeferredHolder<Item, com.christmassurvival.item.ChristmasCrackerItem> CHRISTMAS_CRACKER = ITEMS.register("christmas_cracker", ModItems::createChristmasCracker);
    public static final DeferredHolder<Item, com.christmassurvival.item.PaperSkyLanternItem> PAPER_SKY_LANTERN = ITEMS.register("paper_sky_lantern", ModItems::createPaperSkyLantern);
    public static final DeferredHolder<Item, com.christmassurvival.item.HockeyStickItem> HOCKEY_STICK = ITEMS.register("hockey_stick", ModItems::createHockeyStick);
    public static final DeferredHolder<Item, com.christmassurvival.item.HockeyPuckItem> HOCKEY_PUCK_ITEM = ITEMS.register("hockey_puck", ModItems::createHockeyPuck);
    public static final DeferredHolder<Item, BlockItem> HOCKEY_GOAL_ITEM = ITEMS.register("hockey_goal", () -> new BlockItem(HOCKEY_GOAL.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> CURLING_HOUSE_ITEM = ITEMS.register("curling_house", () -> new BlockItem(CURLING_HOUSE.get(), new Item.Properties()));
    public static final DeferredHolder<Item, com.christmassurvival.item.RefereeWhistleItem> REFEREE_WHISTLE = ITEMS.register("referee_whistle", ModItems::createRefereeWhistle);
    public static final DeferredHolder<Item, com.christmassurvival.item.RinkScraperItem> RINK_SCRAPER = ITEMS.register("rink_scraper", ModItems::createRinkScraper);
    public static final DeferredHolder<Item, com.christmassurvival.item.CurlingStoneItem> CURLING_STONE_RED = ITEMS.register("curling_stone_red", () -> ModItems.createCurlingStone(0));
    public static final DeferredHolder<Item, com.christmassurvival.item.CurlingStoneItem> CURLING_STONE_BLUE = ITEMS.register("curling_stone_blue", () -> ModItems.createCurlingStone(1));
    public static final DeferredHolder<Item, com.christmassurvival.item.WishlistLetterItem> WISHLIST_LETTER = ITEMS.register("wishlist_letter", ModItems::createWishlistLetter);
    public static final DeferredHolder<Item, com.christmassurvival.item.DeniedLetterItem> DENIED_LETTER = ITEMS.register("denied_letter", ModItems::createDeniedLetter);
    public static final DeferredHolder<Item, BlockItem> FESTIVE_MAILBOX_ITEM = ITEMS.register("festive_mailbox", () -> new BlockItem(FESTIVE_MAILBOX.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> ADVENT_CALENDAR_ITEM = ITEMS.register("advent_calendar", () -> new BlockItem(ADVENT_CALENDAR.get(), new Item.Properties()));
    public static final DeferredHolder<Item, BlockItem> MASLENITSA_EFFIGY_ITEM = ITEMS.register("maslenitsa_effigy", () -> new BlockItem(MASLENITSA_EFFIGY.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> RAW_KHOLODETS = ITEMS.register("raw_kholodets", ModItems::createRawKholodets);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> KHOLODETS = ITEMS.register("kholodets", ModItems::createKholodets);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> STROGANINA = ITEMS.register("stroganina", ModItems::createStroganina);
    public static final DeferredHolder<Item, Item> PLOMBIR_MIX = ITEMS.register("plombir_mix", ModItems::createPlombirMix);
    public static final DeferredHolder<Item, com.christmassurvival.food.EasternFoodItem> PLOMBIR = ITEMS.register("plombir", ModItems::createPlombir);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DECOR_TAB = CREATIVE_TABS.register("decor",
            () -> com.christmassurvival.registry.ModCreativeTabs.buildTab(com.christmassurvival.registry.ModCreativeTabs.DECOR));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FOOD_TAB = CREATIVE_TABS.register("food",
            () -> com.christmassurvival.registry.ModCreativeTabs.buildTab(com.christmassurvival.registry.ModCreativeTabs.FOOD));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FISHING_TAB = CREATIVE_TABS.register("fishing",
            () -> com.christmassurvival.registry.ModCreativeTabs.buildTab(com.christmassurvival.registry.ModCreativeTabs.FISHING));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WEARABLES_TAB = CREATIVE_TABS.register("wearables",
            () -> com.christmassurvival.registry.ModCreativeTabs.buildTab(com.christmassurvival.registry.ModCreativeTabs.WEARABLES));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TOOLS_TAB = CREATIVE_TABS.register("tools",
            () -> com.christmassurvival.registry.ModCreativeTabs.buildTab(com.christmassurvival.registry.ModCreativeTabs.TOOLS));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GIFTS_TAB = CREATIVE_TABS.register("gifts",
            () -> com.christmassurvival.registry.ModCreativeTabs.buildTab(com.christmassurvival.registry.ModCreativeTabs.GIFTS));

    public ChristmasSurvivalNeoForge(IEventBus modBus) {
        ChristmasSurvival.init();

        ModBlocks.CHRISTMAS_STOCKING = CHRISTMAS_STOCKING;
        ModBlocks.CHRISTMAS_TREE = CHRISTMAS_TREE;
        ModBlocks.CHRISTMAS_TREE_PART = CHRISTMAS_TREE_PART;
        ModBlocks.FESTIVE_SAPLING = FESTIVE_SAPLING;
        ModBlocks.GIFT_BOX = GIFT_BOX;
        ModBlocks.PAPER_GIFT_BOX = PAPER_GIFT_BOX;
        ModBlocks.WOODEN_GIFT_BOX = WOODEN_GIFT_BOX;
        ModBlocks.IRON_GIFT_BOX = IRON_GIFT_BOX;
        ModBlocks.REINFORCED_GIFT_BOX = REINFORCED_GIFT_BOX;
        ModBlocks.CHRISTMAS_WREATH = CHRISTMAS_WREATH;
        ModBlocks.WALL_CHRISTMAS_LIGHTS = WALL_CHRISTMAS_LIGHTS;
        ModBlocks.WALL_CHRISTMAS_GARLAND = WALL_CHRISTMAS_GARLAND;
        ModBlocks.WALL_CHRISTMAS_TINSEL = WALL_CHRISTMAS_TINSEL;
        ModBlocks.WALL_FESTIVE_BOWS = WALL_FESTIVE_BOWS;
        ModBlocks.WALL_CHRISTMAS_BAUBLES = WALL_CHRISTMAS_BAUBLES;
        ModBlocks.WALL_FESTIVE_ORNAMENTS = WALL_FESTIVE_ORNAMENTS;
        ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS = WALL_SOVIET_GLASS_ORNAMENTS;
        ModBlocks.GARLAND_LIGHT_NODE = GARLAND_LIGHT_NODE;
        ModBlocks.SNOWLOGGED_BLOCK = SNOWLOGGED_BLOCK;
        ModBlocks.THIN_ICE = THIN_ICE;
        ModBlocks.LAKE_ICE = LAKE_ICE;
        ModBlocks.ICICLE = ICICLE;
        ModBlocks.MILK_AND_COOKIES_PLATE = MILK_AND_COOKIES_PLATE;
        ModBlocks.PITKA = PITKA;
        ModBlocks.SAMOVAR = SAMOVAR;
        ModBlocks.PECH = PECH;
        ModBlocks.KAMENKA = KAMENKA;
        ModBlocks.BANYA_BENCH = BANYA_BENCH;
        ModBlocks.USHAT = USHAT;
        ModBlocks.BANYA_DOOR = BANYA_DOOR;
        ModBlocks.CHIMNEY = CHIMNEY;
        ModBlocks.THERMOMETER = THERMOMETER;
        ModBlockEntities.THERMOMETER = THERMOMETER_BE;
        com.christmassurvival.registry.ModRecipeTypes.PECH = PECH_RECIPE_TYPE;
        com.christmassurvival.registry.ModRecipeTypes.PECH_SERIALIZER = PECH_RECIPE_SERIALIZER;
        com.christmassurvival.registry.ModCriteriaTriggers.WINTER_EVENT = WINTER_EVENT_TRIGGER;
        com.christmassurvival.registry.ModParticles.BANYA_STEAM = BANYA_STEAM;
        com.christmassurvival.registry.ModParticles.BANYA_SMOKE = BANYA_SMOKE;
        com.christmassurvival.registry.ModParticles.VENIK_LEAF = VENIK_LEAF;
        ModBlocks.GORKA_ICE = GORKA_ICE;
        ModBlocks.GORKA_ICE_SLAB = GORKA_ICE_SLAB;
        ModBlocks.GORKA_ICE_STAIRS = GORKA_ICE_STAIRS;
        ModBlocks.PLACED_KARAVAI = PLACED_KARAVAI;
        ModBlocks.PLACED_KULICH = PLACED_KULICH;
        ModBlocks.PLACED_COZONAC = PLACED_COZONAC;
        ModBlocks.PLACED_BANITSA = PLACED_BANITSA;
        ModBlocks.PLACED_FRUITCAKE = PLACED_FRUITCAKE;
        ModBlocks.PLACED_BLINY = PLACED_BLINY;
        ModBlocks.PLACED_OLIVIER_SALAD = PLACED_OLIVIER_SALAD;
        ModBlocks.PLACED_HERRING_UNDER_FUR_COAT = PLACED_HERRING_UNDER_FUR_COAT;
        ModBlocks.PLACED_KUTIA = PLACED_KUTIA;
        ModBlocks.PLACED_BORSCHT = PLACED_BORSCHT;
        ModBlocks.PLACED_KASHA = PLACED_KASHA;
        ModBlocks.PLACED_UZVAR = PLACED_UZVAR;
        ModBlocks.PLACED_CLAY_POT = PLACED_CLAY_POT;
        ModBlocks.PLACED_MUGS = PLACED_MUGS;
        ModBlocks.ICE_HOLE = ICE_HOLE;
        ModBlocks.ICE_STOOL = ICE_STOOL;
        ModBlocks.ICE_TENT = ICE_TENT;
        ModBlocks.ICE_TENT_PART = ICE_TENT_PART;
        ModBlocks.FISH_TROPHY_PLAQUE = FISH_TROPHY_PLAQUE;
        ModBlocks.PLACED_UKHA = PLACED_UKHA;
        ModBlocks.PLACED_CAVIAR_BLINY = PLACED_CAVIAR_BLINY;
        ModBlocks.PLACED_COOKED_FISH = PLACED_COOKED_FISH;
        ModBlocks.PLACED_FISH_PIE = PLACED_FISH_PIE;
        ModBlocks.PLACED_JELLIED_FISH = PLACED_JELLIED_FISH;
        ModBlocks.PLACED_FISH_CUTLETS = PLACED_FISH_CUTLETS;
        ModBlocks.BIRD_FEEDER = BIRD_FEEDER;
        ModBlocks.ICE_LANTERN = ICE_LANTERN;
        ModBlocks.CARVED_ICE_LANTERN = CARVED_ICE_LANTERN;
        ModBlocks.ICE_SCULPTURE = ICE_SCULPTURE;
        ModBlocks.SNOW_SCULPTURE = SNOW_SCULPTURE;
        ModBlocks.CARVED_ICE = CARVED_ICE;
        ModBlocks.CARVED_SNOW = CARVED_SNOW;
        ModBlocks.CHOPPING_BLOCK = CHOPPING_BLOCK;
        ModBlocks.FIREWOOD_PILE = FIREWOOD_PILE;
        ModBlocks.CLEMENTINE_SAPLING = CLEMENTINE_SAPLING;
        ModBlocks.CLEMENTINE_LEAVES = CLEMENTINE_LEAVES;
        ModBlocks.ICE_CELLAR_BOX = ICE_CELLAR_BOX;
        ModBlocks.ICE_CELLAR_PART = ICE_CELLAR_PART;
        ModBlocks.GREENHOUSE_HEATER = GREENHOUSE_HEATER;
        ModBlocks.BRASS_GRAMOPHONE = BRASS_GRAMOPHONE;
        ModBlocks.HOCKEY_GOAL = HOCKEY_GOAL;
        ModBlocks.CURLING_HOUSE = CURLING_HOUSE;
        ModBlocks.FESTIVE_MAILBOX = FESTIVE_MAILBOX;
        ModBlocks.ADVENT_CALENDAR = ADVENT_CALENDAR;
        ModBlocks.MASLENITSA_EFFIGY = MASLENITSA_EFFIGY;
        ModBlockEntities.BRASS_GRAMOPHONE = BRASS_GRAMOPHONE_BE;
        ModBlockEntities.HOCKEY_GOAL = HOCKEY_GOAL_BE;
        ModBlockEntities.FESTIVE_MAILBOX = FESTIVE_MAILBOX_BE;
        ModBlockEntities.ADVENT_CALENDAR = ADVENT_CALENDAR_BE;
        ModBlockEntities.MASLENITSA_EFFIGY = MASLENITSA_EFFIGY_BE;
        ModEntities.SKY_LANTERN = SKY_LANTERN;
        ModEntities.HOCKEY_PUCK = HOCKEY_PUCK;
        ModEntities.CURLING_STONE = CURLING_STONE;
        ModBlocks.PLACED_STROGANINA = PLACED_STROGANINA;
        ModBlocks.PLACED_KHOLODETS = PLACED_KHOLODETS;
        ModBlockEntities.BIRD_FEEDER = BIRD_FEEDER_BE;
        ModBlockEntities.CARVED_VOXEL = CARVED_VOXEL_BE;
        ModBlockEntities.PRESET_SCULPTURE = PRESET_SCULPTURE_BE;
        ModBlockEntities.CHOPPING_BLOCK = CHOPPING_BLOCK_BE;
        ModBlockEntities.ICE_CELLAR_BOX = ICE_CELLAR_BOX_BE;
        ModBlockEntities.ICE_CELLAR_PART = ICE_CELLAR_PART_BE;
        ModBlockEntities.GREENHOUSE_HEATER = GREENHOUSE_HEATER_BE;
        ModEntities.BULLFINCH = BULLFINCH;
        ModEntities.REINDEER = REINDEER;
        ModEntities.DOMOVOI = DOMOVOI;
        ModEntities.BANNIK = BANNIK;
        ModEntities.NUTCRACKER = NUTCRACKER;
        ModEntities.BLIZZ_WISP = BLIZZ_WISP;
        ModEntities.FRIENDLY_SNOWMAN = FRIENDLY_SNOWMAN;
        ModEntities.WINTER_PEDDLER = WINTER_PEDDLER;
        ModItems.BIRD_FEEDER = BIRD_FEEDER_ITEM;
        ModItems.FESTIVE_FEATHER = FESTIVE_FEATHER;
        ModItems.BULLFINCH_SPAWN_EGG = BULLFINCH_SPAWN_EGG;
        ModItems.SHED_ANTLER = SHED_ANTLER;
        ModItems.REINDEER_SPAWN_EGG = REINDEER_SPAWN_EGG;
        ModItems.DOMOVOI_SPAWN_EGG = DOMOVOI_SPAWN_EGG;
        ModItems.BANNIK_SPAWN_EGG = BANNIK_SPAWN_EGG;
        ModItems.WIND_UP_KEY = WIND_UP_KEY;
        ModItems.NUTCRACKER = NUTCRACKER_ITEM;
        ModItems.NUTCRACKER_SPAWN_EGG = NUTCRACKER_SPAWN_EGG;
        ModItems.ICE_LANTERN = ICE_LANTERN_ITEM;
        ModItems.FROSTLIGHT_SHARD = FROSTLIGHT_SHARD;
        ModItems.BLIZZ_WISP_SPAWN_EGG = BLIZZ_WISP_SPAWN_EGG;
        ModBlockEntities.GIFT_BOX = GIFT_BOX_BE;
        ModBlockEntities.PLAYER_GIFT_BOX = PLAYER_GIFT_BOX_BE;
        com.christmassurvival.registry.ModMenus.GIFT_PACKING = GIFT_PACKING_MENU;
        com.christmassurvival.registry.ModMenus.PECH = PECH_MENU;
        com.christmassurvival.registry.ModMenus.ROD_TACKLE = ROD_TACKLE_MENU;
        com.christmassurvival.registry.ModMenus.SCULPTING = SCULPTING_MENU;
        com.christmassurvival.registry.ModMenus.ADVENT_CALENDAR = ADVENT_CALENDAR_MENU;
        ModSounds.MUSIC_SLEIGH_WALTZ = MUSIC_SLEIGH_WALTZ;
        ModSounds.MUSIC_WINTER_BELL_CAROL = MUSIC_WINTER_BELL_CAROL;
        ModSounds.MUSIC_SNOWSTORM_LULLABY = MUSIC_SNOWSTORM_LULLABY;
        ModSounds.MUSIC_HEARTH_POLKA = MUSIC_HEARTH_POLKA;
        ModSounds.MUSIC_MIDNIGHT_CHIMES = MUSIC_MIDNIGHT_CHIMES;
        ModSounds.MUSIC_TOY_SOLDIER_MARCH = MUSIC_TOY_SOLDIER_MARCH;
        ModSounds.MUSIC_CHRISTMAS_SURVIVAL_THEME = MUSIC_CHRISTMAS_SURVIVAL_THEME;
        ModSounds.MUSIC_DISC_CHRISTMAS_SURVIVAL = MUSIC_DISC_CHRISTMAS_SURVIVAL_SOUND;
        ModBlockEntities.CHRISTMAS_TREE = CHRISTMAS_TREE_BE;
        ModBlockEntities.WALL_LIGHTS = WALL_LIGHTS_BE;
        ModBlockEntities.SNOWLOGGED = SNOWLOGGED_BE;
        ModBlockEntities.HANGING_DECOR = HANGING_DECOR_BE;
        ModBlockEntities.PITKA = PITKA_BE;
        ModBlockEntities.SAMOVAR = SAMOVAR_BE;
        ModBlockEntities.PECH = PECH_BE;
        ModBlockEntities.KAMENKA = KAMENKA_BE;
        ModBlockEntities.MUG_CLUSTER = MUG_CLUSTER_BE;
        ModBlockEntities.ICE_HOLE = ICE_HOLE_BE;
        ModBlockEntities.ICE_TENT = ICE_TENT_BE;
        ModBlockEntities.FISH_TROPHY_PLAQUE = FISH_TROPHY_PLAQUE_BE;
        ModBlockEntities.PLACED_COOKED_FISH = PLACED_COOKED_FISH_BE;
        com.christmassurvival.registry.ModEffects.HARDENED = () -> HARDENED_EFFECT;
        ModFeatures.FESTIVE_TREE = FESTIVE_TREE_FEATURE;
        ModSounds.WINTER_BREEZE_LOOP = WINTER_BREEZE_LOOP;
        ModSounds.BLIZZARD_HOWL_LOOP = BLIZZARD_HOWL_LOOP;
        ModSounds.BLIZZARD_INDOOR_LOOP = BLIZZARD_INDOOR_LOOP;
        ModSounds.BLIZZARD_GUST = BLIZZARD_GUST;
        ModSounds.WINTER_CALM_CHIME = WINTER_CALM_CHIME;
        ModSounds.SLEIGH_BELLS = SLEIGH_BELLS;
        ModSounds.SANTA_HO_HO_HO = SANTA_HO_HO_HO;
        ModEntities.EVIL_SNOWMAN = EVIL_SNOWMAN;
        ModEntities.EVIL_SNOWBALL = EVIL_SNOWBALL;
        ModEntities.KRAMPUS = KRAMPUS;
        ModEntities.THROWN_FRUITCAKE = THROWN_FRUITCAKE;
        ModEntities.DED_MOROZ = DED_MOROZ;
        ModEntities.SNEGUROCHKA = SNEGUROCHKA;
        ModEntities.SEAT = SEAT;
        ModEntities.MOROZ_TROIKA = MOROZ_TROIKA;
        com.christmassurvival.vehicle.ModVehicles.SLED = SLED;
        com.christmassurvival.vehicle.ModVehicles.SLED_ITEM = SLED_ITEM;
        com.christmassurvival.vehicle.ModVehicles.SLEIGH = SLEIGH;
        com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH = CHEST_SLEIGH;
        com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH = SANTA_SLEIGH;
        com.christmassurvival.vehicle.ModVehicles.LEDYANKA = LEDYANKA;
        com.christmassurvival.vehicle.ModVehicles.TROIKA = TROIKA;
        com.christmassurvival.vehicle.ModVehicles.SLEIGH_ITEM = SLEIGH_ITEM;
        com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH_ITEM = CHEST_SLEIGH_ITEM;
        com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH_ITEM = SANTA_SLEIGH_ITEM;
        com.christmassurvival.vehicle.ModVehicles.LEDYANKA_ITEM = LEDYANKA_ITEM;
        com.christmassurvival.vehicle.ModVehicles.TROIKA_ITEM = TROIKA_ITEM;
        ModItems.CHRISTMAS_STOCKING = CHRISTMAS_STOCKING_ITEM;
        ModItems.CHRISTMAS_WREATH = CHRISTMAS_WREATH_ITEM;
        ModItems.ICICLE = ICICLE_ITEM;
        ModItems.CHRISTMAS_TREE = CHRISTMAS_TREE_ITEM;
        ModItems.FESTIVE_SAPLING = FESTIVE_SAPLING_ITEM;
        ModItems.GIFT_BOX = GIFT_BOX_ITEM;
        ModItems.PAPER_GIFT_BOX = PAPER_GIFT_BOX_ITEM;
        ModItems.WOODEN_GIFT_BOX = WOODEN_GIFT_BOX_ITEM;
        ModItems.IRON_GIFT_BOX = IRON_GIFT_BOX_ITEM;
        ModItems.REINFORCED_GIFT_BOX = REINFORCED_GIFT_BOX_ITEM;
        ModItems.RED_WRAPPING_PAPER = RED_WRAPPING_PAPER;
        ModItems.GREEN_WRAPPING_PAPER = GREEN_WRAPPING_PAPER;
        ModItems.BLUE_WRAPPING_PAPER = BLUE_WRAPPING_PAPER;
        ModItems.GOLD_WRAPPING_PAPER = GOLD_WRAPPING_PAPER;
        ModItems.CURSED_COAL = CURSED_COAL;
        ModItems.SANTAS_LEDGER = SANTAS_LEDGER;
        ModItems.WINTER_ALMANAC = WINTER_ALMANAC;
        ModItems.CANDY_CANE = CANDY_CANE;
        ModItems.ICICLE_SWORD = ICICLE_SWORD;
        ModItems.KRAMPUS_HORN = KRAMPUS_HORN;
        ModItems.GARLAND_CONTROLLER = GARLAND_CONTROLLER;
        ModItems.FROSTBLOOM_FERTILIZER = FROSTBLOOM_FERTILIZER;
        ModItems.CHRISTMAS_BAUBLES = CHRISTMAS_BAUBLES;
        ModItems.FESTIVE_ORNAMENTS = FESTIVE_ORNAMENTS;
        ModItems.SOVIET_GLASS_ORNAMENTS = SOVIET_GLASS_ORNAMENTS;
        ModItems.SMALL_STAR = SMALL_STAR;
        ModItems.GOLDEN_STAR = GOLDEN_STAR;
        ModItems.GRAND_STAR = GRAND_STAR;
        ModItems.RED_STAR = RED_STAR;
        ModItems.CHRISTMAS_TINSEL = CHRISTMAS_TINSEL;
        ModItems.CHRISTMAS_GARLAND = CHRISTMAS_GARLAND;
        ModItems.CHRISTMAS_LIGHTS = CHRISTMAS_LIGHTS;
        ModItems.FESTIVE_BOWS = FESTIVE_BOWS;
        ModItems.WOODEN_SNOW_SHOVEL = WOODEN_SNOW_SHOVEL;
        ModItems.STONE_SNOW_SHOVEL = STONE_SNOW_SHOVEL;
        ModItems.IRON_SNOW_SHOVEL = IRON_SNOW_SHOVEL;
        ModItems.GOLDEN_SNOW_SHOVEL = GOLDEN_SNOW_SHOVEL;
        ModItems.DIAMOND_SNOW_SHOVEL = DIAMOND_SNOW_SHOVEL;
        ModItems.NETHERITE_SNOW_SHOVEL = NETHERITE_SNOW_SHOVEL;
        ModItems.EVIL_SNOWMAN_SPAWN_EGG = EVIL_SNOWMAN_SPAWN_EGG;
        ModItems.KRAMPUS_SPAWN_EGG = KRAMPUS_SPAWN_EGG;
        ModItems.DED_MOROZ_SPAWN_EGG = DED_MOROZ_SPAWN_EGG;
        ModItems.POSOKH = POSOKH;
        ModItems.UNFIRED_CLAY_MUG = UNFIRED_CLAY_MUG;
        ModItems.CERAMIC_MUG = CERAMIC_MUG;
        ModItems.HOT_COCOA = HOT_COCOA;
        ModItems.MARSHMALLOW = MARSHMALLOW;
        ModItems.MARSHMALLOW_COCOA = MARSHMALLOW_COCOA;
        ModItems.MULLED_CIDER = MULLED_CIDER;
        ModItems.PEPPERMINT_TEA = PEPPERMINT_TEA;
        ModItems.EGGNOG = EGGNOG;
        ModItems.CHESTNUT = CHESTNUT;
        ModItems.ROASTED_CHESTNUTS = ROASTED_CHESTNUTS;
        ModItems.WARM_PET_TREAT = WARM_PET_TREAT;
        ModItems.SUGAR_COOKIE = SUGAR_COOKIE;
        ModItems.GINGERBREAD_MAN = GINGERBREAD_MAN;
        ModItems.CLEMENTINE = CLEMENTINE;
        ModItems.FRUITCAKE = FRUITCAKE;
        ModItems.MILK_AND_COOKIES_PLATE = MILK_AND_COOKIES_PLATE_ITEM;
        ModItems.OLIVIER_SALAD = OLIVIER_SALAD;
        ModItems.HERRING_UNDER_FUR_COAT = HERRING_UNDER_FUR_COAT;
        ModItems.KUTIA = KUTIA;
        ModItems.PRYANIKI = PRYANIKI;
        ModItems.COZONAC = COZONAC;
        ModItems.BANITSA = BANITSA;
        ModItems.SAMOVAR_TEA = SAMOVAR_TEA;
        ModItems.PITKA = PITKA_ITEM;
        ModItems.SAMOVAR = SAMOVAR_ITEM;
        ModItems.PECH = PECH_ITEM;
        ModItems.KAMENKA = KAMENKA_ITEM;
        ModItems.BANYA_BENCH = BANYA_BENCH_ITEM;
        ModItems.USHAT = USHAT_ITEM;
        ModItems.BANYA_DOOR = BANYA_DOOR_ITEM;
        ModItems.CHIMNEY = CHIMNEY_ITEM;
        ModItems.CLAY_POT = CLAY_POT;
        ModItems.RAW_BORSCHT = RAW_BORSCHT;
        ModItems.BORSCHT = BORSCHT;
        ModItems.RAW_KASHA = RAW_KASHA;
        ModItems.KASHA = KASHA;
        ModItems.RAW_PIROZHKI = RAW_PIROZHKI;
        ModItems.PIROZHKI = PIROZHKI;
        ModItems.KARAVAI_DOUGH = KARAVAI_DOUGH;
        ModItems.KARAVAI = KARAVAI;
        ModItems.DRIED_FRUIT = DRIED_FRUIT;
        ModItems.RAW_UZVAR = RAW_UZVAR;
        ModItems.UZVAR = UZVAR;
        ModItems.BLINY_BATTER = BLINY_BATTER;
        ModItems.BLINY = BLINY;
        ModItems.KULICH_DOUGH = KULICH_DOUGH;
        ModItems.KULICH = KULICH;
        ModItems.VENIK = VENIK;
        ModItems.OAK_VENIK = OAK_VENIK;
        ModItems.NETTLE_VENIK = NETTLE_VENIK;
        ModItems.GORKA_ICE = GORKA_ICE_ITEM;
        ModItems.GORKA_ICE_SLAB = GORKA_ICE_SLAB_ITEM;
        ModItems.GORKA_ICE_STAIRS = GORKA_ICE_STAIRS_ITEM;
        ModItems.ICE_AUGER = ICE_AUGER;
        ModItems.ICE_FISHING_ROD = ICE_FISHING_ROD;
        ModItems.TIP_UP = TIP_UP;
        ModItems.MORMYSHKA = MORMYSHKA;
        ModItems.BLESNA = BLESNA;
        ModItems.STUKALKA = STUKALKA;
        ModItems.ICE_STOOL = ICE_STOOL_ITEM;
        ModItems.ICE_FISHING_TENT = ICE_FISHING_TENT;
        ModItems.FISH_TROPHY_PLAQUE = FISH_TROPHY_PLAQUE_ITEM;
        ModItems.PERCH = PERCH;
        ModItems.FROST_SMELT = FROST_SMELT;
        ModItems.PIKE = PIKE;
        ModItems.BURBOT = BURBOT;
        ModItems.STURGEON = STURGEON;
        ModItems.SMOKED_WINTER_FISH = SMOKED_WINTER_FISH;
        ModItems.DRIED_WINTER_FISH = DRIED_WINTER_FISH;
        ModItems.RAW_UKHA = RAW_UKHA;
        ModItems.UKHA = UKHA;
        ModItems.BLACK_CAVIAR = BLACK_CAVIAR;
        ModItems.CAVIAR_BLINY = CAVIAR_BLINY;
        ModItems.RAW_FISH_PIE = RAW_FISH_PIE;
        ModItems.FISH_PIE = FISH_PIE;
        ModItems.JELLIED_FISH = JELLIED_FISH;
        ModItems.RAW_FISH_CUTLETS = RAW_FISH_CUTLETS;
        ModItems.FISH_CUTLETS = FISH_CUTLETS;
        ModItems.ICE_CHISEL = ICE_CHISEL;
        ModItems.SNOW_CHISEL = SNOW_CHISEL;
        ModItems.AURORA_BRUSH = AURORA_BRUSH;
        ModItems.CARVED_ICE_LANTERN = CARVED_ICE_LANTERN_ITEM;
        ModItems.ICE_SCULPTURE = ICE_SCULPTURE_ITEM;
        ModItems.SNOW_SCULPTURE = SNOW_SCULPTURE_ITEM;
        ModItems.CARVED_ICE = CARVED_ICE_ITEM;
        ModItems.CARVED_SNOW = CARVED_SNOW_ITEM;
        ModItems.CHOPPING_BLOCK = CHOPPING_BLOCK_ITEM;
        ModItems.SPLIT_FIREWOOD = SPLIT_FIREWOOD;
        ModItems.SEASONED_FIREWOOD = SEASONED_FIREWOOD;
        ModItems.SKI_POLES = SKI_POLES;
        ModItems.FRIENDLY_SNOWMAN_SPAWN_EGG = FRIENDLY_SNOWMAN_SPAWN_EGG;
        ModItems.WINTER_PEDDLER_SPAWN_EGG = WINTER_PEDDLER_SPAWN_EGG;
        ModItems.CLEMENTINE_SAPLING = CLEMENTINE_SAPLING_ITEM;
        ModItems.CLEMENTINE_LEAVES = CLEMENTINE_LEAVES_ITEM;
        ModItems.ICE_CELLAR_BOX = ICE_CELLAR_BOX_ITEM;
        ModItems.GREENHOUSE_HEATER = GREENHOUSE_HEATER_ITEM;
        ModItems.BRASS_GRAMOPHONE = BRASS_GRAMOPHONE_ITEM;
        ModItems.MUSIC_ROLL_SLEIGH_WALTZ = MUSIC_ROLL_SLEIGH_WALTZ;
        ModItems.MUSIC_ROLL_WINTER_BELL_CAROL = MUSIC_ROLL_WINTER_BELL_CAROL;
        ModItems.MUSIC_ROLL_SNOWSTORM_LULLABY = MUSIC_ROLL_SNOWSTORM_LULLABY;
        ModItems.MUSIC_ROLL_HEARTH_POLKA = MUSIC_ROLL_HEARTH_POLKA;
        ModItems.MUSIC_ROLL_MIDNIGHT_CHIMES = MUSIC_ROLL_MIDNIGHT_CHIMES;
        ModItems.MUSIC_ROLL_TOY_SOLDIER_MARCH = MUSIC_ROLL_TOY_SOLDIER_MARCH;
        ModItems.MUSIC_DISC_CHRISTMAS_SURVIVAL = MUSIC_DISC_CHRISTMAS_SURVIVAL;
        ModItems.SPARKLER = SPARKLER;
        ModItems.HAND_WARMER = HAND_WARMER;
        ModItems.CHRISTMAS_CRACKER = CHRISTMAS_CRACKER;
        ModItems.PAPER_SKY_LANTERN = PAPER_SKY_LANTERN;
        ModItems.HOCKEY_STICK = HOCKEY_STICK;
        ModItems.HOCKEY_PUCK = HOCKEY_PUCK_ITEM;
        ModItems.HOCKEY_GOAL = HOCKEY_GOAL_ITEM;
        ModItems.CURLING_HOUSE = CURLING_HOUSE_ITEM;
        ModItems.REFEREE_WHISTLE = REFEREE_WHISTLE;
        ModItems.RINK_SCRAPER = RINK_SCRAPER;
        ModItems.CURLING_STONE_RED = CURLING_STONE_RED;
        ModItems.CURLING_STONE_BLUE = CURLING_STONE_BLUE;
        ModItems.WISHLIST_LETTER = WISHLIST_LETTER;
        ModItems.DENIED_LETTER = DENIED_LETTER;
        ModItems.FESTIVE_MAILBOX = FESTIVE_MAILBOX_ITEM;
        ModItems.ADVENT_CALENDAR = ADVENT_CALENDAR_ITEM;
        ModItems.MASLENITSA_EFFIGY = MASLENITSA_EFFIGY_ITEM;
        ModItems.RAW_KHOLODETS = RAW_KHOLODETS;
        ModItems.KHOLODETS = KHOLODETS;
        ModItems.STROGANINA = STROGANINA;
        ModItems.PLOMBIR_MIX = PLOMBIR_MIX;
        ModItems.PLOMBIR = PLOMBIR;

        NeoForgeWearables.register(modBus, ITEMS);

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        RECIPE_TYPES.register(modBus);
        TRIGGER_TYPES.register(modBus);
        MOB_EFFECTS.register(modBus);
        ENTITIES.register(modBus);
        FEATURES.register(modBus);

        // === Structures ===
        var structures = DeferredRegister.create(Registries.STRUCTURE_TYPE, ChristmasSurvival.MOD_ID);
        var pieces = DeferredRegister.create(Registries.STRUCTURE_PIECE, ChristmasSurvival.MOD_ID);
        structures.register(ModStructures.ID, () -> ModStructures.TYPE);
        pieces.register(ModStructures.ID, () -> ModStructures.PIECE);
        structures.register(modBus);
        pieces.register(modBus);

        SOUNDS.register(modBus);
        PARTICLES.register(modBus);
        CREATIVE_TABS.register(modBus);
        MENUS.register(modBus);

        modBus.addListener(this::registerAttributes);
        modBus.addListener(this::registerSpawnPlacements);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            if (Services.PLATFORM.isModLoaded("accessories")) {
                com.christmassurvival.compat.accessories.AccessoriesCompat.init();
            }
        }));
        modBus.addListener(this::registerPayloads);

        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(this::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(this::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(this::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener(this::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(this::onPlayerWakeUp);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                com.christmassurvival.garland.GarlandManager.syncAllToPlayer(sp);
                com.christmassurvival.thermal.ThermalManager.syncPlayerOnJoin(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel sl) {
                com.christmassurvival.garland.GarlandManager.tickServer(sl);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> {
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
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.ServerChatEvent e) -> {
            ServerPlayer sender = e.getPlayer();
            String raw = e.getRawText();
            if (sender.getServer() != null) {
                sender.getServer().execute(() -> com.christmassurvival.chat.ChatHooks.onChat(sender, raw));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                com.christmassurvival.karma.KarmaTierSync.onLeave(sp);
                com.christmassurvival.wearable.WearableEffects.onLeave(sp);
                com.christmassurvival.garland.GarlandManager.onPlayerDisconnect(sp);
                com.christmassurvival.thermal.ThermalManager.onLeave(sp);
                com.christmassurvival.food.SamovarTeaBonus.onLeave(sp);
                com.christmassurvival.entity.moroz.MorozFreezeManager.thaw(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener(this::onFurnaceFuel);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            net.minecraft.world.InteractionResult res = com.christmassurvival.block.GorkaIceBuilder.onUseBlock(
                    e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
            if (res == net.minecraft.world.InteractionResult.PASS) {
                res = com.christmassurvival.entity.wildlife.FriendlySnowmanBuilder.onUseBlock(
                        e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
            }
            if (res != net.minecraft.world.InteractionResult.PASS) {
                e.setCancellationResult(res);
                e.setCanceled(true);
            }
        });
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(EVIL_SNOWMAN.get(), EvilSnowmanEntity.createAttributes().build());
        event.put(KRAMPUS.get(), KrampusEntity.createAttributes().build());
        event.put(DED_MOROZ.get(), com.christmassurvival.entity.moroz.DedMorozEntity.createAttributes().build());
        event.put(SNEGUROCHKA.get(), com.christmassurvival.entity.moroz.SnegurochkaEntity.createAttributes().build());
        event.put(BULLFINCH.get(), com.christmassurvival.entity.wildlife.BullfinchEntity.createAttributes().build());
        event.put(REINDEER.get(), com.christmassurvival.entity.wildlife.WildReindeerEntity.createAttributes().build());
        event.put(DOMOVOI.get(), com.christmassurvival.entity.wildlife.HearthSpiritEntity.createAttributes().build());
        event.put(BANNIK.get(), com.christmassurvival.entity.wildlife.HearthSpiritEntity.createAttributes().build());
        event.put(NUTCRACKER.get(), com.christmassurvival.entity.wildlife.NutcrackerEntity.createAttributes().build());
        event.put(BLIZZ_WISP.get(), com.christmassurvival.entity.wildlife.BlizzWispEntity.createAttributes().build());
        event.put(FRIENDLY_SNOWMAN.get(), com.christmassurvival.entity.wildlife.FriendlySnowmanEntity.createAttributes().build());
        event.put(WINTER_PEDDLER.get(), com.christmassurvival.entity.WinterPeddlerEntity.createAttributes().build());
    }

    private void registerSpawnPlacements(net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) {
        event.register(BULLFINCH.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.christmassurvival.entity.wildlife.BullfinchEntity::checkBullfinchSpawnRules,
                net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(REINDEER.get(),
                net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                com.christmassurvival.entity.wildlife.WildReindeerEntity::checkReindeerSpawnRules,
                net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(SniperGlintPayload.TYPE, SniperGlintPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSniperGlint(payload));
        registrar.playToClient(com.christmassurvival.network.SyncKarmaTiersPayload.TYPE, com.christmassurvival.network.SyncKarmaTiersPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncKarmaTiers(payload));
        registrar.playToClient(SyncLedgerPayload.TYPE, SyncLedgerPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncLedger(payload));
        registrar.playToClient(SyncTreeGuiPayload.TYPE, SyncTreeGuiPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncTreeGui(payload));
        registrar.playToClient(SyncSeasonStatePayload.TYPE, SyncSeasonStatePayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncSeasonState(payload));
        registrar.playToClient(com.christmassurvival.network.SyncBanyaPayload.TYPE, com.christmassurvival.network.SyncBanyaPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncBanya(payload));
        registrar.playToClient(com.christmassurvival.network.SyncThermalStatePayload.TYPE, com.christmassurvival.network.SyncThermalStatePayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncThermalState(payload));
        registrar.playToClient(com.christmassurvival.network.SyncAirTempPayload.TYPE, com.christmassurvival.network.SyncAirTempPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncAirTemp(payload));
        registrar.playToClient(com.christmassurvival.network.SyncFrozenMobPayload.TYPE, com.christmassurvival.network.SyncFrozenMobPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncFrozenMob(payload));
        registrar.playToClient(com.christmassurvival.network.YolkaShowPayload.TYPE, com.christmassurvival.network.YolkaShowPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleYolkaShow(payload));

        registrar.playToClient(com.christmassurvival.network.SyncLightGroupsPayload.TYPE, com.christmassurvival.network.SyncLightGroupsPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncLightGroups(payload));
        registrar.playToClient(com.christmassurvival.network.LightPasswordPromptPayload.TYPE, com.christmassurvival.network.LightPasswordPromptPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleLightPasswordPrompt(payload));
        registrar.playToClient(com.christmassurvival.network.OpenLightControllerPayload.TYPE, com.christmassurvival.network.OpenLightControllerPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleOpenLightController(payload));
        registrar.playToClient(com.christmassurvival.network.SyncGarlandSpansPayload.TYPE, com.christmassurvival.network.SyncGarlandSpansPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncGarlandSpans(payload));
        registrar.playToClient(com.christmassurvival.network.SyncPendingAnchorPayload.TYPE, com.christmassurvival.network.SyncPendingAnchorPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncPendingAnchor(payload));
        registrar.playToServer(com.christmassurvival.network.GarlandActionPayload.TYPE, com.christmassurvival.network.GarlandActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ServerPacketHandlers.handleGarlandAction(sp, payload);
                }));
        registrar.playToServer(com.christmassurvival.network.UpdateLightGroupPayload.TYPE, com.christmassurvival.network.UpdateLightGroupPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ServerPacketHandlers.handleUpdateLightGroup(sp, payload);
                }));
        registrar.playToServer(com.christmassurvival.network.LinkWithPasswordPayload.TYPE, com.christmassurvival.network.LinkWithPasswordPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ServerPacketHandlers.handleLinkWithPassword(sp, payload);
                }));
        registrar.playToServer(com.christmassurvival.network.SledInputPayload.TYPE, com.christmassurvival.network.SledInputPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) com.christmassurvival.vehicle.SledEntity.onInputPacket(sp, payload.bits());
                }));
        registrar.playToServer(com.christmassurvival.network.SledCrashPayload.TYPE, com.christmassurvival.network.SledCrashPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) com.christmassurvival.vehicle.SledEntity.onCrashPacket(sp, payload.lostSpeed());
                }));
        registrar.playToServer(com.christmassurvival.network.OpenSackPayload.TYPE, com.christmassurvival.network.OpenSackPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) com.christmassurvival.wearable.SantasSack.openWorn(sp);
                }));
        registrar.playToServer(RemoveTreeDecorationPayload.TYPE, RemoveTreeDecorationPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        ServerPacketHandlers.handleRemoveTreeDecoration(sp, payload);
                    }
                }));
        registrar.playToServer(com.christmassurvival.network.SealGiftPayload.TYPE, com.christmassurvival.network.SealGiftPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        ServerPacketHandlers.handleSealGift(sp, payload);
                    }
                }));
        registrar.playToServer(com.christmassurvival.network.SaveGiftDraftPayload.TYPE, com.christmassurvival.network.SaveGiftDraftPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        ServerPacketHandlers.handleSaveGiftDraft(sp, payload);
                    }
                }));
        registrar.playToClient(com.christmassurvival.network.SyncIceFishingPayload.TYPE, com.christmassurvival.network.SyncIceFishingPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncIceFishing(payload));
        registrar.playToServer(com.christmassurvival.network.IceFishingReelPayload.TYPE, com.christmassurvival.network.IceFishingReelPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        ServerPacketHandlers.handleIceFishingReel(sp, payload);
                    }
                }));
        registrar.playToServer(com.christmassurvival.network.SelectSculpturePayload.TYPE, com.christmassurvival.network.SelectSculpturePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        ServerPacketHandlers.handleSelectSculpture(sp, payload);
                    }
                }));
        registrar.playToServer(com.christmassurvival.network.SelectPaintPayload.TYPE, com.christmassurvival.network.SelectPaintPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) payload.handle(sp);
                }));
        registrar.playToServer(com.christmassurvival.network.CarveVoxelPayload.TYPE, com.christmassurvival.network.CarveVoxelPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) {
                        com.christmassurvival.item.CarvingChiselItem.applyServerCarve(sp, payload);
                    }
                }));
        registrar.playToClient(com.christmassurvival.network.SyncMusicShowPayload.TYPE, com.christmassurvival.network.SyncMusicShowPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncMusicShow(payload));
        registrar.playToClient(com.christmassurvival.network.SyncAdventCalendarPayload.TYPE, com.christmassurvival.network.SyncAdventCalendarPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncAdventCalendar(payload));
        registrar.playToClient(com.christmassurvival.network.SyncCelebrationPayload.TYPE, com.christmassurvival.network.SyncCelebrationPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncCelebration(payload));
        registrar.playToServer(com.christmassurvival.network.SaveWishlistLetterPayload.TYPE, com.christmassurvival.network.SaveWishlistLetterPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ServerPacketHandlers.handleSaveWishlistLetter(sp, payload);
                }));
        registrar.playToServer(com.christmassurvival.network.AdventCalendarActionPayload.TYPE, com.christmassurvival.network.AdventCalendarActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) ServerPacketHandlers.handleAdventCalendarAction(sp, payload);
                }));
        registrar.playToClient(com.christmassurvival.network.SyncSportsMatchPayload.TYPE, com.christmassurvival.network.SyncSportsMatchPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPacketHandlers.handleSyncSportsMatch(payload));
        registrar.playToServer(com.christmassurvival.network.SportsMatchActionPayload.TYPE, com.christmassurvival.network.SportsMatchActionPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) com.christmassurvival.sports.SportsMatchManager.handleAction(sp, payload.actionId());
                }));
        registrar.playToServer(com.christmassurvival.network.HockeyStickSwingPayload.TYPE, com.christmassurvival.network.HockeyStickSwingPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp) com.christmassurvival.item.HockeyStickItem.tryShootPuck(sp.level(), sp, payload.slapshot());
                }));
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        NaughtyCommand.register(event.getDispatcher());
        com.christmassurvival.command.MorozCommand.register(event.getDispatcher());
    }

    private void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel serverLevel && event.getPlayer() instanceof ServerPlayer serverPlayer) {
            SurveillanceTracker.onBlockBroken(serverPlayer, serverLevel, event.getPos(), event.getState());
        }
    }

    private void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer deadPlayer) {
            com.christmassurvival.entity.moroz.MorozFreezeManager.thaw(deadPlayer);
        }
        ServerPlayer killer = null;
        if (event.getSource().getEntity() instanceof ServerPlayer sp) {
            killer = sp;
        } else if (event.getEntity().getKillCredit() instanceof ServerPlayer sp) {
            killer = sp;
        }
        if (killer != null) {
            SurveillanceTracker.onEntityKilled(killer, event.getEntity());
        }
    }

    private void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof ServerPlayer attacker) {
            SurveillanceTracker.onEntityHurt(attacker, event.getEntity());
        }
    }

    private void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        net.minecraft.world.InteractionResult food = com.christmassurvival.food.FoodEntityInteraction.onInteract(
                event.getEntity(), event.getHand(), event.getTarget());
        if (food != net.minecraft.world.InteractionResult.PASS) {
            event.setCancellationResult(food);
            event.setCanceled(true);
            return;
        }
        net.minecraft.world.InteractionResult gift = com.christmassurvival.gift.GiftEntityInteraction.onInteract(
                event.getEntity(), event.getHand(), event.getTarget());
        if (gift != net.minecraft.world.InteractionResult.PASS) {
            event.setCancellationResult(gift);
            event.setCanceled(true);
            return;
        }
        net.minecraft.world.InteractionResult gear = com.christmassurvival.wearable.PetGear.onInteract(
                event.getEntity(), event.getHand(), event.getTarget());
        if (gear != net.minecraft.world.InteractionResult.PASS) {
            event.setCancellationResult(gear);
            event.setCanceled(true);
            return;
        }
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
            SurveillanceTracker.onInteractEntity(serverPlayer, event.getTarget(), event.getItemStack());
        }
    }

    private void onServerTick(ServerTickEvent.Post event) {
        SurveillanceTracker.onServerTick(event.getServer());
        ChristmasSeasonManager.onServerTick(event.getServer());
        com.christmassurvival.season.MorozVisitManager.tickServer(event.getServer());
        com.christmassurvival.entity.moroz.MorozFreezeManager.tickServer(event.getServer());
        com.christmassurvival.fishing.IceFishingManager.onServerTick(event.getServer());
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            com.christmassurvival.entity.moroz.MorozFreezeManager.thaw(sp);
            ChristmasSeason.syncToPlayer(sp);
            com.christmassurvival.lights.LightNetwork.syncAll(sp);
            com.christmassurvival.karma.KarmaTierSync.onJoin(sp);
            com.christmassurvival.garland.GarlandManager.syncAllToPlayer(sp);
            com.christmassurvival.thermal.ThermalManager.syncPlayerOnJoin(sp);
            if (sp.getServer() != null) {
                com.christmassurvival.season.WinterPrelude.onPlayerJoin(sp,
                        com.christmassurvival.karma.NaughtyListSavedData.get(sp.getServer()));
            }
        }
    }

    private void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            DeliveryManager.onPlayerTick(serverPlayer);
            com.christmassurvival.wearable.WearableEffects.onPlayerTick(serverPlayer);
        }
    }

    private void onPlayerWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            DeliveryManager.onPlayerWakeUp(serverPlayer);
        }
    }

    private void onFurnaceFuel(FurnaceFuelBurnTimeEvent event) {
        if (event.getItemStack().is(CURSED_COAL.get())) {
            event.setBurnTime(1600);
        } else if (event.getItemStack().is(SPLIT_FIREWOOD.get())) {
            event.setBurnTime(350);
        } else if (event.getItemStack().is(SEASONED_FIREWOOD.get())) {
            event.setBurnTime(550);
        }
    }
}

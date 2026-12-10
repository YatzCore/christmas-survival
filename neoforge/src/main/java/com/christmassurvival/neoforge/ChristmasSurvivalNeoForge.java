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
        ModBlockEntities.GIFT_BOX = GIFT_BOX_BE;
        ModBlockEntities.PLAYER_GIFT_BOX = PLAYER_GIFT_BOX_BE;
        com.christmassurvival.registry.ModMenus.GIFT_PACKING = GIFT_PACKING_MENU;
        com.christmassurvival.registry.ModMenus.PECH = PECH_MENU;
        com.christmassurvival.registry.ModMenus.ROD_TACKLE = ROD_TACKLE_MENU;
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

        NeoForgeWearables.register(modBus, ITEMS);

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        RECIPE_TYPES.register(modBus);
        MOB_EFFECTS.register(modBus);
        ENTITIES.register(modBus);
        FEATURES.register(modBus);
        SOUNDS.register(modBus);
        PARTICLES.register(modBus);
        CREATIVE_TABS.register(modBus);
        MENUS.register(modBus);

        modBus.addListener(this::registerAttributes);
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
        }
    }
}

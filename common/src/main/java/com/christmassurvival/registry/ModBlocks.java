package com.christmassurvival.registry;

import com.christmassurvival.block.LightPower;

import com.christmassurvival.block.ChristmasStockingBlock;
import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.block.FestiveSaplingBlock;
import com.christmassurvival.block.GarlandLightNodeBlock;
import com.christmassurvival.block.GiftBoxBlock;
import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.MilkAndCookiesPlateBlock;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.block.WallLightsBlock;
import com.christmassurvival.block.WallStrandBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Supplier;

public final class ModBlocks {
    public static Supplier<ChristmasStockingBlock> CHRISTMAS_STOCKING;
    public static Supplier<ChristmasTreeBlock> CHRISTMAS_TREE;
    public static Supplier<ChristmasTreePartBlock> CHRISTMAS_TREE_PART;
    public static Supplier<FestiveSaplingBlock> FESTIVE_SAPLING;
    public static Supplier<GiftBoxBlock> GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxBlock> PAPER_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxBlock> WOODEN_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxBlock> IRON_GIFT_BOX;
    public static Supplier<com.christmassurvival.gift.PlayerGiftBoxBlock> REINFORCED_GIFT_BOX;

    // Wall-mounted holiday decorations
    public static Supplier<WallDecorBlock> CHRISTMAS_WREATH;
    public static Supplier<WallLightsBlock> WALL_CHRISTMAS_LIGHTS;
    public static Supplier<WallStrandBlock> WALL_CHRISTMAS_GARLAND;
    public static Supplier<WallStrandBlock> WALL_CHRISTMAS_TINSEL;
    public static Supplier<WallDecorBlock> WALL_FESTIVE_BOWS;
    public static Supplier<WallDecorBlock> WALL_CHRISTMAS_BAUBLES;
    public static Supplier<WallDecorBlock> WALL_FESTIVE_ORNAMENTS;
    public static Supplier<WallDecorBlock> WALL_SOVIET_GLASS_ORNAMENTS;
    public static Supplier<GarlandLightNodeBlock> GARLAND_LIGHT_NODE;

    // Realistic Snow & Ice Physics blocks
    public static Supplier<SnowloggedBlock> SNOWLOGGED_BLOCK;
    public static Supplier<ThinIceBlock> THIN_ICE;
    public static Supplier<LakeIceBlock> LAKE_ICE;
    public static Supplier<IcicleBlock> ICICLE;
    public static Supplier<MilkAndCookiesPlateBlock> MILK_AND_COOKIES_PLATE;

    // Eastern European Food, Samovar & Pech
    public static Supplier<com.christmassurvival.block.PitkaBlock> PITKA;
    public static Supplier<com.christmassurvival.block.SamovarBlock> SAMOVAR;
    public static Supplier<com.christmassurvival.block.PechBlock> PECH;
    public static Supplier<com.christmassurvival.block.KamenkaBlock> KAMENKA;
    public static Supplier<com.christmassurvival.block.BanyaBenchBlock> BANYA_BENCH;
    public static Supplier<com.christmassurvival.block.UshatBlock> USHAT;
    public static Supplier<com.christmassurvival.block.BanyaDoorBlock> BANYA_DOOR;
    public static Supplier<com.christmassurvival.block.ChimneyBlock> CHIMNEY;
    public static Supplier<com.christmassurvival.block.GorkaIceBlock> GORKA_ICE;
    public static Supplier<com.christmassurvival.block.GorkaIceSlabBlock> GORKA_ICE_SLAB;
    public static Supplier<com.christmassurvival.block.GorkaIceStairsBlock> GORKA_ICE_STAIRS;

    // Placeable festive foods & vessels
    public static Supplier<com.christmassurvival.block.PlacedLoafBlock> PLACED_KARAVAI;
    public static Supplier<com.christmassurvival.block.PlacedLoafBlock> PLACED_KULICH;
    public static Supplier<com.christmassurvival.block.PlacedLoafBlock> PLACED_COZONAC;
    public static Supplier<com.christmassurvival.block.PlacedLoafBlock> PLACED_BANITSA;
    public static Supplier<com.christmassurvival.block.PlacedLoafBlock> PLACED_FRUITCAKE;
    public static Supplier<com.christmassurvival.block.PlacedBlinyBlock> PLACED_BLINY;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_OLIVIER_SALAD;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_HERRING_UNDER_FUR_COAT;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_KUTIA;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_BORSCHT;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_KASHA;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_UZVAR;
    public static Supplier<com.christmassurvival.block.PlacedClayPotBlock> PLACED_CLAY_POT;
    public static Supplier<com.christmassurvival.block.MugClusterBlock> PLACED_MUGS;

    // Winter Ice Fishing blocks
    public static Supplier<com.christmassurvival.fishing.IceHoleBlock> ICE_HOLE;
    public static Supplier<com.christmassurvival.fishing.IceStoolBlock> ICE_STOOL;
    public static Supplier<com.christmassurvival.fishing.IceTentBlock> ICE_TENT;
    public static Supplier<com.christmassurvival.fishing.IceTentPartBlock> ICE_TENT_PART;
    public static Supplier<com.christmassurvival.fishing.FishTrophyPlaqueBlock> FISH_TROPHY_PLAQUE;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_UKHA;
    public static Supplier<com.christmassurvival.block.PlacedBlinyBlock> PLACED_CAVIAR_BLINY;
    public static Supplier<com.christmassurvival.fishing.PlacedCookedFishBlock> PLACED_COOKED_FISH;
    public static Supplier<com.christmassurvival.block.PlacedLoafBlock> PLACED_FISH_PIE;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_JELLIED_FISH;
    public static Supplier<com.christmassurvival.block.PlacedBlinyBlock> PLACED_FISH_CUTLETS;

    // Living Winter Wildlife
    public static Supplier<com.christmassurvival.block.BirdFeederBlock> BIRD_FEEDER;
    public static Supplier<com.christmassurvival.block.IceLanternBlock> ICE_LANTERN;

    // Cozy Building, Winter Craft & Survival Loops
    public static Supplier<com.christmassurvival.block.CarvedIceLanternBlock> CARVED_ICE_LANTERN;
    public static Supplier<com.christmassurvival.block.WinterSculptureBlock> ICE_SCULPTURE;
    public static Supplier<com.christmassurvival.block.WinterSculptureBlock> SNOW_SCULPTURE;
    public static Supplier<com.christmassurvival.block.CarvedVoxelBlock> CARVED_ICE;
    public static Supplier<com.christmassurvival.block.CarvedVoxelBlock> CARVED_SNOW;
    public static Supplier<com.christmassurvival.block.ChoppingBlock> CHOPPING_BLOCK;
    public static Supplier<com.christmassurvival.block.FirewoodPileBlock> FIREWOOD_PILE;
    public static Supplier<com.christmassurvival.block.ClementineSaplingBlock> CLEMENTINE_SAPLING;
    public static Supplier<com.christmassurvival.block.ClementineLeavesBlock> CLEMENTINE_LEAVES;
    public static Supplier<com.christmassurvival.block.IceCellarBoxBlock> ICE_CELLAR_BOX;
    public static Supplier<com.christmassurvival.block.IceCellarPartBlock> ICE_CELLAR_PART;
    public static Supplier<com.christmassurvival.block.GreenhouseHeaterBlock> GREENHOUSE_HEATER;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_STROGANINA;
    public static Supplier<com.christmassurvival.block.PlacedDishBlock> PLACED_KHOLODETS;

    // Pillar IV: Festive Rituals, Sports & Correspondence
    public static Supplier<com.christmassurvival.block.BrassGramophoneBlock> BRASS_GRAMOPHONE;
    public static Supplier<com.christmassurvival.block.HockeyGoalBlock> HOCKEY_GOAL;
    public static Supplier<com.christmassurvival.block.CurlingHouseBlock> CURLING_HOUSE;
    public static Supplier<com.christmassurvival.block.FestiveMailboxBlock> FESTIVE_MAILBOX;
    public static Supplier<com.christmassurvival.block.AdventCalendarBlock> ADVENT_CALENDAR;
    public static Supplier<com.christmassurvival.block.MaslenitsaEffigyBlock> MASLENITSA_EFFIGY;

    public static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, com.christmassurvival.ChristmasSurvival.id("heat_sources"));

    private ModBlocks() {}

    public static ChristmasStockingBlock createStocking() {
        return new ChristmasStockingBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(0.5f)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .noCollission());
    }

    public static ChristmasTreeBlock createChristmasTree() {
        return new ChristmasTreeBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GREEN)
                .strength(1.5f)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .lightLevel(state -> treeLight(state.getValue(ChristmasTreeBlock.LIT), state.getValue(LightPower.PROPERTY))));
    }

    public static ChristmasTreePartBlock createChristmasTreePart() {
        return new ChristmasTreePartBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GREEN)
                .strength(1.5f)
                .sound(SoundType.GRASS)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK)
                .lightLevel(state -> treeLight(state.getValue(ChristmasTreePartBlock.LIT), state.getValue(LightPower.PROPERTY))));
    }

    public static FestiveSaplingBlock createFestiveSapling() {
        return new FestiveSaplingBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollission()
                .instabreak()
                .sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY));
    }

    public static GiftBoxBlock createGiftBox() {
        return new GiftBoxBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(0.6f)
                .sound(SoundType.WOOL)
                .noOcclusion());
    }

    public static com.christmassurvival.gift.PlayerGiftBoxBlock createPlayerGiftBox(com.christmassurvival.gift.GiftBoxTier tier) {
        BlockBehaviour.Properties props = switch (tier) {
            case PAPER -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED).strength(0.5f).sound(SoundType.WOOL).noOcclusion();
            case WOODEN -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD).noOcclusion();
            case IRON -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).strength(2.0f, 6.0f).sound(SoundType.METAL).noOcclusion();
            case REINFORCED -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK).strength(3.5f, 1200.0f).sound(SoundType.NETHERITE_BLOCK).noOcclusion();
        };
        return new com.christmassurvival.gift.PlayerGiftBoxBlock(tier, props);
    }

    public static WallDecorBlock createChristmasWreath() {
        return new WallDecorBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GREEN)
                .strength(0.4f)
                .sound(SoundType.GRASS)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY));
    }

    public static WallLightsBlock createWallLights() {
        return new WallLightsBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .strength(0.2f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .noCollission()
                .lightLevel(state -> switch (state.getValue(LightPower.PROPERTY)) { case OFF -> 0; case DIM -> 7; case FULL -> 12; })
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.CHRISTMAS_LIGHTS.get());
    }

    public static WallStrandBlock createWallGarland() {
        return new WallStrandBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GREEN)
                .strength(0.3f)
                .sound(SoundType.GRASS)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.CHRISTMAS_GARLAND.get());
    }

    public static WallStrandBlock createWallTinsel() {
        return new WallStrandBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.SNOW)
                .strength(0.2f)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.CHRISTMAS_TINSEL.get());
    }

    public static WallDecorBlock createWallBows() {
        return new WallDecorBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(0.3f)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.FESTIVE_BOWS.get());
    }

    public static WallDecorBlock createWallBaubles() {
        return new WallDecorBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(0.25f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.CHRISTMAS_BAUBLES.get());
    }

    public static WallDecorBlock createWallOrnaments() {
        return new WallDecorBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .strength(0.3f)
                .sound(SoundType.AMETHYST)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.FESTIVE_ORNAMENTS.get());
    }

    public static WallDecorBlock createWallSovietOrnaments() {
        return new WallDecorBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(0.3f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY))
                .withPickItem(() -> ModItems.SOVIET_GLASS_ORNAMENTS.get());
    }

    public static GarlandLightNodeBlock createGarlandLightNode() {
        return new GarlandLightNodeBlock(BlockBehaviour.Properties.of()
                .replaceable()
                .noCollission()
                .noOcclusion()
                .noLootTable()
                .lightLevel(state -> switch (state.getValue(LightPower.PROPERTY)) { case OFF -> 0; case DIM -> 7; case FULL -> 12; })
                .pushReaction(PushReaction.DESTROY));
    }

    public static SnowloggedBlock createSnowloggedBlock() {
        return new SnowloggedBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.SNOW)
                .strength(0.15f)
                .sound(SoundType.SNOW)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY));
    }

    public static ThinIceBlock createThinIce() {
        return new ThinIceBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .friction(0.985f)
                .strength(0.25f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .isRedstoneConductor((s, g, p) -> false)
                .isSuffocating((s, g, p) -> false)
                .isViewBlocking((s, g, p) -> false));
    }

    public static LakeIceBlock createLakeIce() {
        return new LakeIceBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ICE));
    }

    public static IcicleBlock createIcicle() {
        return new IcicleBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(0.25f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .noCollission()
                .pushReaction(PushReaction.DESTROY));
    }

    public static MilkAndCookiesPlateBlock createMilkAndCookiesPlate() {
        return new MilkAndCookiesPlateBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.QUARTZ)
                .strength(0.35f)
                .sound(SoundType.DECORATED_POT)
                .noOcclusion());
    }

    public static com.christmassurvival.block.PitkaBlock createPitka() {
        return new com.christmassurvival.block.PitkaBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_ORANGE)
                .strength(0.4f)
                .sound(SoundType.WOOL)
                .noOcclusion());
    }

    public static com.christmassurvival.block.SamovarBlock createSamovar() {
        return new com.christmassurvival.block.SamovarBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .strength(1.5f)
                .sound(SoundType.METAL)
                .lightLevel(state -> state.getValue(com.christmassurvival.block.SamovarBlock.LIT) ? 8 : 0)
                .noOcclusion());
    }

    public static com.christmassurvival.block.PechBlock createPech() {
        return new com.christmassurvival.block.PechBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.QUARTZ)
                .strength(2.5f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel(com.christmassurvival.block.PechBlock::lightLevel)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                .noOcclusion());
    }

    public static Supplier<com.christmassurvival.block.ThermometerBlock> THERMOMETER;

    public static com.christmassurvival.block.ThermometerBlock createThermometer() {
        return new com.christmassurvival.block.ThermometerBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.SNOW)
                .strength(0.3f)
                .sound(SoundType.GLASS)
                .noCollission()
                .noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }

    public static com.christmassurvival.block.ChimneyBlock createChimney() {
        return new com.christmassurvival.block.ChimneyBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(2.0f, 6.0f)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .randomTicks()
                .sound(SoundType.STONE));
    }

    public static com.christmassurvival.block.BanyaBenchBlock createBanyaBench() {
        return new com.christmassurvival.block.BanyaBenchBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.SAND)
                .strength(2.0f, 3.0f)
                .sound(SoundType.WOOD)
                .ignitedByLava()
                .noOcclusion());
    }

    public static com.christmassurvival.block.UshatBlock createUshat() {
        return new com.christmassurvival.block.UshatBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.5f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    public static com.christmassurvival.block.BanyaDoorBlock createBanyaDoor() {
        return new com.christmassurvival.block.BanyaDoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.BIRCH,
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.SAND)
                        .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                        .strength(3.0f)
                        .noOcclusion()
                        .ignitedByLava()
                        .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }

    public static com.christmassurvival.block.KamenkaBlock createKamenka() {
        return new com.christmassurvival.block.KamenkaBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(2.5f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel(state -> state.getValue(com.christmassurvival.block.KamenkaBlock.LIT) ? 11 : 0)
                .noOcclusion());
    }

    private static BlockBehaviour.Properties gorkaProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .friction(0.985f)
                .strength(0.5f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .isViewBlocking((s, g, p) -> false);
    }

    public static com.christmassurvival.block.GorkaIceBlock createGorkaIce() {
        return new com.christmassurvival.block.GorkaIceBlock(gorkaProperties());
    }

    public static com.christmassurvival.block.GorkaIceSlabBlock createGorkaIceSlab() {
        return new com.christmassurvival.block.GorkaIceSlabBlock(gorkaProperties());
    }

    public static com.christmassurvival.block.GorkaIceStairsBlock createGorkaIceStairs() {
        return new com.christmassurvival.block.GorkaIceStairsBlock(GORKA_ICE.get().defaultBlockState(), gorkaProperties());
    }

    // ---- Placeable festive foods & vessels ----

    private static BlockBehaviour.Properties loafProps(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(0.35f)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties ceramicProps(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(0.35f)
                .sound(SoundType.DECORATED_POT)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties bowlProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(0.35f)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
    }

    private static final net.minecraft.world.phys.shapes.VoxelShape[] ROUND_LOAF_SHAPES = {
            Block.box(2, 0, 2, 14, 7, 14),
            Block.box(3, 0, 2, 14, 7, 14),
            Block.box(5, 0, 2, 14, 7, 14),
            Block.box(8, 0, 3, 14, 7, 13)
    };

    private static final net.minecraft.world.phys.shapes.VoxelShape[] TALL_LOAF_SHAPES = {
            Block.box(4, 0, 4, 12, 11, 12),
            Block.box(4, 0, 4, 12, 11, 12),
            Block.box(6, 0, 4, 12, 11, 12),
            Block.box(8, 0, 5, 12, 11, 11)
    };

    private static final net.minecraft.world.phys.shapes.VoxelShape[] LONG_LOAF_SHAPES = {
            Block.box(2, 0, 4, 14, 6, 12),
            Block.box(4, 0, 4, 14, 6, 12),
            Block.box(7, 0, 4, 14, 6, 12),
            Block.box(10, 0, 4, 14, 6, 12)
    };

    private static final net.minecraft.world.phys.shapes.VoxelShape[] BANITSA_SHAPES = {
            Block.box(2, 0, 2, 14, 5, 14),
            Block.box(3, 0, 2, 14, 5, 14),
            Block.box(5, 0, 2, 14, 5, 14),
            Block.box(8, 0, 3, 14, 5, 13)
    };

    private static final net.minecraft.world.phys.shapes.VoxelShape BOWL_SHAPE = Block.box(3, 0, 3, 13, 5, 13);

    public static com.christmassurvival.block.PlacedLoafBlock createPlacedKaravai() {
        return new com.christmassurvival.block.PlacedLoafBlock(loafProps(MapColor.COLOR_ORANGE),
                new com.christmassurvival.block.PlacedLoafBlock.Spec(
                        () -> ModItems.KARAVAI.get(), 12, 0.9f, 15f, 20f, 0f, false,
                        net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1.0f,
                        sp -> sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 8, 0)),
                        ROUND_LOAF_SHAPES));
    }

    public static com.christmassurvival.block.PlacedLoafBlock createPlacedKulich() {
        return new com.christmassurvival.block.PlacedLoafBlock(loafProps(MapColor.SNOW),
                new com.christmassurvival.block.PlacedLoafBlock.Spec(
                        () -> ModItems.KULICH.get(), 12, 1.0f, 10f, 20f, 0f, false,
                        net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1.05f,
                        com.christmassurvival.food.FestiveFood::kulich,
                        TALL_LOAF_SHAPES));
    }

    public static com.christmassurvival.block.PlacedLoafBlock createPlacedCozonac() {
        return new com.christmassurvival.block.PlacedLoafBlock(loafProps(MapColor.COLOR_BROWN),
                new com.christmassurvival.block.PlacedLoafBlock.Spec(
                        () -> ModItems.COZONAC.get(), 8, 0.75f, 25f, 30f, 10f, false,
                        net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1.0f,
                        null,
                        LONG_LOAF_SHAPES));
    }

    public static com.christmassurvival.block.PlacedLoafBlock createPlacedBanitsa() {
        return new com.christmassurvival.block.PlacedLoafBlock(loafProps(MapColor.GOLD),
                new com.christmassurvival.block.PlacedLoafBlock.Spec(
                        () -> ModItems.BANITSA.get(), 7, 0.7f, 25f, 25f, 10f, true,
                        net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1.05f,
                        sp -> com.christmassurvival.food.BanitsaItem.applyFortune(sp.level(), sp),
                        BANITSA_SHAPES));
    }

    public static com.christmassurvival.block.PlacedLoafBlock createPlacedFruitcake() {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BROWN)
                .strength(2.5f, 1200.0f)
                .sound(SoundType.STONE)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY);
        return new com.christmassurvival.block.PlacedLoafBlock(props,
                new com.christmassurvival.block.PlacedLoafBlock.Spec(
                        () -> ModItems.FRUITCAKE.get(), 4, 0.1f, 0f, 0f, 0f, true,
                        net.minecraft.sounds.SoundEvents.GENERIC_EAT, 0.65f,
                        null,
                        LONG_LOAF_SHAPES));
    }

    public static com.christmassurvival.block.PlacedBlinyBlock createPlacedBliny() {
        return new com.christmassurvival.block.PlacedBlinyBlock(ceramicProps(MapColor.GOLD));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedOlivierSalad() {
        return new com.christmassurvival.block.PlacedDishBlock(bowlProps(),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.OLIVIER_SALAD.get(), () -> net.minecraft.world.item.Items.BOWL,
                        false, false, false, 9, 0.8f, 20f, 20f, 10f, false, null, BOWL_SHAPE));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedHerringUnderFurCoat() {
        return new com.christmassurvival.block.PlacedDishBlock(bowlProps(),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.HERRING_UNDER_FUR_COAT.get(), () -> net.minecraft.world.item.Items.BOWL,
                        false, false, false, 10, 0.85f, 20f, 25f, 10f, false, null, BOWL_SHAPE));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedKutia() {
        return new com.christmassurvival.block.PlacedDishBlock(bowlProps(),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.KUTIA.get(), () -> net.minecraft.world.item.Items.BOWL,
                        false, false, false, 7, 0.7f, 35f, 40f, 20f, true,
                        sp -> {
                            if (com.christmassurvival.season.EasternCalendar.isOrthodoxChristmasEve(
                                    com.christmassurvival.season.EasternCalendar.today(sp.getServer()))) {
                                com.christmassurvival.karma.KarmaManager.recordDeed(sp, com.christmassurvival.karma.DeedType.CHRISTMAS_EVE_KUTIA);
                            }
                        },
                        BOWL_SHAPE));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedBorscht() {
        return new com.christmassurvival.block.PlacedDishBlock(ceramicProps(MapColor.TERRACOTTA_RED),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.BORSCHT.get(), () -> ModItems.CLAY_POT.get(),
                        true, true, false, 10, 0.9f, 45f, 50f, 10f, true, null,
                        com.christmassurvival.block.PlacedClayPotBlock.SHAPE));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedKasha() {
        return new com.christmassurvival.block.PlacedDishBlock(ceramicProps(MapColor.TERRACOTTA_ORANGE),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.KASHA.get(), () -> ModItems.CLAY_POT.get(),
                        true, true, false, 8, 0.85f, 30f, 35f, 0f, false, null,
                        com.christmassurvival.block.PlacedClayPotBlock.SHAPE));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedUzvar() {
        return new com.christmassurvival.block.PlacedDishBlock(ceramicProps(MapColor.TERRACOTTA_BROWN),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.UZVAR.get(), () -> ModItems.CLAY_POT.get(),
                        true, true, true, 3, 0.5f, 40f, 45f, 15f, true,
                        com.christmassurvival.food.FestiveFood::uzvar,
                        com.christmassurvival.block.PlacedClayPotBlock.SHAPE));
    }

    public static com.christmassurvival.block.PlacedClayPotBlock createPlacedClayPot() {
        return new com.christmassurvival.block.PlacedClayPotBlock(ceramicProps(MapColor.TERRACOTTA_ORANGE));
    }

    public static com.christmassurvival.block.MugClusterBlock createPlacedMugs() {
        return new com.christmassurvival.block.MugClusterBlock(ceramicProps(MapColor.QUARTZ));
    }

    // ---- Winter Ice Fishing blocks ----

    public static com.christmassurvival.fishing.IceHoleBlock createIceHole() {
        return new com.christmassurvival.fishing.IceHoleBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .friction(0.98f)
                .strength(0.5f)
                .sound(SoundType.GLASS)
                .randomTicks()
                .noOcclusion()
                .isViewBlocking((s, g, p) -> false));
    }

    public static com.christmassurvival.fishing.IceStoolBlock createIceStool() {
        return new com.christmassurvival.fishing.IceStoolBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(0.6f)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY));
    }

    public static com.christmassurvival.fishing.IceTentBlock createIceTent() {
        return new com.christmassurvival.fishing.IceTentBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOL)
                .strength(0.7f)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .pushReaction(PushReaction.BLOCK));
    }

    public static com.christmassurvival.fishing.IceTentPartBlock createIceTentPart() {
        return new com.christmassurvival.fishing.IceTentPartBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOL)
                .strength(0.7f)
                .sound(SoundType.WOOL)
                .noOcclusion()
                .noLootTable()
                .pushReaction(PushReaction.BLOCK));
    }

    public static com.christmassurvival.fishing.FishTrophyPlaqueBlock createFishTrophyPlaque() {
        return new com.christmassurvival.fishing.FishTrophyPlaqueBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(0.6f)
                .sound(SoundType.WOOD)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedUkha() {
        return new com.christmassurvival.block.PlacedDishBlock(ceramicProps(MapColor.TERRACOTTA_YELLOW),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.UKHA.get(), () -> ModItems.CLAY_POT.get(),
                        true, true, false, 11, 0.9f, 50f, 55f, 15f, true,
                        sp -> sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 6, 0)),
                        com.christmassurvival.block.PlacedClayPotBlock.SHAPE));
    }

    public static com.christmassurvival.block.PlacedBlinyBlock createPlacedCaviarBliny() {
        return new com.christmassurvival.block.PlacedBlinyBlock(ceramicProps(MapColor.GOLD), true);
    }

    public static com.christmassurvival.fishing.PlacedCookedFishBlock createPlacedCookedFish() {
        return new com.christmassurvival.fishing.PlacedCookedFishBlock(bowlProps());
    }

    public static com.christmassurvival.block.PlacedLoafBlock createPlacedFishPie() {
        return new com.christmassurvival.block.PlacedLoafBlock(loafProps(MapColor.GOLD),
                new com.christmassurvival.block.PlacedLoafBlock.Spec(
                        () -> ModItems.FISH_PIE.get(), 14, 0.90f, 35f, 40f, 10f, false,
                        net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1.0f,
                        null,
                        LONG_LOAF_SHAPES));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedJelliedFish() {
        return new com.christmassurvival.block.PlacedDishBlock(bowlProps(),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.JELLIED_FISH.get(), () -> net.minecraft.world.item.Items.BOWL,
                        false, false, false, 10, 0.85f, 0f, 0f, 0f, true,
                        sp -> {
                            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.WATER_BREATHING, 20 * 90, 0));
                            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 30, 0));
                        },
                        BOWL_SHAPE));
    }

    public static com.christmassurvival.block.PlacedBlinyBlock createPlacedFishCutlets() {
        return new com.christmassurvival.block.PlacedBlinyBlock(ceramicProps(MapColor.GOLD),
                new com.christmassurvival.block.PlacedBlinyBlock.Spec(
                        () -> ModItems.FISH_CUTLETS.get(), 7, 0.85f, 20f, 25f, 5f, false, null));
    }

    /** Lit trees glow 14, dimmed by a controller 8, switched off 0. */
    private static int treeLight(boolean lit, LightPower power) {
        if (!lit || power == LightPower.OFF) return 0;
        return power == LightPower.DIM ? 8 : 14;
    }

    public static com.christmassurvival.block.BirdFeederBlock createBirdFeeder() {
        return new com.christmassurvival.block.BirdFeederBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.2f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    public static com.christmassurvival.block.IceLanternBlock createIceLantern() {
        return new com.christmassurvival.block.IceLanternBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(2.5f)
                .sound(SoundType.GLASS)
                .lightLevel(s -> 14)
                .noOcclusion());
    }

    public static com.christmassurvival.block.CarvedIceLanternBlock createCarvedIceLantern() {
        return new com.christmassurvival.block.CarvedIceLanternBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(1.8f)
                .sound(SoundType.GLASS)
                .lightLevel(s -> 14)
                .noOcclusion());
    }

    public static com.christmassurvival.block.WinterSculptureBlock createIceSculpture() {
        return new com.christmassurvival.block.WinterSculptureBlock(true, BlockBehaviour.Properties.of()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                .mapColor(MapColor.ICE)
                .strength(1.5f)
                .sound(SoundType.GLASS)
                .noOcclusion());
    }

    public static com.christmassurvival.block.WinterSculptureBlock createSnowSculpture() {
        return new com.christmassurvival.block.WinterSculptureBlock(false, BlockBehaviour.Properties.of()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                .mapColor(MapColor.SNOW)
                .strength(0.6f)
                .sound(SoundType.SNOW)
                .noOcclusion());
    }

    public static com.christmassurvival.block.CarvedVoxelBlock createCarvedIce() {
        return new com.christmassurvival.block.CarvedVoxelBlock(false, BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(1.2f)
                .sound(SoundType.GLASS)
                .dynamicShape()
                .noOcclusion());
    }

    public static com.christmassurvival.block.CarvedVoxelBlock createCarvedSnow() {
        return new com.christmassurvival.block.CarvedVoxelBlock(true, BlockBehaviour.Properties.of()
                .mapColor(MapColor.SNOW)
                .strength(0.4f)
                .sound(SoundType.SNOW)
                .dynamicShape()
                .noOcclusion());
    }

    public static com.christmassurvival.block.ChoppingBlock createChoppingBlock() {
        return new com.christmassurvival.block.ChoppingBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    public static com.christmassurvival.block.FirewoodPileBlock createFirewoodPile() {
        return new com.christmassurvival.block.FirewoodPileBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.2f)
                .sound(SoundType.WOOD)
                .randomTicks()
                .noOcclusion());
    }

    public static com.christmassurvival.block.ClementineSaplingBlock createClementineSapling() {
        return new com.christmassurvival.block.ClementineSaplingBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollission()
                .randomTicks()
                .instabreak()
                .sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY));
    }

    public static com.christmassurvival.block.ClementineLeavesBlock createClementineLeaves() {
        return new com.christmassurvival.block.ClementineLeavesBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .strength(0.2f)
                .randomTicks()
                .sound(SoundType.GRASS)
                .noOcclusion()
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY));
    }

    public static com.christmassurvival.block.IceCellarBoxBlock createIceCellarBox() {
        return new com.christmassurvival.block.IceCellarBoxBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    public static com.christmassurvival.block.IceCellarPartBlock createIceCellarPart() {
        return new com.christmassurvival.block.IceCellarPartBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(2.0f)
                .sound(SoundType.GLASS)
                .lightLevel(s -> s.getValue(com.christmassurvival.block.IceCellarPartBlock.ROLE)
                        == com.christmassurvival.thermal.IceCellarRules.VaultRole.FRONT_CENTER ? 7 : 0));
    }

    public static com.christmassurvival.block.GreenhouseHeaterBlock createGreenhouseHeater() {
        return new com.christmassurvival.block.GreenhouseHeaterBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5f)
                .sound(SoundType.METAL)
                .noOcclusion()
                .lightLevel(s -> s.getValue(com.christmassurvival.block.GreenhouseHeaterBlock.LIT) ? 11 : 0));
    }

    public static com.christmassurvival.block.BrassGramophoneBlock createBrassGramophone() {
        return new com.christmassurvival.block.BrassGramophoneBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    public static com.christmassurvival.block.HockeyGoalBlock createHockeyGoal() {
        return new com.christmassurvival.block.HockeyGoalBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(1.8f)
                .sound(SoundType.METAL)
                .noOcclusion()
                .lightLevel(s -> s.getValue(com.christmassurvival.block.HockeyGoalBlock.FLASHING)
                        && s.getValue(com.christmassurvival.block.HockeyGoalBlock.ROLE) == com.christmassurvival.block.HockeyGoalPartRole.TOP_CENTER ? 14 : 0));
    }

    public static com.christmassurvival.block.FestiveMailboxBlock createFestiveMailbox() {
        return new com.christmassurvival.block.FestiveMailboxBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_RED)
                .strength(2.0f)
                .sound(SoundType.METAL)
                .noOcclusion());
    }

    public static com.christmassurvival.block.CurlingHouseBlock createCurlingHouse() {
        return new com.christmassurvival.block.CurlingHouseBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                .strength(0.4f)
                .sound(SoundType.GLASS)
                .noOcclusion()
                .noCollission());
    }

    public static com.christmassurvival.block.AdventCalendarBlock createAdventCalendar() {
        return new com.christmassurvival.block.AdventCalendarBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GREEN)
                .strength(1.0f)
                .sound(SoundType.WOOD)
                .noOcclusion());
    }

    public static com.christmassurvival.block.MaslenitsaEffigyBlock createMaslenitsaEffigy() {
        return new com.christmassurvival.block.MaslenitsaEffigyBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_YELLOW)
                .strength(0.8f)
                .sound(SoundType.GRASS)
                .noOcclusion()
                .lightLevel(s -> s.getValue(com.christmassurvival.block.MaslenitsaEffigyBlock.BURNING) ? 15 : 0));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedStroganina() {
        return new com.christmassurvival.block.PlacedDishBlock(bowlProps(),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.STROGANINA.get(), () -> net.minecraft.world.item.Items.BOWL,
                        false, false, false, 8, 0.8f, 0f, 5f, 0f, true,
                        sp -> {
                            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 20 * 25, 0));
                            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.WATER_BREATHING, 20 * 45, 0));
                        },
                        BOWL_SHAPE));
    }

    public static com.christmassurvival.block.PlacedDishBlock createPlacedKholodets() {
        return new com.christmassurvival.block.PlacedDishBlock(bowlProps(),
                new com.christmassurvival.block.PlacedDishBlock.Spec(
                        () -> ModItems.KHOLODETS.get(), () -> net.minecraft.world.item.Items.BOWL,
                        false, false, false, 9, 0.85f, 5f, 5f, 0f, true,
                        sp -> {
                            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 20 * 35, 0));
                            sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                    net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 10, 0));
                        },
                        BOWL_SHAPE));
    }
}

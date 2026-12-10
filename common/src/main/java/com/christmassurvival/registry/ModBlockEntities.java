package com.christmassurvival.registry;

import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.GiftBoxBlockEntity;
import com.christmassurvival.block.HangingDecorBlockEntity;
import com.christmassurvival.block.SnowloggedBlockEntity;
import com.christmassurvival.block.WallLightsBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.function.Supplier;

public final class ModBlockEntities {
    public static Supplier<BlockEntityType<GiftBoxBlockEntity>> GIFT_BOX;
    public static Supplier<BlockEntityType<com.christmassurvival.gift.PlayerGiftBoxBlockEntity>> PLAYER_GIFT_BOX;
    public static Supplier<BlockEntityType<ChristmasTreeBlockEntity>> CHRISTMAS_TREE;
    public static Supplier<BlockEntityType<WallLightsBlockEntity>> WALL_LIGHTS;
    public static Supplier<BlockEntityType<SnowloggedBlockEntity>> SNOWLOGGED;
    public static Supplier<BlockEntityType<HangingDecorBlockEntity>> HANGING_DECOR;
    public static Supplier<BlockEntityType<com.christmassurvival.block.PitkaBlockEntity>> PITKA;
    public static Supplier<BlockEntityType<com.christmassurvival.block.SamovarBlockEntity>> SAMOVAR;
    public static Supplier<BlockEntityType<com.christmassurvival.block.PechBlockEntity>> PECH;
    public static Supplier<BlockEntityType<com.christmassurvival.block.ThermometerBlockEntity>> THERMOMETER;
    public static Supplier<BlockEntityType<com.christmassurvival.block.KamenkaBlockEntity>> KAMENKA;
    public static Supplier<BlockEntityType<com.christmassurvival.block.MugClusterBlockEntity>> MUG_CLUSTER;
    public static Supplier<BlockEntityType<com.christmassurvival.fishing.IceHoleBlockEntity>> ICE_HOLE;
    public static Supplier<BlockEntityType<com.christmassurvival.fishing.IceTentBlockEntity>> ICE_TENT;
    public static Supplier<BlockEntityType<com.christmassurvival.fishing.FishTrophyPlaqueBlockEntity>> FISH_TROPHY_PLAQUE;
    public static Supplier<BlockEntityType<com.christmassurvival.fishing.PlacedCookedFishBlockEntity>> PLACED_COOKED_FISH;

    private ModBlockEntities() {}
}

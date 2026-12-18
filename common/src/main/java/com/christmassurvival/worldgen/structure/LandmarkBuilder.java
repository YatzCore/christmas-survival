package com.christmassurvival.worldgen.structure;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechPart;
import com.christmassurvival.block.UshatBlock;
import com.christmassurvival.fishing.IceTentBlock;
import com.christmassurvival.fishing.IceTentBlockEntity;
import com.christmassurvival.gift.GiftHazardType;
import com.christmassurvival.gift.GiftPayload;
import com.christmassurvival.gift.GiftWrapStyle;
import com.christmassurvival.gift.PlayerGiftBoxBlock;
import com.christmassurvival.gift.PlayerGiftBoxBlockEntity;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.tree.TreeStage;
import com.christmassurvival.worldgen.FirFit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

import static net.minecraft.core.Direction.*;

/** Each plan faces south. Rotate both the coordinates and the fittings, including mod blocks without rotate(). */
final class LandmarkBuilder {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final WorldGenLevel level;
    private final BlockPos floor;
    private final Rotation turn;
    private final RandomSource random;
    private final Landmark landmark;

    LandmarkBuilder(WorldGenLevel level, BlockPos floor, Rotation turn, RandomSource random, Landmark landmark) {
        this.level = level;
        this.floor = floor;
        this.turn = turn;
        this.random = random;
        this.landmark = landmark;
    }

    void build() {
        switch (landmark) {
            case TAIGA_IZBA -> izba();
            case ICE_FISHING_CAMP -> camp();
            case FROST_TEREM -> terem();
            case KRAMPUS_SMOKEHOUSE -> smokehouse();
        }
    }

    private BlockPos at(int x, int y, int z) {
        return floor.offset(new BlockPos(x, y, z).rotate(turn));
    }

    private void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(at(x, y, z), state, FLAGS);
    }

    private BlockState facing(Block block, Direction direction) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, turn.rotate(direction));
    }

    private void column(int x, int z, int from, int to, Block block) {
        for (int y = from; y <= to; y++) put(x, y, z, block);
    }

    private void foundation(int x, int z, Block surface, Block stone) {
        for (int y = -1; y >= -Landmark.FOUNDATION; y--) {
            BlockPos pos = at(x, y, z);
            if (level.getBlockState(pos).isFaceSturdy(level, pos, UP)) break;
            put(x, y, z, stone);
        }
        put(x, 0, z, surface);
        for (int y = 1; y <= landmark.height; y++) {
            if (!level.getBlockState(at(x, y, z)).isAir()) put(x, y, z, Blocks.AIR);
        }
    }

    private void loot(int x, int z, Block container, Direction front) {
        BlockState state = container.defaultBlockState();
        if (container == Blocks.BARREL) state = state.setValue(BlockStateProperties.FACING, turn.rotate(front));
        else state = facing(container, front);
        put(x, 1, z, state);
        RandomizableContainer.setBlockEntityLootTable(level, random, at(x, 1, z),
                ResourceKey.create(Registries.LOOT_TABLE, ChristmasSurvival.id("chests/structures/" + landmark.getSerializedName())));
    }

    private void door(int x, int z, Block block) {
        BlockState state = facing(block, SOUTH);
        put(x, 1, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(x, 2, z, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private void lantern(int x, int y, int z, Block light) {
        put(x, y, z, light.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void snow(int x, int y, int z, int layers) {
        put(x, y, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
    }

    // Dovetailed log courses, glazed or barred windows, a sealed ceiling and a steep snow-capped gable.
    private void cabin(int cx, int r, int back, int front, boolean dark, boolean bath) {
        Block wood = dark ? Blocks.DARK_OAK_LOG : Blocks.SPRUCE_LOG;
        Block planks = dark ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS;
        Block stone = dark ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.COBBLESTONE;
        int ceiling = bath ? 3 : 4;
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = back; z <= front; z++) {
                boolean side = Math.abs(x - cx) == r;
                boolean end = z == back || z == front;
                foundation(x, z, side || end ? stone : planks, stone);
                put(x, ceiling, z, planks);
                if (!side && !end) continue;
                for (int y = 1; y < ceiling; y++) {
                    boolean window = y == 2 && (side && z == (back + front) / 2 || end && Math.abs(x - cx) == r - 1);
                    if (window) {
                        if (dark) {
                            boolean alongX = turn.rotate(side ? NORTH : EAST).getAxis() == Axis.X;
                            put(x, y, z, Blocks.IRON_BARS.defaultBlockState()
                                    .setValue(BlockStateProperties.WEST, alongX).setValue(BlockStateProperties.EAST, alongX)
                                    .setValue(BlockStateProperties.NORTH, !alongX).setValue(BlockStateProperties.SOUTH, !alongX));
                        } else {
                            put(x, y, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                        }
                    } else {
                        Direction axis = side && end ? UP : turn.rotate(side ? NORTH : EAST);
                        put(x, y, z, wood.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis.getAxis()));
                    }
                }
            }
        }
        door(cx, front, bath ? ModBlocks.BANYA_DOOR.get() : dark ? Blocks.DARK_OAK_DOOR : Blocks.SPRUCE_DOOR);
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            int top = ceiling + r + 1 - Math.abs(dx);
            int x = cx + dx;
            for (int z = back - 1; z <= front + 1; z++) {
                if (z == back || z == front) column(x, z, ceiling, top - 1, planks);
                if (dx == 0) {
                    put(x, top, z, wood.defaultBlockState().setValue(RotatedPillarBlock.AXIS, turn.rotate(NORTH).getAxis()));
                    snow(x, top + 1, z, 2);
                } else if (!dark && z >= back && z <= front && Math.abs(dx) <= r
                        && (dx < 0 && z < front - 1 || dx > 0 && z < back + 2)) {
                    // Snow collects on the lee pitch and curls over the ridge at the back.
                    put(x, top, z, Blocks.SNOW_BLOCK);
                } else {
                    Block tiles = dark && Math.abs(dx) == r + 1 ? Blocks.BLACKSTONE_STAIRS : Blocks.DARK_OAK_STAIRS;
                    put(x, top, z, facing(tiles, dx < 0 ? EAST : WEST));
                }
            }
        }
        put(cx, ceiling + 1, front, dark ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.OCHRE_FROGLIGHT);
        put(cx, ceiling, front + 1, wood);
        if (bath) put(cx + 1, ceiling, front + 1, wood);
        lantern(bath ? cx + 1 : cx, ceiling - 1, front + 1, dark ? Blocks.SOUL_LANTERN : Blocks.LANTERN);
    }

    private void chimney(BlockPos flue, int height) {
        var chimney = ModBlocks.CHIMNEY.get();
        for (int i = 1; i <= height; i++) level.setBlock(flue.above(i), chimney.defaultBlockState(), FLAGS);
        for (int i = 1; i <= height; i++) {
            BlockPos pos = flue.above(i);
            level.setBlock(pos, chimney.fitted(level, pos, level.getBlockState(pos)), FLAGS);
        }
    }

    private void izba() {
        // A snow-drifted yard leads from the izba porch to a separate, lower bath house.
        for (int x = -6; x <= 6; x++) {
            for (int z = 4; z <= 6; z++) {
                boolean path = z == 5 && x >= -3 && x <= 4 || x == -3 || x == 4;
                foundation(x, z, path ? Blocks.COARSE_DIRT : Blocks.SNOW_BLOCK, Blocks.DIRT);
                if (!path) snow(x, 1, z, 1 + random.nextInt(3));
            }
        }
        cabin(-3, 3, -4, 3, false, false);
        cabin(4, 2, -2, 3, false, true);
        BlockPos stove = at(-5, 1, -2);
        Direction mouth = turn.rotate(SOUTH);
        BlockState pech = facing(ModBlocks.PECH.get(), SOUTH).setValue(PechBlock.LIT, false);
        for (PechPart part : PechPart.values()) {
            level.setBlock(PechBlock.cell(stove, mouth, part), pech.setValue(PechBlock.PART, part), FLAGS);
        }
        level.getBlockEntity(stove);
        chimney(PechBlock.cell(stove, mouth, PechPart.FLUE), 7);
        for (int z = -2; z <= -1; z++) put(-1, 1, z, Blocks.STRIPPED_SPRUCE_LOG);
        put(-1, 2, -2, facing(ModBlocks.SAMOVAR.get(), WEST));
        put(-1, 2, -1, facing(ModBlocks.PLACED_CLAY_POT.get(), WEST));
        put(-5, 2, 1, facing(ModBlocks.THERMOMETER.get(), EAST));
        loot(-5, 2, Blocks.BARREL, EAST);
        put(-1, 1, 2, facing(Blocks.SPRUCE_STAIRS, EAST));
        put(-3, 1, 0, Blocks.RED_CARPET);
        put(-3, 1, 1, Blocks.RED_CARPET);
        lantern(-3, 3, 0, Blocks.LANTERN);
        put(-1, 3, -3, Blocks.COBWEB);

        put(3, 1, -1, facing(ModBlocks.KAMENKA.get(), SOUTH));
        chimney(at(3, 1, -1), 6);
        for (int z = -1; z <= 1; z++) put(5, 1, z, facing(ModBlocks.BANYA_BENCH.get(), WEST));
        put(3, 1, 2, facing(ModBlocks.USHAT.get(), EAST).setValue(UshatBlock.LEVEL, UshatBlock.MAX_LEVEL));
    }

    private boolean drillable(BlockPos pos) {
        BlockState surface = level.getBlockState(pos);
        return (surface.is(Blocks.WATER) || surface.is(Blocks.ICE) || surface.is(ModBlocks.LAKE_ICE.get()))
                && level.getFluidState(pos.below()).is(Fluids.WATER);
    }

    private void camp() {
        // A short spruce landing behind a shelf of ice. Leave the water column under each hole intact.
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) == 3 && Math.abs(z) == 3) continue;
                BlockPos pos = at(x, 0, z);
                boolean hole = (x == 0 && z == 2 || x == 2 && z == 1) && drillable(pos);
                for (int y = 1; y <= 4; y++) put(x, y, z, Blocks.AIR);
                if (hole) {
                    put(x, 0, z, ModBlocks.ICE_HOLE.get());
                } else if (z <= 0) {
                    put(x, 0, z, Math.abs(x) == 3 ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
                } else if (level.getBlockState(pos).is(Blocks.WATER)) {
                    put(x, 0, z, Blocks.ICE);
                }
            }
        }
        IceTentBlock.placeTent(level, at(0, 1, -1), turn.rotate(SOUTH), IceTentBlockEntity.DEFAULT_COLOR, FLAGS);
        put(-1, 1, 2, facing(ModBlocks.ICE_STOOL.get(), EAST));
        loot(2, -1, Blocks.BARREL, SOUTH);
        for (int x : new int[]{-3, 3}) {
            column(x, -2, -1, 2, Blocks.SPRUCE_LOG);
            snow(x, 3, -2, 2);
        }
        put(-2, 1, -2, Blocks.SPRUCE_PLANKS);
        put(-2, 2, -2, Blocks.LANTERN);
    }

    private void smokehouse() {
        cabin(0, 4, -4, 4, true, false);
        for (int x = -3; x <= 3; x++) {
            foundation(x, 5, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE);
            if (Math.abs(x) >= 2) snow(x, 1, 5, Math.abs(x));
        }
        // A soot-black hearth with a smoker, a coal bin and chain hooks hanging from the rafters.
        for (int x = -2; x <= 2; x++) {
            column(x, -3, 1, 3, Blocks.POLISHED_BLACKSTONE_BRICKS);
            put(x, 0, -2, Blocks.BLACKSTONE);
            if (Math.abs(x) == 2) column(x, -2, 1, 3, Blocks.CHISELED_POLISHED_BLACKSTONE);
        }
        put(0, 1, -3, facing(Blocks.SMOKER, SOUTH));
        put(0, 2, -3, Blocks.MAGMA_BLOCK);
        BlockPos grate = at(0, 2, -2);
        put(0, 2, -2, Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, grate));
        column(-2, -3, 4, 9, Blocks.POLISHED_BLACKSTONE_BRICKS);
        put(-2, 10, -3, Blocks.BLACKSTONE_SLAB);
        for (int x : new int[]{-2, 2}) {
            column(x, 0, 2, 3, Blocks.CHAIN);
            put(x, 5, 5, Blocks.POLISHED_BLACKSTONE_BRICKS);
            put(x, 6, 5, Blocks.POLISHED_BLACKSTONE_WALL);
        }
        put(-3, 1, -1, Blocks.COAL_BLOCK);
        put(-3, 1, 0, Blocks.COAL_BLOCK);
        put(-3, 2, -1, Blocks.SOUL_LANTERN);
        put(0, 1, 1, Blocks.RED_CARPET);
        put(0, 1, 2, Blocks.RED_CARPET);
        loot(3, -2, Blocks.CHEST, WEST);
        prank(2, 2, GiftHazardType.COBWEB, GiftWrapStyle.RED);
        if (random.nextBoolean()) prank(-2, 2, GiftHazardType.POWDER_SNOW, GiftWrapStyle.GOLD);
    }

    private void prank(int x, int z, GiftHazardType hazard, GiftWrapStyle wrap) {
        put(x, 1, z, facing(ModBlocks.IRON_GIFT_BOX.get(), SOUTH).setValue(PlayerGiftBoxBlock.WRAP, wrap));
        if (level.getBlockEntity(at(x, 1, z)) instanceof PlayerGiftBoxBlockEntity box) {
            box.setPayload(GiftPayload.ofHazard(hazard, null, "Krampus", "", "").withWrapStyle(wrap));
        }
    }

    private void terem() {
        // Cut corners, a radial floor inlay, tall frosted windows and a three-wide open arch on each face.
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int a = Math.abs(x), b = Math.abs(z), radius = Math.max(a, b);
                if (a + b > 9) continue;
                Block floorBlock = radius == 5 ? Blocks.SMOOTH_QUARTZ
                        : a == b || a + b == 4 ? Blocks.WARPED_PLANKS : Blocks.SPRUCE_PLANKS;
                foundation(x, z, floorBlock, Blocks.STONE_BRICKS);
                if (radius != 5) continue;
                int lateral = Math.min(a, b);
                if (lateral == 2 || lateral == 4) {
                    column(x, z, 1, 5, Blocks.STRIPPED_SPRUCE_LOG);
                    put(x, 1, z, Blocks.CHISELED_QUARTZ_BLOCK);
                    put(x, 5, z, Blocks.CHISELED_QUARTZ_BLOCK);
                } else if (lateral == 3) {
                    column(x, z, 1, 5, Blocks.WHITE_STAINED_GLASS);
                    put(x, 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
                } else if (lateral == 1) {
                    put(x, 5, z, Blocks.SPRUCE_WOOD);
                }
                put(x, 6, z, Blocks.SPRUCE_WOOD);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int i = -1; i <= 1; i++) {
                int x = side.getStepX() * 6 + side.getStepZ() * i;
                int z = side.getStepZ() * 6 + side.getStepX() * i;
                foundation(x, z, Blocks.SMOOTH_QUARTZ, Blocks.STONE_BRICKS);
                put(x, 1, z, Blocks.BLUE_CARPET);
            }
        }
        // Swept, stepped blue roof with white ribs, a second tier and gilded finial.
        for (int radius = 6; radius >= 1; radius--) {
            int y = 13 - radius;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    int a = Math.abs(x), b = Math.abs(z);
                    if (Math.max(a, b) != radius) continue;
                    boolean rib = a == b || x == 0 || z == 0;
                    put(x, y, z, rib ? Blocks.SNOW_BLOCK : radius == 4 ? Blocks.SEA_LANTERN : Blocks.BLUE_TERRACOTTA);
                    if (radius > 1) snow(x, y + 1, z, rib ? 3 : 1);
                }
            }
        }
        put(0, 12, 0, Blocks.SEA_LANTERN);
        put(0, 13, 0, Blocks.GOLD_BLOCK);
        put(0, 14, 0, Blocks.LIGHT_BLUE_STAINED_GLASS);
        put(0, 15, 0, Blocks.END_ROD);
        for (int sign : new int[]{-1, 1}) {
            for (int i = -5; i <= 5; i++) {
                if (Math.abs(i) >= 4 || i == 0) {
                    BlockState ice = ModBlocks.ICICLE.get().defaultBlockState().setValue(IcicleBlock.SIZE, Math.abs(i) == 5 ? 2 : 3);
                    put(6 * sign, 6, i, ice);
                    if (i != 0) put(i, 6, 6 * sign, ice);
                }
            }
            for (int offset : new int[]{-2, 2}) {
                put(offset, 4, sign * 6, facing(ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS.get(), sign > 0 ? SOUTH : NORTH));
                put(sign * 6, 4, offset, facing(ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS.get(), sign > 0 ? EAST : WEST));
            }
            lights(sign);
        }
        loot(3, -3, Blocks.CHEST, SOUTH);
        BlockPos base = at(0, 1, 0);
        put(0, 0, 0, Blocks.SNOW_BLOCK);
        FirFit.place(level, base, TreeStage.HUGE, true, FLAGS);
        if (level.getBlockEntity(base) instanceof ChristmasTreeBlockEntity tree) {
            tree.dressForVillage(TreeStage.HUGE, List.of(new ItemStack(ModItems.CHRISTMAS_LIGHTS.get()),
                    new ItemStack(ModItems.SOVIET_GLASS_ORNAMENTS.get()), new ItemStack(ModItems.CHRISTMAS_BAUBLES.get()),
                    new ItemStack(ModItems.CHRISTMAS_TINSEL.get()), new ItemStack(ModItems.CHRISTMAS_GARLAND.get()),
                    new ItemStack(ModItems.FESTIVE_BOWS.get()), new ItemStack(ModItems.GRAND_STAR.get())), true);
        }
    }

    private void lights(int sign) {
        var lights = ModBlocks.WALL_CHRISTMAS_LIGHTS.get();
        Direction wall = turn.rotate(sign > 0 ? NORTH : SOUTH);
        for (int x = -3; x <= 3; x++) {
            BlockPos pos = at(x, 6, sign * 6);
            BlockState state = lights.withFaceAdded(level.getBlockState(pos), wall, level, pos);
            if (state != null) level.setBlock(pos, state, FLAGS);
        }
        for (int x = -3; x <= 3; x++) {
            BlockPos pos = at(x, 6, sign * 6);
            BlockState state = level.getBlockState(pos);
            if (state.is(lights)) {
                level.setBlock(pos, lights.computeConnections(state, level, pos), FLAGS);
                level.getBlockEntity(pos);
            }
        }
    }
}

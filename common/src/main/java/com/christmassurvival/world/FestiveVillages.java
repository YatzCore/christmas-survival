package com.christmassurvival.world;

import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.block.WallStrandBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.item.TreeDecorationItem;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.tree.TreeStage;
import com.christmassurvival.worldgen.FirFit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Villages are made for the holidays as they generate: a dressed, lit fir tree near the bell, and over the doors
 * a wreath, a string of lights or a fir garland. Done chunk by chunk as the village is placed, only ever writing
 * inside the chunk being made.
 */
public final class FestiveVillages {
    private FestiveVillages() {}

    private static final int FLAGS = Block.UPDATE_CLIENTS;

    /** After a structure has placed its pieces in one chunk. */
    public static void afterPlaceInChunk(WorldGenLevel level, Structure structure, BoundingBox structureBox,
                                         BoundingBox chunkBox, ChunkPos chunkPos) {
        if (!ModConfig.get().festiveVillages) return;
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        if (!registry.wrapAsHolder(structure).is(StructureTags.VILLAGE)) return;
        ResourceLocation id = registry.getKey(structure);
        boolean snowy = id != null && id.getPath().contains("snowy");
        boolean northern = snowy || (id != null && id.getPath().contains("taiga"));

        RandomSource rand = RandomSource.create(chunkPos.toLong() * 341873128712L ^ level.getSeed() ^ 0x7E57A1L);
        int minY = Math.max(level.getMinBuildHeight(), structureBox.minY() - 2);
        int maxY = Math.min(level.getMaxBuildHeight() - 8, structureBox.maxY() + 2);
        int x0 = chunkBox.minX(), z0 = chunkBox.minZ(), x1 = chunkBox.maxX(), z1 = chunkBox.maxZ();

        List<BlockPos> bells = new ArrayList<>();
        List<BlockPos> doors = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockState st = level.getBlockState(p.set(x, y, z));
                    if (st.getBlock() instanceof BellBlock) bells.add(p.immutable());
                    else if (st.getBlock() instanceof DoorBlock && st.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                        doors.add(p.immutable());
                    }
                }
            }
        }
        for (BlockPos bell : bells) {
            plantTree(level, bell, chunkBox, northern, snowy, rand);
            if (ModConfig.get().winterPeddlerEnabled && PeddlerCottageBuilder.shouldVillageHaveCottage(level.getSeed(), structureBox)) {
                tryPlacePeddlerCottage(level, bell, chunkBox, rand);
            }
        }
        for (BlockPos door : doors) {
            if (rand.nextFloat() < 0.8f) decorateDoor(level, door, chunkBox, rand);
        }
    }

    /** Attempts to place a 7x7 Peddler's Cottage & Market Stall in a clear spot inside the bell's chunk. */
    private static void tryPlacePeddlerCottage(WorldGenLevel level, BlockPos bell, BoundingBox chunkBox, RandomSource rand) {
        List<BlockPos> spots = new ArrayList<>();
        int minX = chunkBox.minX() + PeddlerCottageBuilder.HALF_EXTENT;
        int maxX = chunkBox.maxX() - PeddlerCottageBuilder.HALF_EXTENT;
        int minZ = chunkBox.minZ() + PeddlerCottageBuilder.HALF_EXTENT;
        int maxZ = chunkBox.maxZ() - PeddlerCottageBuilder.HALF_EXTENT;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (Math.max(Math.abs(x - bell.getX()), Math.abs(z - bell.getZ())) < 5) continue;
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos cand = new BlockPos(x, bell.getY() + dy, z);
                    if (PeddlerCottageBuilder.fitsCleanly(level, cand, chunkBox)) {
                        spots.add(cand);
                        break;
                    }
                }
            }
        }
        if (spots.isEmpty()) return;
        BlockPos chosen = spots.get(rand.nextInt(spots.size()));
        int ddx = bell.getX() - chosen.getX();
        int ddz = bell.getZ() - chosen.getZ();
        Direction facing = (Math.abs(ddx) >= Math.abs(ddz))
                ? (ddx >= 0 ? Direction.EAST : Direction.WEST)
                : (ddz >= 0 ? Direction.SOUTH : Direction.NORTH);
        PeddlerCottageBuilder.build(level, chosen, facing, FLAGS);
    }

    // ---- the tree by the bell -------------------------------------------------------------------------------

    /**
     * A fir near the bell. Most villages dress theirs fully and light it; a snowy village's tree is a poor one:
     * small, unlit, with a bauble or two and a bit of tinsel. Something for the player to finish.
     */
    private static void plantTree(WorldGenLevel level, BlockPos bell, BoundingBox chunkBox, boolean northern,
                                  boolean snowy, RandomSource rand) {
        TreeStage stage = snowy ? (rand.nextInt(3) == 0 ? TreeStage.MEDIUM : TreeStage.SMALL) : TreeStage.MEDIUM;
        List<BlockPos> spots = new ArrayList<>();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) < 2 + FirFit.footprint(stage)) continue;
                for (int dy = -3; dy <= 2; dy++) {
                    BlockPos base = bell.offset(dx, dy, dz);
                    if (FirFit.fits(level, base, stage, chunkBox::isInside)) spots.add(base);
                }
            }
        }
        if (spots.isEmpty()) return;
        // Closest to the bell first: the tree belongs on the square, not out in the fields
        spots.sort(java.util.Comparator.comparingDouble(b -> b.distSqr(bell)));
        BlockPos base = spots.get(rand.nextInt(Math.min(4, spots.size())));
        boolean lit = !snowy;
        FirFit.place(level, base, stage, lit, FLAGS);
        if (!(level.getBlockEntity(base) instanceof ChristmasTreeBlockEntity tree)) return;
        List<ItemStack> decos = new ArrayList<>();
        if (snowy) {
            List<Supplier<? extends Item>> poor = new ArrayList<>(List.of(ModItems.CHRISTMAS_BAUBLES,
                    ModItems.CHRISTMAS_TINSEL, ModItems.FESTIVE_BOWS, ModItems.CHRISTMAS_GARLAND));
            int n = 1 + rand.nextInt(2);
            for (int i = 0; i < n && !poor.isEmpty(); i++) decos.add(new ItemStack(poor.remove(rand.nextInt(poor.size())).get()));
            tree.dressForVillage(stage, decos, false);
            return;
        }
        decos.add(new ItemStack(ModItems.CHRISTMAS_LIGHTS.get()));
        decos.add(new ItemStack(northern ? ModItems.SOVIET_GLASS_ORNAMENTS.get() : ModItems.FESTIVE_ORNAMENTS.get()));
        decos.add(new ItemStack(ModItems.CHRISTMAS_BAUBLES.get()));
        decos.add(new ItemStack(ModItems.CHRISTMAS_GARLAND.get()));
        if (rand.nextBoolean()) decos.add(new ItemStack(ModItems.CHRISTMAS_TINSEL.get()));
        if (rand.nextBoolean()) decos.add(new ItemStack(ModItems.FESTIVE_BOWS.get()));
        ItemStack star = starFor(stage, northern);
        if (!star.isEmpty()) decos.add(star);
        tree.dressForVillage(stage, decos, true);
    }

    private static ItemStack starFor(TreeStage stage, boolean northern) {
        List<Supplier<? extends Item>> order = northern
                ? List.of(ModItems.RED_STAR, ModItems.GOLDEN_STAR, ModItems.SMALL_STAR, ModItems.GRAND_STAR)
                : List.of(ModItems.GOLDEN_STAR, ModItems.SMALL_STAR, ModItems.GRAND_STAR, ModItems.RED_STAR);
        for (Supplier<? extends Item> s : order) {
            if (s.get() instanceof TreeDecorationItem d && d.getStarTier() != null && d.getStarTier().fits(stage)) {
                return new ItemStack(s.get());
            }
        }
        return ItemStack.EMPTY;
    }

    // ---- over the doors -------------------------------------------------------------------------------------

    private static void decorateDoor(WorldGenLevel level, BlockPos door, BoundingBox chunkBox, RandomSource rand) {
        Direction facing = level.getBlockState(door).getValue(DoorBlock.FACING);
        Direction out = outside(level, door, facing, chunkBox);
        if (out == null) return;
        BlockPos wall = door.above(2);
        BlockPos cell = wall.relative(out);
        if (!chunkBox.isInside(cell) || !chunkBox.isInside(wall)) return;
        if (!level.getBlockState(cell).isAir()) return;
        if (!level.getBlockState(wall).isFaceSturdy(level, wall, out)) return;

        float r = rand.nextFloat();
        if (r < 0.5f) {
            BlockState wreath = ModBlocks.CHRISTMAS_WREATH.get().defaultBlockState().setValue(WallDecorBlock.FACING, out);
            if (wreath.canSurvive(level, cell)) {
                level.setBlock(cell, wreath, FLAGS);
                level.getBlockEntity(cell);
            }
            return;
        }
        WallStrandBlock strand = r < 0.8f ? ModBlocks.WALL_CHRISTMAS_LIGHTS.get() : ModBlocks.WALL_CHRISTMAS_GARLAND.get();
        Direction wallDir = out.getOpposite();
        Direction along = out.getClockWise();
        // A run across the wall over the door, as far as the wall goes (up to two either side)
        List<BlockPos> run = new ArrayList<>();
        run.add(cell);
        for (int sign : new int[]{-1, 1}) {
            for (int k = 1; k <= 2; k++) {
                BlockPos c = cell.relative(along, sign * k);
                BlockPos w = c.relative(wallDir);
                if (!chunkBox.isInside(c) || !level.getBlockState(c).isAir()
                        || !level.getBlockState(w).isFaceSturdy(level, w, out)) break;
                run.add(c);
            }
        }
        for (BlockPos c : run) {
            BlockState st = strand.withFaceAdded(level.getBlockState(c), wallDir, level, c);
            if (st != null) level.setBlock(c, st, FLAGS);
        }
        // Join the strand up now that every piece of it is in place
        for (BlockPos c : run) {
            BlockState st = level.getBlockState(c);
            if (st.getBlock() == strand) {
                level.setBlock(c, strand.computeConnections(st, level, c), FLAGS);
                level.getBlockEntity(c);
            }
        }
    }

    /**
     * Which side of a door is the street: the side where, two blocks out, the sky is open above (inside a house a
     * roof covers it; an eave over the door is only one block deep). Null if it can't tell.
     */
    private static Direction outside(WorldGenLevel level, BlockPos door, Direction facing, BoundingBox chunkBox) {
        // Only judge inside this chunk: next door the village may not be built yet (a roof there would still be air)
        if (!chunkBox.isInside(door.relative(facing, 2)) || !chunkBox.isInside(door.relative(facing.getOpposite(), 2))) return null;
        boolean a = openAbove(level, door.relative(facing, 2));
        boolean b = openAbove(level, door.relative(facing.getOpposite(), 2));
        if (a == b) return null;
        return a ? facing : facing.getOpposite();
    }

    private static boolean openAbove(WorldGenLevel level, BlockPos pos) {
        for (int dy = 1; dy <= 10; dy++) {
            BlockState st = level.getBlockState(pos.above(dy));
            if (!st.isAir() && !st.is(net.minecraft.tags.BlockTags.LEAVES)) return false;
        }
        return true;
    }
}

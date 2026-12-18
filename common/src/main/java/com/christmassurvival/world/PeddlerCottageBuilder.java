package com.christmassurvival.world;

import com.christmassurvival.block.LightPower;
import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.block.WallLightsBlock;
import com.christmassurvival.entity.WinterPeddlerEntity;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Procedural builder for the cozy 7x7 Village Peddler's Cottage & Market Stall ("Лавка Коробейника"):
 * Slavic timber cottage with birch walls, spruce log corners, pitched snowy roof, red-and-white wool
 * market awning, glowing Ice Lantern, Wall Christmas Lights, Samovar counter, Gift Box display,
 * cozy bed/barrel interior, and a permanent resident {@link WinterPeddlerEntity}.
 */
public final class PeddlerCottageBuilder {
    public static final int HALF_EXTENT = 3; // 7x7 footprint (-3..+3)

    private PeddlerCottageBuilder() {}

    /** Converts local cottage coords (lx: right, ly: up, lz: front) into world BlockPos. */
    public static BlockPos localToWorld(BlockPos origin, Direction facing, int lx, int ly, int lz) {
        Direction right = facing.getClockWise();
        return origin.offset(
                right.getStepX() * lx + facing.getStepX() * lz,
                ly,
                right.getStepZ() * lx + facing.getStepZ() * lz
        );
    }

    /** Deterministic ~40% selection per village structure box so some villages host a Peddler's Cottage. */
    public static boolean shouldVillageHaveCottage(long worldSeed, BoundingBox structureBox) {
        long hash = worldSeed ^ (structureBox.minX() * 341873128712L) ^ (structureBox.minZ() * 132897987541L) ^ 0xC077A6EL;
        hash ^= (hash >>> 33);
        hash *= 0xff51afd7ed558ccdL;
        hash ^= (hash >>> 33);
        return Math.floorMod(hash, 100L) < 40L;
    }

    /** Checks whether a 7x7 cottage centered at {@code origin} fits cleanly inside {@code bounds} without overwriting buildings. */
    public static boolean fitsCleanly(LevelAccessor level, BlockPos origin, BoundingBox bounds) {
        if (origin.getX() - HALF_EXTENT < bounds.minX() || origin.getX() + HALF_EXTENT > bounds.maxX()
                || origin.getZ() - HALF_EXTENT < bounds.minZ() || origin.getZ() + HALF_EXTENT > bounds.maxZ()) {
            return false;
        }
        int minY = origin.getY();
        for (int dx = -HALF_EXTENT; dx <= HALF_EXTENT; dx++) {
            for (int dz = -HALF_EXTENT; dz <= HALF_EXTENT; dz++) {
                BlockPos ground = origin.offset(dx, 0, dz);
                BlockState g = level.getBlockState(ground);
                // Reject water, lava, or existing village structures/trees
                if (!g.getFluidState().isEmpty()) return false;
                if (isBuildingBlock(g)) return false;
                // Ensure airspace above (ly = 1..5) is clear of village houses & trees
                for (int dy = 1; dy <= 5; dy++) {
                    BlockState above = level.getBlockState(origin.offset(dx, dy, dz));
                    if (!above.isAir() && !above.is(Blocks.SNOW) && !above.canBeReplaced()) {
                        return false;
                    }
                }
                // Terrain flatness check (no cliffs inside footprint)
                BlockState below2 = level.getBlockState(origin.offset(dx, -2, dz));
                if (below2.isAir() && level.getBlockState(origin.offset(dx, -1, dz)).isAir()) {
                    return false;
                }
            }
        }
        return minY > level.getMinBuildHeight() + 4 && minY < level.getMaxBuildHeight() - 10;
    }

    private static boolean isBuildingBlock(BlockState st) {
        return st.is(BlockTags.PLANKS) || st.is(BlockTags.LOGS) || st.is(Blocks.COBBLESTONE)
                || st.is(Blocks.MOSSY_COBBLESTONE) || st.is(Blocks.STONE_BRICKS)
                || st.is(BlockTags.DOORS) || st.is(BlockTags.WOOL);
    }

    /** Builds the complete 7x7 Peddler's Cottage and spawns its resident Winter Peddler. */
    public static WinterPeddlerEntity build(ServerLevelAccessor level, BlockPos origin, Direction facing, int blockFlags) {
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState birchPlanks = Blocks.BIRCH_PLANKS.defaultBlockState();
        BlockState spruceLog = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState spruceFence = Blocks.SPRUCE_FENCE.defaultBlockState();
        // Pre-connect side window glass panes cleanly along the wall's front-to-back axis (no floating half-pane!)
        BlockState glassPane = Blocks.GLASS_PANE.defaultBlockState()
                .setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(facing), true)
                .setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(facing.getOpposite()), true);
        BlockState topSpruceSlab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState air = Blocks.AIR.defaultBlockState();

        // 1. Foundation fill & floor pad (ly = -3..0)
        for (int lx = -HALF_EXTENT; lx <= HALF_EXTENT; lx++) {
            for (int lz = -HALF_EXTENT; lz <= HALF_EXTENT; lz++) {
                boolean border = Math.abs(lx) == HALF_EXTENT || Math.abs(lz) == HALF_EXTENT;
                for (int ly = -3; ly <= -1; ly++) {
                    BlockPos fp = localToWorld(origin, facing, lx, ly, lz);
                    BlockState existing = level.getBlockState(fp);
                    if (existing.isAir() || !existing.getFluidState().isEmpty() || existing.canBeReplaced()) {
                        level.setBlock(fp, cobble, blockFlags);
                    }
                }
                set(level, origin, facing, lx, 0, lz, border ? cobble : sprucePlanks, blockFlags);
                // Clear interior/exterior airspace ly = 1..5
                for (int ly = 1; ly <= 5; ly++) {
                    set(level, origin, facing, lx, ly, lz, air, blockFlags);
                }
            }
        }

        // 2. Main Cottage Walls (lx in [-2..2], lz in [-3..1], ly in [1..3])
        for (int ly = 1; ly <= 3; ly++) {
            for (int lx = -2; lx <= 2; lx++) {
                for (int lz = -3; lz <= 1; lz++) {
                    boolean isWall = Math.abs(lx) == 2 || lz == -3 || lz == 1;
                    if (!isWall) continue;
                    boolean isCorner = Math.abs(lx) == 2 && (lz == -3 || lz == 1);
                    if (isCorner) {
                        set(level, origin, facing, lx, ly, lz, spruceLog, blockFlags);
                    } else if (lz == 1) {
                        // Front shop wall: door at lx=1 (ly=1..2), open serving window at lx=-1..0 (ly=2),
                        // counter at ly=1, and raised top-slab lintel at ly=3 so the Samovar finial never clips!
                        if (lx == 1 && ly <= 2) continue;
                        if ((lx == -1 || lx == 0) && ly == 2) continue;
                        if ((lx == -1 || lx == 0) && ly == 1) {
                            set(level, origin, facing, lx, ly, lz, sprucePlanks, blockFlags);
                        } else if ((lx == -1 || lx == 0) && ly == 3) {
                            set(level, origin, facing, lx, ly, lz, topSpruceSlab, blockFlags);
                        } else {
                            set(level, origin, facing, lx, ly, lz, birchPlanks, blockFlags);
                        }
                    } else if (Math.abs(lx) == 2 && lz == -1 && ly == 2) {
                        set(level, origin, facing, lx, ly, lz, glassPane, blockFlags);
                    } else {
                        set(level, origin, facing, lx, ly, lz, birchPlanks, blockFlags);
                    }
                }
            }
        }

        // Front Spruce Door at (1, 1..2, 1)
        BlockState doorLower = Blocks.SPRUCE_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, facing.getOpposite())
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState doorUpper = doorLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        set(level, origin, facing, 1, 1, 1, doorLower, blockFlags);
        set(level, origin, facing, 1, 2, 1, doorUpper, blockFlags);

        // 3. Front Market Porch Posts & Striped Red/White Wool Awning (lz = 2..3)
        set(level, origin, facing, -2, 1, 3, spruceFence, blockFlags);
        set(level, origin, facing, -2, 2, 3, spruceFence, blockFlags);
        set(level, origin, facing, 2, 1, 3, spruceFence, blockFlags);
        set(level, origin, facing, 2, 2, 3, spruceFence, blockFlags);

        for (int lx = -2; lx <= 2; lx++) {
            BlockState wool = (Math.floorMod(lx, 2) == 0)
                    ? Blocks.RED_WOOL.defaultBlockState()
                    : Blocks.WHITE_WOOL.defaultBlockState();
            set(level, origin, facing, lx, 3, 2, wool, blockFlags);
            set(level, origin, facing, lx, 3, 3, wool, blockFlags);
        }

        // 4. Pitched Spruce Roof (ly = 4..5) over main cottage (lz = -3..1)
        Direction leftDir = facing.getCounterClockWise();
        Direction rightDir = facing.getClockWise();
        BlockState stairLeft = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, rightDir);
        BlockState stairRight = Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, leftDir);
        BlockState topSlab = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);

        for (int lz = -3; lz <= 1; lz++) {
            // Eaves at ly = 4
            set(level, origin, facing, -3, 4, lz, stairLeft, blockFlags);
            set(level, origin, facing, -2, 4, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, -1, 4, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, 0, 4, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, 1, 4, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, 2, 4, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, 3, 4, lz, stairRight, blockFlags);
            // Upper pitch at ly = 5
            set(level, origin, facing, -2, 5, lz, stairLeft, blockFlags);
            set(level, origin, facing, -1, 5, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, 0, 5, lz, topSlab, blockFlags);
            set(level, origin, facing, 1, 5, lz, sprucePlanks, blockFlags);
            set(level, origin, facing, 2, 5, lz, stairRight, blockFlags);
        }

        // 5. Cozy Furnishings & Festive Mod Accents
        // Interior barrel, crafting table, red bed & warm hanging lantern
        set(level, origin, facing, -1, 1, -2, Blocks.BARREL.defaultBlockState(), blockFlags);
        set(level, origin, facing, 0, 1, -2, Blocks.CRAFTING_TABLE.defaultBlockState(), blockFlags);
        BlockState bedHead = Blocks.RED_BED.defaultBlockState()
                .setValue(BedBlock.FACING, facing.getOpposite())
                .setValue(BedBlock.PART, BedPart.HEAD);
        BlockState bedFoot = bedHead.setValue(BedBlock.PART, BedPart.FOOT);
        set(level, origin, facing, 1, 1, -2, bedHead, blockFlags);
        set(level, origin, facing, 1, 1, -1, bedFoot, blockFlags);
        set(level, origin, facing, 0, 3, -1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), blockFlags);

        // Front counter Samovar & festive Gift Box display
        if (ModBlocks.SAMOVAR != null) {
            set(level, origin, facing, -1, 2, 1, ModBlocks.SAMOVAR.get().defaultBlockState(), blockFlags);
        }
        if (ModBlocks.GIFT_BOX != null) {
            set(level, origin, facing, -2, 1, 2, ModBlocks.GIFT_BOX.get().defaultBlockState(), blockFlags);
        }
        // Glowing stormproof Ice Lantern hanging cleanly underneath the right wool awning (never overwrites awning!)
        if (ModBlocks.ICE_LANTERN != null) {
            BlockState hangingIceLantern = ModBlocks.ICE_LANTERN.get().defaultBlockState()
                    .setValue(LanternBlock.HANGING, true);
            set(level, origin, facing, 2, 2, 2, hangingIceLantern, blockFlags);
        }
        // Festive Wreath and connected Wall Christmas Lights on front facade above counter
        if (ModBlocks.CHRISTMAS_WREATH != null) {
            BlockState wreath = ModBlocks.CHRISTMAS_WREATH.get().defaultBlockState()
                    .setValue(WallDecorBlock.FACING, facing);
            set(level, origin, facing, 0, 4, 2, wreath, blockFlags);
        }
        if (ModBlocks.WALL_CHRISTMAS_LIGHTS != null) {
            WallLightsBlock lightsBlock = ModBlocks.WALL_CHRISTMAS_LIGHTS.get();
            Direction wallDir = facing.getOpposite();
            for (int lx : new int[]{-1, 1}) {
                BlockPos lp = localToWorld(origin, facing, lx, 4, 2);
                BlockState st = lightsBlock.withFaceAdded(level.getBlockState(lp), wallDir, level, lp);
                if (st != null) {
                    if (st.hasProperty(LightPower.PROPERTY)) {
                        st = st.setValue(LightPower.PROPERTY, LightPower.FULL);
                    }
                    level.setBlock(lp, st, blockFlags);
                }
            }
            for (int lx : new int[]{-1, 1}) {
                BlockPos lp = localToWorld(origin, facing, lx, 4, 2);
                BlockState st = level.getBlockState(lp);
                if (st.getBlock() == lightsBlock) {
                    level.setBlock(lp, lightsBlock.computeConnections(st, level, lp), blockFlags);
                }
            }
        }

        // 6. Spawn resident Winter Peddler anchored to his front porch stall
        if (ModEntities.WINTER_PEDDLER != null) {
            BlockPos stallPos = localToWorld(origin, facing, 0, 1, 2);
            WinterPeddlerEntity peddler = ModEntities.WINTER_PEDDLER.get().create(level.getLevel());
            if (peddler != null) {
                peddler.moveTo(stallPos.getX() + 0.5, stallPos.getY(), stallPos.getZ() + 0.5,
                        facing.toYRot(), 0.0f);
                peddler.configureAsResident(stallPos);
                level.addFreshEntity(peddler);
                return peddler;
            }
        }
        return null;
    }

    private static void set(LevelAccessor level, BlockPos origin, Direction facing, int lx, int ly, int lz,
                            BlockState state, int flags) {
        level.setBlock(localToWorld(origin, facing, lx, ly, lz), state, flags);
    }
}

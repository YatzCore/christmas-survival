package com.christmassurvival.fishing;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Center roof master block of the Pop-Up 3x3x3 Dyeable Canvas Ice Fishing Tent.
 * Keeps the 3x3 floor completely open for drilling ice holes inside while blocking snow, blizzard wind,
 * and giving +10°C insulated shelter warmth in {@link com.christmassurvival.thermal.AirTemperature}.
 */
public class IceTentBlock extends BaseEntityBlock {
    public static final MapCodec<IceTentBlock> CODEC = simpleCodec(IceTentBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape ROOF_SHAPE = Block.box(0, 0, 0, 16, 6, 16);

    public IceTentBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ROOF_SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IceTentBlockEntity(pos, state);
    }

    /** Fast O(1) check used by AirTemperature and IceHoleBlock to test whether a position is sheltered inside a tent. */
    public static boolean isInsideTent(Level level, BlockPos pos) {
        if (level == null || pos == null) return false;
        BlockState above1 = level.getBlockState(pos.above(1));
        BlockState above2 = level.getBlockState(pos.above(2));
        return isTentRoof(above1) || isTentRoof(above2);
    }

    private static boolean isTentRoof(BlockState state) {
        return state.getBlock() instanceof IceTentBlock
                || (state.getBlock() instanceof IceTentPartBlock && state.getValue(IceTentPartBlock.PART) == IceTentPartBlock.Part.ROOF);
    }

    /** Finds the master roof block within the 3x3x3 tent volume of any tent block or part. */
    @Nullable
    public static BlockPos findMaster(BlockGetter level, BlockPos fromPos) {
        if (level.getBlockState(fromPos).getBlock() instanceof IceTentBlock) return fromPos;
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = fromPos.offset(dx, dy, dz);
                    if (level.getBlockState(p).getBlock() instanceof IceTentBlock) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    public static int dyeColorAt(BlockGetter level, BlockPos pos) {
        BlockPos master = findMaster(level, pos);
        if (master != null && level.getBlockEntity(master) instanceof IceTentBlockEntity be) {
            return be.getDyeColor();
        }
        return IceTentBlockEntity.DEFAULT_COLOR;
    }

    public static ItemStack createTentStack(int dyeColor) {
        ItemStack stack = new ItemStack(ModItems.ICE_FISHING_TENT.get());
        if (dyeColor != IceTentBlockEntity.DEFAULT_COLOR) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(dyeColor, true));
        }
        return stack;
    }

    /** Checks whether a 3x3x3 tent can pop up centered at {@code floorCenter} with doorway facing {@code facing}. */
    public static boolean canPlaceTent(Level level, BlockPos floorCenter, Direction facing) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos ground = floorCenter.offset(dx, -1, dz);
                if (!Block.canSupportCenter(level, ground, Direction.UP) && !level.getBlockState(ground).isSolid()) {
                    return false;
                }
                for (int dy = 0; dy <= 2; dy++) {
                    BlockPos p = floorCenter.offset(dx, dy, dz);
                    // Interior floor & doorway stay open, but must still be clear
                    BlockState st = level.getBlockState(p);
                    if (!st.canBeReplaced()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Builds the full 3x3x3 pop-up tent around {@code floorCenter} with open floor & front doorway. */
    public static void placeTent(Level level, BlockPos floorCenter, Direction facing, int dyeColor) {
        placeTent(level, floorCenter, facing, dyeColor, Block.UPDATE_ALL);
    }

    /** Same roof master, corner orientation and open doorway for worldgen and player placement. */
    public static void placeTent(LevelAccessor level, BlockPos floorCenter, Direction facing, int dyeColor, int flags) {
        BlockPos masterPos = floorCenter.above(2);
        level.setBlock(masterPos, ModBlocks.ICE_TENT.get().defaultBlockState().setValue(FACING, facing), flags);
        if (level.getBlockEntity(masterPos) instanceof IceTentBlockEntity be) {
            be.setDyeColor(dyeColor);
        }

        Block partBlock = ModBlocks.ICE_TENT_PART.get();
        int fdx = facing.getStepX();
        int fdz = facing.getStepZ();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue; // center floor open; center roof is master

                // Roof perimeter (y = 2)
                BlockPos roofPos = floorCenter.offset(dx, 2, dz);
                level.setBlock(roofPos, partBlock.defaultBlockState()
                        .setValue(IceTentPartBlock.FACING, facing)
                        .setValue(IceTentPartBlock.PART, IceTentPartBlock.Part.ROOF), flags);

                // Front doorway stays open at y = 0 and y = 1
                if (dx == fdx && dz == fdz) continue;

                Direction outward = wallOutwardDirection(dx, dz, facing);
                boolean isCorner = dx != 0 && dz != 0;
                IceTentPartBlock.Part lower = isCorner ? IceTentPartBlock.Part.CORNER_LOWER : IceTentPartBlock.Part.WALL_LOWER;
                IceTentPartBlock.Part upper = isCorner ? IceTentPartBlock.Part.CORNER_UPPER : IceTentPartBlock.Part.WALL_UPPER;

                level.setBlock(floorCenter.offset(dx, 0, dz), partBlock.defaultBlockState()
                        .setValue(IceTentPartBlock.FACING, outward)
                        .setValue(IceTentPartBlock.PART, lower), flags);
                level.setBlock(floorCenter.offset(dx, 1, dz), partBlock.defaultBlockState()
                        .setValue(IceTentPartBlock.FACING, outward)
                        .setValue(IceTentPartBlock.PART, upper), flags);
            }
        }
    }

    private static Direction wallOutwardDirection(int dx, int dz, Direction tentFacing) {
        if (dx == 0) return dz < 0 ? Direction.NORTH : Direction.SOUTH;
        if (dz == 0) return dx < 0 ? Direction.WEST : Direction.EAST;
        // Corners encode their two outer edges: NW=NORTH, NE=EAST, SE=SOUTH, SW=WEST
        if (dz < 0) return dx < 0 ? Direction.NORTH : Direction.EAST;
        return dx > 0 ? Direction.SOUTH : Direction.WEST;
    }

    /** Tears down the entire 3x3x3 tent anchored at {@code masterPos} and returns its dyed item stack. */
    public static void packUpTent(Level level, BlockPos masterPos, @Nullable Player picker, boolean dropItem) {
        if (level.isClientSide()) return;
        int color = IceTentBlockEntity.DEFAULT_COLOR;
        if (level.getBlockEntity(masterPos) instanceof IceTentBlockEntity be) {
            if (be.isPacking()) return;
            be.setPacking(true);
            color = be.getDyeColor();
        }
        BlockPos floorCenter = masterPos.below(2);
        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = floorCenter.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(p);
                    if (st.getBlock() instanceof IceTentBlock || st.getBlock() instanceof IceTentPartBlock) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
        level.playSound(null, floorCenter, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.9f, 1.05f);
        if (dropItem && ModItems.ICE_FISHING_TENT != null) {
            ItemStack item = createTentStack(color);
            if (picker != null) {
                FoodPlacement.giveOrDrop(picker, item);
            } else {
                Block.popResource(level, floorCenter, item);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            packUpTent(level, pos, player, !player.getAbilities().instabuild);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            packUpTent(level, pos, null, !player.getAbilities().instabuild);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return createTentStack(dyeColorAt(level, pos));
    }
}

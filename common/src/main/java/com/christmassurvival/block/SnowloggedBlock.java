package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Snow-filled flora/fence block: renders vanilla snow layers via chunk-baked blockstates
 * while {@link SnowloggedBlockEntity} preserves and renders the contained grass, flower,
 * fern, sapling, or fence inside — restoring it intact whenever shoveled or thawed.
 */
public class SnowloggedBlock extends Block implements EntityBlock {
    public static final MapCodec<SnowloggedBlock> CODEC = simpleCodec(SnowloggedBlock::new);
    public static final IntegerProperty LAYERS = SnowLayerBlock.LAYERS;
    public static final BooleanProperty SOLID_COLLISION = BooleanProperty.create("solid_collision");

    private static final VoxelShape[] SNOW_SHAPES = new VoxelShape[]{
            Shapes.empty(),
            Block.box(0, 0, 0, 16, 2, 16),
            Block.box(0, 0, 0, 16, 4, 16),
            Block.box(0, 0, 0, 16, 6, 16),
            Block.box(0, 0, 0, 16, 8, 16),
            Block.box(0, 0, 0, 16, 10, 16),
            Block.box(0, 0, 0, 16, 12, 16),
            Block.box(0, 0, 0, 16, 14, 16),
            Block.box(0, 0, 0, 16, 16, 16)
    };
    private static final VoxelShape FENCE_COL = Block.box(6, 0, 6, 10, 24, 10);

    public SnowloggedBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(LAYERS, 1)
                .setValue(SOLID_COLLISION, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS, SOLID_COLLISION);
    }

    /** True if {@code state} is a wild plant, flower, fern, sapling, or fence that can safely hold snow. */
    public static boolean canSnowlog(BlockState state) {
        if (state.isAir() || state.hasBlockEntity()) return false;
        Block b = state.getBlock();
        // Strictly protect crops, torches, redstone, doors, rails, snow, and full blocks
        if (b instanceof CropBlock || b instanceof DoorBlock || b instanceof BaseRailBlock
                || state.is(BlockTags.CROPS) || state.is(BlockTags.DOORS) || state.is(BlockTags.RAILS)) {
            return false;
        }
        if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) return false;

        if (b instanceof DoublePlantBlock) {
            return state.hasProperty(DoublePlantBlock.HALF)
                    && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER;
        }
        return b instanceof FlowerBlock
                || b instanceof SaplingBlock
                || b instanceof FenceBlock
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.DEAD_BUSH)
                || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.PINK_PETALS)
                || state.is(Blocks.BROWN_MUSHROOM)
                || state.is(Blocks.RED_MUSHROOM)
                || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(BlockTags.SAPLINGS)
                || state.is(BlockTags.FENCES);
    }

    public static boolean hasSolidContainedCollision(BlockState contained) {
        return contained.getBlock() instanceof FenceBlock || contained.is(BlockTags.FENCES);
    }

    /** Restores the contained plant/fence cleanly, removing the snow layers. */
    public static void restoreContained(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        BlockState contained = (be instanceof SnowloggedBlockEntity sbe)
                ? sbe.getContainedState()
                : Blocks.AIR.defaultBlockState();
        if (contained.isAir() || contained.getBlock() instanceof SnowloggedBlock) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } else {
            level.setBlock(pos, contained, Block.UPDATE_ALL);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape snow = SNOW_SHAPES[state.getValue(LAYERS)];
        if (state.getValue(SOLID_COLLISION)) {
            return Shapes.or(snow, Block.box(4, 0, 4, 12, 16, 12));
        }
        return snow;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int layers = state.getValue(LAYERS);
        VoxelShape snow = SNOW_SHAPES[Math.max(0, layers - 1)];
        if (state.getValue(SOLID_COLLISION)) {
            return Shapes.or(snow, FENCE_COL);
        }
        return snow;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(LAYERS) < 8;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(LAYERS) == 8 ? 0.2f : 1.0f;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        return belowState.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level.isClientSide()) return;

        int layers = state.getValue(LAYERS);
        if (!player.getAbilities().instabuild) {
            int snowballs = Math.max(1, (layers + 1) / 2);
            Block.popResource(level, pos, new ItemStack(Items.SNOWBALL, snowballs));
        }

        // Restore the preserved flower, grass, fern, sapling, or fence cleanly!
        if (blockEntity instanceof SnowloggedBlockEntity sbe) {
            BlockState contained = sbe.getContainedState();
            if (!contained.isAir() && !(contained.getBlock() instanceof SnowloggedBlock)) {
                if (contained.canSurvive(level, pos)) {
                    level.setBlock(pos, contained, Block.UPDATE_ALL);
                } else if (level instanceof ServerLevel sl) {
                    Block.dropResources(contained, sl, pos, null, player, tool);
                }
            }
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof SnowloggedBlockEntity sbe && !sbe.getContainedState().isAir()) {
            return sbe.getContainedState().getBlock().getCloneItemStack(level, pos, sbe.getContainedState());
        }
        return new ItemStack(Items.SNOW);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SnowloggedBlockEntity(pos, state);
    }
}

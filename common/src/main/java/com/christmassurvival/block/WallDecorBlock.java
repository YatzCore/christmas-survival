package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.garland.GarlandRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public class WallDecorBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<WallDecorBlock> CODEC = simpleCodec(WallDecorBlock::new);
    public static final BooleanProperty HANGING = BooleanProperty.create("hanging");

    protected static final VoxelShape NORTH_SHAPE = Block.box(1, 1, 12, 15, 15, 16);
    protected static final VoxelShape SOUTH_SHAPE = Block.box(1, 1, 0, 15, 15, 4);
    protected static final VoxelShape WEST_SHAPE = Block.box(12, 1, 1, 16, 15, 15);
    protected static final VoxelShape EAST_SHAPE = Block.box(0, 1, 1, 4, 15, 15);
    protected static final VoxelShape HANGING_SHAPE = Block.box(3, 2, 3, 13, 16, 13);

    @Nullable
    private Supplier<? extends ItemLike> pickItem;

    public WallDecorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HANGING, false));
    }

    @SuppressWarnings("unchecked")
    public <T extends WallDecorBlock> T withPickItem(Supplier<? extends ItemLike> pickItem) {
        this.pickItem = pickItem;
        return (T) this;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (pickItem != null) {
            ItemLike item = pickItem.get();
            if (item != null) {
                return new ItemStack(item);
            }
        }
        return super.getCloneItemStack(level, pos, state);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(HANGING) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HANGING) ? new HangingDecorBlockEntity(pos, state) : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(HANGING)) {
            return HANGING_SHAPE;
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            case EAST -> EAST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        if (clicked == Direction.DOWN) {
            BlockState state = this.defaultBlockState()
                    .setValue(HANGING, true)
                    .setValue(FACING, context.getHorizontalDirection().getOpposite());
            return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
        }
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
        BlockState state = this.defaultBlockState().setValue(FACING, facing).setValue(HANGING, false);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HANGING)) {
            return GarlandRules.canHangFromAbove(level, pos.above());
        }
        Direction dir = state.getValue(FACING);
        BlockPos support = pos.relative(dir.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, dir);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(HANGING)) {
            if (direction == Direction.UP && !state.canSurvive(level, pos)) {
                return Blocks.AIR.defaultBlockState();
            }
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }
        if (direction.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }
}

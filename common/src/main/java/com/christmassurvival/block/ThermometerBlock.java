package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.wearable.ModWearables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A wall thermometer: hangs on a wall, stands on a floor or hangs from a ceiling, and reads the air where it is
 * (look at it to see the reading; its red column shows it from across the room).
 */
public class ThermometerBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ThermometerBlock> CODEC = simpleCodec(ThermometerBlock::new);
    private static final VoxelShape WALL_N = Block.box(4.5, 1, 15, 11.5, 15, 16);
    private static final VoxelShape WALL_S = Block.box(4.5, 1, 0, 11.5, 15, 1);
    private static final VoxelShape WALL_E = Block.box(0, 1, 4.5, 1, 15, 11.5);
    private static final VoxelShape WALL_W = Block.box(15, 1, 4.5, 16, 15, 11.5);
    private static final VoxelShape STAND = Block.box(4.5, 0, 4.5, 11.5, 15, 11.5);
    private static final VoxelShape HANG = Block.box(4.5, 1, 4.5, 11.5, 16, 11.5);

    public ThermometerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.WALL));
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FACE);
    }

    /** The direction the scale faces (the way you read it from). */
    public static Direction front(BlockState state) {
        Direction f = state.getValue(FACING);
        return state.getValue(FACE) == AttachFace.WALL ? f : f.getOpposite();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> STAND;
            case CEILING -> HANG;
            case WALL -> switch (state.getValue(FACING)) {
                case SOUTH -> WALL_S;
                case EAST -> WALL_E;
                case WEST -> WALL_W;
                default -> WALL_N;
            };
        };
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModWearables.THERMOMETER.get());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ThermometerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.THERMOMETER.get()) return null;
        return (lvl, pos, st, be) -> ThermometerBlockEntity.serverTick(lvl, pos, st, (ThermometerBlockEntity) be);
    }
}

package com.christmassurvival.fishing;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.entity.SeatEntity;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Compact folding ice-fishing stool. Sit beside your Ice Hole for a steadier line and +12% faster bites;
 * Shift+Right-Click empty-handed to fold and pick it straight back up.
 */
public class IceStoolBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<IceStoolBlock> CODEC = simpleCodec(IceStoolBlock::new);
    public static final double TOP = 0.5625;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 9, 13);

    public IceStoolBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return stack.getItem() instanceof BlockItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                if (ModItems.ICE_STOOL != null) {
                    FoodPlacement.giveOrDrop(player, new ItemStack(ModItems.ICE_STOOL.get()));
                }
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.6f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + TOP, pos.getZ() + 0.5) > 9.0) return InteractionResult.PASS;
        return SeatEntity.sit(level, pos, TOP, player) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }
}

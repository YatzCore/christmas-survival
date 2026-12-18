package com.christmassurvival.block;

import com.christmassurvival.item.MusicRollItem;
import com.christmassurvival.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Vintage Brass Gramophone: plays winter music rolls and drives beat-synchronized Garland,
 * Tree, and linked Reindeer Antler light shows. Link to any Garland Controller group!
 */
public class BrassGramophoneBlock extends BaseEntityBlock {
    public static final MapCodec<BrassGramophoneBlock> CODEC = simpleCodec(BrassGramophoneBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty PLAYING = BooleanProperty.create("playing");

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 15, 14);

    public BrassGramophoneBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PLAYING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLAYING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrassGramophoneBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ModBlockEntities.BRASS_GRAMOPHONE.get(), BrassGramophoneBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof MusicRollItem roll) {
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            if (level.getBlockEntity(pos) instanceof BrassGramophoneBlockEntity be) {
                ItemStack prev = be.insertAndPlay(roll.track());
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (!prev.isEmpty()) {
                    if (!player.getInventory().add(prev)) {
                        popResource(level, pos.above(), prev);
                    }
                }
                level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7f, 1.3f);
                if (player instanceof ServerPlayer sp) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.GRAMOPHONE_SYNC);
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.gramophone_playing",
                            Component.translatable("item.christmassurvival." + roll.track().itemId()))
                            .withStyle(ChatFormatting.GOLD), true);
                }
                return ItemInteractionResult.CONSUME;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof BrassGramophoneBlockEntity be && be.isPlaying()) {
            ItemStack ejected = be.stopAndEject();
            if (!ejected.isEmpty() && !player.getInventory().add(ejected)) {
                popResource(level, pos.above(), ejected);
            }
            level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.65f, 1.0f);
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.gramophone_ejected")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.gramophone_empty")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof BrassGramophoneBlockEntity be) {
            ItemStack roll = be.stopAndEject();
            if (!roll.isEmpty()) {
                popResource(level, pos, roll);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}

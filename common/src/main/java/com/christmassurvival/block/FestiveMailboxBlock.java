package com.christmassurvival.block;

import com.christmassurvival.item.WishlistLetterItem;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Festive Post-Box: deposit signed Wishlist Letters for overnight Santa / Ded Moroz deliveries
 * and collect red-stamped Compliance Denials if you are Naughty.
 */
public class FestiveMailboxBlock extends BaseEntityBlock {
    public static final MapCodec<FestiveMailboxBlock> CODEC = simpleCodec(FestiveMailboxBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty HAS_MAIL = BooleanProperty.create("has_mail");

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    public FestiveMailboxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HAS_MAIL, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HAS_MAIL);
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
        return new FestiveMailboxBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof WishlistLetterItem) {
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            if (level.getBlockEntity(pos) instanceof FestiveMailboxBlockEntity be) {
                if (be.addWishLetter(stack, player)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 1.2f);
                    if (player instanceof ServerPlayer sp) {
                        com.christmassurvival.advancement.WinterEventTrigger.award(sp, com.christmassurvival.registry.ModCriteriaTriggers.WISHLIST_MAILED);
                        sp.displayClientMessage(Component.translatable("message.christmassurvival.mailbox_posted")
                                .withStyle(ChatFormatting.GOLD), true);
                    }
                    return ItemInteractionResult.CONSUME;
                }
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.mailbox_sign_first")
                            .withStyle(ChatFormatting.YELLOW), true);
                }
                return ItemInteractionResult.CONSUME;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof FestiveMailboxBlockEntity be) {
            ItemStack reply = be.popInboxReply();
            if (!reply.isEmpty()) {
                if (!player.getInventory().add(reply)) {
                    popResource(level, pos.above(), reply);
                }
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8f, 1.0f);
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.mailbox_status",
                        be.pendingCount(), be.replyCount()).withStyle(ChatFormatting.AQUA), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof FestiveMailboxBlockEntity be) {
            while (be.hasInboxReplies()) {
                popResource(level, pos, be.popInboxReply());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}

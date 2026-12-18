package com.christmassurvival.block;

import com.christmassurvival.item.SparklerItem;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.MaslenitsaRitualRules;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 2-tall folk Maslenitsa Effigy (Чучело): inspect its multiblock Ritual Pyre and ignite
 * with Flint & Steel or a lit Sparkler to run the Festival Bonfire or Grand Spring Thaw Ritual!
 */
public class MaslenitsaEffigyBlock extends BaseEntityBlock {
    public static final MapCodec<MaslenitsaEffigyBlock> CODEC = simpleCodec(MaslenitsaEffigyBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty BURNING = BooleanProperty.create("burning");

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    public MaslenitsaEffigyBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(BURNING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, BURNING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null;
        }
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, DoubleBlockHalf.LOWER);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            BlockPos other = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            if (level.getBlockState(other).getBlock() instanceof MaslenitsaEffigyBlock) {
                level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new MaslenitsaEffigyBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(HALF) != DoubleBlockHalf.LOWER) return null;
        return createTickerHelper(type, ModBlockEntities.MASLENITSA_EFFIGY.get(), MaslenitsaEffigyBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        boolean isIgniter = stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE) || SparklerItem.isLit(stack);
        if (!isIgniter) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        BlockPos basePos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (level.getBlockEntity(basePos) instanceof MaslenitsaEffigyBlockEntity be && !be.isBurning()) {
            boolean holdingBliny = ModItems.BLINY != null && player.getOffhandItem().is(ModItems.BLINY.get());
            MaslenitsaRitualRules.PyreStatus pyre = MaslenitsaRitualRules.inspectPyre(level, basePos, holdingBliny);
            be.ignite(player instanceof ServerPlayer sp ? sp : null, pyre.readyForSpringThaw());
            if (!player.getAbilities().instabuild) {
                if (stack.is(Items.FIRE_CHARGE)) stack.shrink(1);
                else if (stack.is(Items.FLINT_AND_STEEL)) stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        BlockPos basePos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        if (level.getBlockEntity(basePos) instanceof MaslenitsaEffigyBlockEntity be && be.isBurning()) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.maslenitsa_burning")
                    .withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.SUCCESS;
        }
        boolean holdingBliny = ModItems.BLINY != null && (player.getOffhandItem().is(ModItems.BLINY.get()) || player.getMainHandItem().is(ModItems.BLINY.get()));
        MaslenitsaRitualRules.PyreStatus pyre = MaslenitsaRitualRules.inspectPyre(level, basePos, holdingBliny);
        if (pyre.readyForSpringThaw()) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.maslenitsa_ready_thaw")
                    .withStyle(ChatFormatting.GOLD), true);
        } else {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.maslenitsa_checklist",
                    pyre.baseCount(), MaslenitsaRitualRules.BASE_BLOCKS_REQUIRED,
                    pyre.flameCount(), MaslenitsaRitualRules.FLAMES_REQUIRED,
                    pyre.hasBlinyFeast() ? "OK" : "-")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        return InteractionResult.SUCCESS;
    }
}

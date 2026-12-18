package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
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
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Brass Russian tea samovar: fill with a water bucket, stoke with charcoal/coal, wait 30s to boil,
 * and pour up to 10 mugs of steaming Samovar Tea.
 */
public class SamovarBlock extends BaseEntityBlock {
    public static final MapCodec<SamovarBlock> CODEC = simpleCodec(SamovarBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 15, 13);

    public SamovarBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(FILLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, FILLED);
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
        return new SamovarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SAMOVAR.get(), SamovarBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof SamovarBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (stack.is(Items.WATER_BUCKET)) {
            if (be.fillWater()) {
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8f, 1.1f);
                return ItemInteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.samovar_full").withStyle(ChatFormatting.YELLOW), true);
            }
            return ItemInteractionResult.CONSUME;
        }

        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(ModItems.CURSED_COAL.get())) {
            if (be.addFuel(1600)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.55f, 1.2f);
                return ItemInteractionResult.CONSUME;
            }
        }

        if (ModItems.CERAMIC_MUG != null && stack.is(ModItems.CERAMIC_MUG.get())) {
            if (!be.hasWater()) {
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.samovar_empty").withStyle(ChatFormatting.YELLOW), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (!be.isBoiled()) {
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.samovar_heating", be.boilPercent()).withStyle(ChatFormatting.GOLD), true);
                }
                return ItemInteractionResult.CONSUME;
            }
            if (be.pourCup()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                ItemStack tea = new ItemStack(ModItems.SAMOVAR_TEA.get());
                if (stack.isEmpty()) {
                    player.setItemInHand(hand, tea);
                } else if (!player.getInventory().add(tea)) {
                    player.drop(tea, false);
                }
                com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.SAMOVAR_TEA);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7f, 1.2f);
                return ItemInteractionResult.CONSUME;
            }
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof SamovarBlockEntity be && player instanceof ServerPlayer sp) {
            if (!be.hasWater()) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.samovar_empty").withStyle(ChatFormatting.GRAY), true);
            } else if (!be.isBoiled()) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.samovar_heating", be.boilPercent()).withStyle(ChatFormatting.GOLD), true);
            } else {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.samovar_ready", be.getCups()).withStyle(ChatFormatting.GREEN), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}

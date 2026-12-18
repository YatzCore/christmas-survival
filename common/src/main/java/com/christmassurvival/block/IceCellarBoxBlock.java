package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.thermal.IceCellarRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Center core for the 3x3x3 Freezer multiblock: surround with 26 Ice/Packed Ice/Lake Ice blocks
 * in a 3x3x3 cube and it automatically transforms into a 4-rack Freezer Vault.
 */
public class IceCellarBoxBlock extends BaseEntityBlock {
    public static final MapCodec<IceCellarBoxBlock> CODEC = simpleCodec(IceCellarBoxBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public IceCellarBoxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FORMED); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new IceCellarBoxBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.ICE_CELLAR_BOX.get(), IceCellarBoxBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof IceCellarBoxBlockEntity be) {
            be.tryForm(sl, placer instanceof Player p ? p : null);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof IceCellarBoxBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel sl && !be.isFormed()) {
            if (!be.tryForm(sl, player)) {
                if (player instanceof ServerPlayer sp) {
                    int n = be.countShellIce(sl);
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_unformed", n, IceCellarRules.SHELL_BLOCKS)
                            .withStyle(ChatFormatting.YELLOW), true);
                }
                return ItemInteractionResult.sidedSuccess(false);
            }
        }
        if (IceCellarRules.matchRecipe(stack) != null) {
            if (level instanceof ServerLevel sl) {
                if (be.insertItem(sl, stack)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    sl.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 1.15f);
                    if (player instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_loaded",
                                be.occupiedRacks(), IceCellarRules.MAX_RACKS).withStyle(ChatFormatting.AQUA), true);
                    }
                } else if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_full",
                            IceCellarRules.MAX_RACKS).withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof IceCellarBoxBlockEntity be) {
            if (!be.isFormed() && !be.tryForm(sl, player)) {
                if (player instanceof ServerPlayer sp) {
                    int n = be.countShellIce(sl);
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_unformed", n, IceCellarRules.SHELL_BLOCKS)
                            .withStyle(ChatFormatting.YELLOW), true);
                }
                return InteractionResult.CONSUME;
            }
            List<ItemStack> out = be.extractItems(!player.isSecondaryUseActive());
            if (!out.isEmpty()) {
                for (ItemStack item : out) {
                    if (!player.getInventory().add(item)) {
                        Block.popResource(sl, player.blockPosition().above(), item);
                    }
                }
                sl.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65f, 1.2f);
            } else if (player instanceof ServerPlayer sp) {
                int used = be.occupiedRacks();
                if (used > 0) {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_progress",
                            used, IceCellarRules.MAX_RACKS, be.highestProgressPercent()).withStyle(ChatFormatting.AQUA), true);
                } else {
                    sp.displayClientMessage(Component.translatable("message.christmassurvival.freezer_ready",
                            IceCellarRules.MAX_RACKS).withStyle(ChatFormatting.AQUA), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof IceCellarBoxBlockEntity be) {
            be.unformFromPartBreak(null);
            be.dropAllContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}

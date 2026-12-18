package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.delivery.GiftLootTable;
import com.christmassurvival.karma.KarmaTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GiftBoxBlock extends BaseEntityBlock {
    public static final MapCodec<GiftBoxBlock> CODEC = simpleCodec(GiftBoxBlock::new);
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 2);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

    public GiftBoxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(VARIANT, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GiftBoxBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            openGift(serverLevel, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level instanceof ServerLevel serverLevel) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof GiftBoxBlockEntity giftBe) {
                dropGiftContents(serverLevel, pos, giftBe);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private void openGift(ServerLevel level, BlockPos pos) {
        // Removing the block triggers onRemove -> dropGiftContents
        level.removeBlock(pos, false);
        level.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 22, 0.35, 0.35, 0.35, 0.08);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.04);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.85f, 1.35f);
    }

    private void dropGiftContents(ServerLevel level, BlockPos pos, GiftBoxBlockEntity giftBe) {
        List<ItemStack> items = GiftLootTable.rollLoot(
                giftBe.getTier(),
                giftBe.hasTreeBonus(),
                giftBe.hasBaubles(),
                giftBe.hasOrnaments(),
                giftBe.hasGarland(),
                giftBe.hasGrandStar(),
                giftBe.getBonusRolls(),
                level.random
        );
        for (ItemStack item : items) {
            Block.popResource(level, pos, item);
        }
        if (giftBe.getWishlistTheme() != null && giftBe.getTier().isNice()) {
            for (ItemStack wished : com.christmassurvival.delivery.WishlistMailRules.rollThemedItems(
                    giftBe.getWishlistTheme(), giftBe.getTier(), level.random)) {
                Block.popResource(level, pos, wished);
            }
        }
    }
}

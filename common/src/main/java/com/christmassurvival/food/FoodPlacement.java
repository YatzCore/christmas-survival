package com.christmassurvival.food;

import com.christmassurvival.block.MugClusterBlock;
import com.christmassurvival.block.MugClusterBlockEntity;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Shared placement logic for placing mod foods and empty vessels onto sturdy top surfaces.
 * Non-top clicks or invalid targets return {@link InteractionResult#PASS} so normal eating/drinking still works.
 */
public final class FoodPlacement {
    private FoodPlacement() {}

    public static InteractionResult tryPlaceBlock(UseOnContext ctx, @Nullable Supplier<? extends Block> blockSupplier,
                                                  SoundEvent placeSound) {
        if (blockSupplier == null) return InteractionResult.PASS;
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        Level level = ctx.getLevel();
        BlockPlaceContext placeCtx = new BlockPlaceContext(ctx);
        BlockPos clickedPos = ctx.getClickedPos();
        boolean clickedReplaceable = level.getBlockState(clickedPos).canBeReplaced(placeCtx);
        if (ctx.getClickedFace() != Direction.UP && !clickedReplaceable) {
            return InteractionResult.PASS;
        }
        if (!placeCtx.canPlace()) {
            return InteractionResult.PASS;
        }

        Block block = blockSupplier.get();
        BlockState state = block.getStateForPlacement(placeCtx);
        if (state == null) return InteractionResult.PASS;

        BlockPos placePos = placeCtx.getClickedPos();
        if (!state.canSurvive(level, placePos)) {
            return InteractionResult.PASS;
        }
        if (!level.isUnobstructed(state, placePos, CollisionContext.of(player))) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            level.setBlock(placePos, state, Block.UPDATE_ALL);
            level.playSound(null, placePos, placeSound, SoundSource.BLOCKS, 0.8f, 1.05f);
            level.gameEvent(GameEvent.BLOCK_PLACE, placePos, GameEvent.Context.of(player, state));
            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static InteractionResult tryPlaceMug(UseOnContext ctx, @Nullable MugType mugType) {
        if (mugType == null || ModBlocks.PLACED_MUGS == null) return InteractionResult.PASS;
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        Level level = ctx.getLevel();
        BlockPlaceContext placeCtx = new BlockPlaceContext(ctx);
        BlockPos clickedPos = ctx.getClickedPos();
        boolean clickedReplaceable = level.getBlockState(clickedPos).canBeReplaced(placeCtx);
        if (ctx.getClickedFace() != Direction.UP && !clickedReplaceable) {
            return InteractionResult.PASS;
        }
        if (!placeCtx.canPlace()) {
            return InteractionResult.PASS;
        }

        MugClusterBlock block = ModBlocks.PLACED_MUGS.get();
        BlockState state = block.getStateForPlacement(placeCtx);
        if (state == null) return InteractionResult.PASS;

        BlockPos placePos = placeCtx.getClickedPos();
        if (!state.canSurvive(level, placePos)) {
            return InteractionResult.PASS;
        }
        if (!level.isUnobstructed(state, placePos, CollisionContext.of(player))) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            level.setBlock(placePos, state, Block.UPDATE_ALL);
            if (level.getBlockEntity(placePos) instanceof MugClusterBlockEntity be) {
                be.setInitialMug(mugType);
                level.sendBlockUpdated(placePos, state, state, Block.UPDATE_ALL);
            }
            level.playSound(null, placePos, SoundEvents.DECORATED_POT_PLACE, SoundSource.BLOCKS, 0.75f, 1.15f);
            level.gameEvent(GameEvent.BLOCK_PLACE, placePos, GameEvent.Context.of(player, state));
            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static void giveOrDrop(Player player, ItemStack stack) {
        if (stack.isEmpty() || player.getAbilities().instabuild) return;
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}

package com.christmassurvival.block;

import com.christmassurvival.sports.RinkZoneTracker;
import com.christmassurvival.sports.SportsMatchManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Frozen-lake Curling Target House ("The Button"): flat ice-painted red/white/blue bullseye marker.
 * Stones glide smoothly right over it, and Right-Clicking (or blowing the Referee Whistle) scores the Curling End!
 */
public class CurlingHouseBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public CurlingHouseBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty(); // Smooth zero-bump glide for curling stones and skaters!
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            RinkZoneTracker.registerCurlingHouse(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide() && !state.is(newState.getBlock())) {
            RinkZoneTracker.unregisterCurlingHouse(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sl) {
            SportsMatchManager.setCurlingHouse(sl, pos);
            RinkZoneTracker.registerCurlingHouse(sl, pos);
            RinkZoneTracker.resurfaceIce(sl, pos, 14);
            if (placer instanceof Player p) {
                p.displayClientMessage(Component.translatable("message.christmassurvival.curling_house_set")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) {
            SportsMatchManager.setCurlingHouse(sl, pos);
            SportsMatchManager.scoreCurlingEnd(sl, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

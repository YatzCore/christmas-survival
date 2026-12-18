package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.AirTemperature;
import com.christmassurvival.thermal.GreenhouseManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Greenhouse Clementine Tree leaves: ripen with bright orange clementines when kept warm
 * inside a Winter Greenhouse (or mild climates) and can be harvested directly with Right-Click.
 */
public class ClementineLeavesBlock extends LeavesBlock {
    public static final MapCodec<ClementineLeavesBlock> CODEC = simpleCodec(ClementineLeavesBlock::new);
    public static final BooleanProperty FRUITING = BooleanProperty.create("fruiting");

    public ClementineLeavesBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(DISTANCE, 7)
                .setValue(PERSISTENT, true)
                .setValue(WATERLOGGED, false)
                .setValue(FRUITING, false));
    }

    @Override
    public MapCodec<? extends LeavesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FRUITING);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(FRUITING) || super.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        if (!state.getValue(FRUITING) && (GreenhouseManager.isInGreenhouse(level, pos) || AirTemperature.at(level, pos).c() >= 8.0f)) {
            if (random.nextInt(5) == 0) {
                level.setBlock(pos, state.setValue(FRUITING, true), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(FRUITING) && ModItems.CLEMENTINE != null) {
            if (!level.isClientSide()) {
                int count = 1 + level.random.nextInt(2);
                popResource(level, pos, new ItemStack(ModItems.CLEMENTINE.get(), count));
                level.setBlock(pos, state.setValue(FRUITING, false), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.85f, 1.15f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }
}

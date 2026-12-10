package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class FestiveSaplingBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<FestiveSaplingBlock> CODEC = simpleCodec(FestiveSaplingBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

    public FestiveSaplingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.FARMLAND);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (ChristmasTreeBlock.hasHeadroom(level, pos, 1, TreeStage.SMALL.getHeightBlocks() - 1)) {
            ChristmasTreeBlock.placeTree(level, pos, TreeStage.SMALL);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 16, 0.5, 0.7, 0.5, 0.04);
        }
    }

    /**
     * Checks whether pos belongs to a 2x2 grid of FestiveSaplingBlocks and grows Stage 4 (HUGE) if headroom is clear.
     */
    public static boolean tryGrowHugeTree(ServerLevel level, BlockPos pos, @Nullable ServerPlayer player) {
        BlockPos nwCorner = find2x2Corner(level, pos);
        if (nwCorner == null) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.huge_need_2x2").withStyle(ChatFormatting.YELLOW), true);
            }
            return false;
        }
        if (!ChristmasTreeBlock.hasHeadroom(level, nwCorner, 1, TreeStage.HUGE.getHeightBlocks() - 1)) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.tree_no_room").withStyle(ChatFormatting.RED), true);
            }
            return false;
        }

        // Clear all 4 saplings
        level.setBlock(nwCorner, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(nwCorner.east(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(nwCorner.south(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(nwCorner.east().south(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

        ChristmasTreeBlock.placeTree(level, nwCorner, TreeStage.HUGE);
        level.sendParticles(ParticleTypes.SNOWFLAKE, nwCorner.getX() + 0.5, nwCorner.getY() + 3.0, nwCorner.getZ() + 0.5, 50, 1.4, 2.5, 1.4, 0.06);
        level.sendParticles(ParticleTypes.END_ROD, nwCorner.getX() + 0.5, nwCorner.getY() + 3.5, nwCorner.getZ() + 0.5, 30, 1.0, 2.0, 1.0, 0.05);
        level.playSound(null, nwCorner, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0f, 1.15f);
        return true;
    }

    @Nullable
    private static BlockPos find2x2Corner(ServerLevel level, BlockPos pos) {
        int[][] offsets = {{0, 0}, {-1, 0}, {0, -1}, {-1, -1}};
        for (int[] off : offsets) {
            BlockPos corner = pos.offset(off[0], 0, off[1]);
            if (isSapling(level, corner)
                    && isSapling(level, corner.east())
                    && isSapling(level, corner.south())
                    && isSapling(level, corner.east().south())) {
                return corner;
            }
        }
        return null;
    }

    private static boolean isSapling(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof FestiveSaplingBlock;
    }
}

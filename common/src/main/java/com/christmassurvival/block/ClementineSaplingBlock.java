package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.thermal.AirTemperature;
import com.christmassurvival.thermal.GreenhouseManager;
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

/**
 * Greenhouse Clementine Sapling: thrives inside a sealed, warmed Winter Greenhouse and grows into
 * a compact indoor fruiting citrus tree.
 */
public class ClementineSaplingBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<ClementineSaplingBlock> CODEC = simpleCodec(ClementineSaplingBlock::new);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 11, 12);

    public ClementineSaplingBlock(Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<? extends BushBlock> codec() { return CODEC; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!ChristmasSeason.isSnowAndIceActive() || GreenhouseManager.isInGreenhouse(level, pos) || AirTemperature.at(level, pos).c() >= 8.0f) {
            if (random.nextInt(5) == 0) {
                growTree(level, pos, random);
            }
        }
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel sl)) return true;
        if (!ChristmasSeason.isSnowAndIceActive() || GreenhouseManager.isInGreenhouse(sl, pos) || AirTemperature.at(sl, pos).c() >= 8.0f) {
            return true;
        }
        ServerPlayer sp = sl.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(pos).inflate(6.0))
                .stream().findFirst().orElse(null);
        if (sp != null) {
            sp.displayClientMessage(Component.translatable("message.christmassurvival.clementine_need_greenhouse")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        return false;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        growTree(level, pos, random);
    }

    public static boolean growTree(ServerLevel level, BlockPos pos, RandomSource random) {
        if (ModBlocks.CLEMENTINE_LEAVES == null) return false;
        for (int dy = 1; dy <= 3; dy++) {
            if (!level.getBlockState(pos.above(dy)).canBeReplaced()) return false;
        }
        level.setBlock(pos, Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(pos.above(), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_ALL);
        BlockState leaf = ModBlocks.CLEMENTINE_LEAVES.get().defaultBlockState().setValue(ClementineLeavesBlock.PERSISTENT, true);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 2; dy <= 3; dy++) {
                    if (dy == 3 && Math.abs(dx) + Math.abs(dz) > 1) continue;
                    BlockPos p = pos.offset(dx, dy, dz);
                    if (level.getBlockState(p).canBeReplaced()) {
                        level.setBlock(p, leaf.setValue(ClementineLeavesBlock.FRUITING, random.nextFloat() < 0.45f), Block.UPDATE_ALL);
                    }
                }
            }
        }
        level.playSound(null, pos, SoundEvents.CHORUS_FLOWER_GROW, SoundSource.BLOCKS, 0.8f, 1.2f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 12, 0.6, 0.6, 0.6, 0.03);
        return true;
    }
}

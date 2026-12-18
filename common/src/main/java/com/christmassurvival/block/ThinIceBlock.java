package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Fragile freshly-frozen Thin Ice (cracks 0..2).
 * Sneaking or tiny light mobs cross safely; walking cracks it progressively with eerie
 * creaks; sprinting, jumping, or heavy mobs shatter it and plunge into freezing water!
 * Over time in winter cold, intact Thin Ice thickens into solid vanilla Ice.
 */
public class ThinIceBlock extends HalfTransparentBlock {
    public static final MapCodec<ThinIceBlock> CODEC = simpleCodec(ThinIceBlock::new);
    public static final IntegerProperty CRACKS = IntegerProperty.create("cracks", 0, 2);

    public ThinIceBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CRACKS, 0));
    }

    @Override
    public MapCodec<? extends HalfTransparentBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CRACKS);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacentState, Direction side) {
        // Thin Ice, Lake Ice and vanilla Ice read as one frozen surface: no internal faces (grid lines) between them
        return adjacentState.is(this) || adjacentState.is(Blocks.ICE) || adjacentState.getBlock() instanceof LakeIceBlock
                || super.skipRendering(state, adjacentState, side);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance);
        if (!(level instanceof ServerLevel sl)) return;
        if (isTooLightToCrack(entity)) return;
        if (com.christmassurvival.wearable.WearableEffects.thinIceCrackMultiplier(entity) <= 0.0f) return;

        if (fallDistance >= 1.2f) {
            com.christmassurvival.surveillance.SurveillanceTracker.onThinIceVictimStep(entity, sl);
            shatter(sl, pos, true);
        } else if (fallDistance >= 0.45f) {
            com.christmassurvival.surveillance.SurveillanceTracker.onThinIceVictimStep(entity, sl);
            advanceCrack(sl, pos, state, true);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!(level instanceof ServerLevel sl)) return;
        boolean loadedSled = isLoadedSled(entity);
        if (!(entity instanceof LivingEntity) && !loadedSled) return;
        if (isTooLightToCrack(entity)) return;

        // Sneaking players distribute their weight and cross Thin Ice safely!
        if (entity.isShiftKeyDown()) return;

        // A sled with riders on it counts as heavy: a fast run can make it across, a slow one breaks through.
        boolean heavy = entity.getBbWidth() >= 1.05f || loadedSled;
        boolean sprinting = entity.isSprinting();
        float chance;
        if (sprinting || heavy) {
            chance = 0.22f; // Rapid crack & shatter when sprinting or heavy mob!
        } else {
            chance = 0.055f; // Gradual tense cracking when walking normally (~1.5s across 3 stages)
        }

        chance *= com.christmassurvival.wearable.WearableEffects.thinIceCrackMultiplier(entity); // skates bite in

        if (sl.random.nextFloat() < chance) {
            com.christmassurvival.surveillance.SurveillanceTracker.onThinIceVictimStep(entity, sl);
            advanceCrack(sl, pos, state, sprinting || heavy);
        }
    }

    public static boolean isTooLightToCrack(Entity entity) {
        if (entity instanceof com.christmassurvival.vehicle.LedyankaEntity) return true;
        if (isLoadedSled(entity)) return false;
        // Tiny light animals (chickens, rabbits, cats, foxes, bats) glide across Thin Ice safely!
        return (entity.getBbWidth() * entity.getBbHeight()) < 0.42f;
    }

    private static boolean isLoadedSled(Entity entity) {
        if (entity instanceof com.christmassurvival.vehicle.LedyankaEntity) return false;
        return entity instanceof com.christmassurvival.vehicle.SledEntity sled && sled.isVehicle();
    }

    public static void advanceCrack(ServerLevel level, BlockPos pos, BlockState state, boolean chainRipple) {
        if (!(state.getBlock() instanceof ThinIceBlock)) return;
        int cracks = state.getValue(CRACKS);
        if (cracks >= 2) {
            shatter(level, pos, chainRipple);
        } else {
            level.setBlock(pos, state.setValue(CRACKS, cracks + 1), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.75f, 0.75f + cracks * 0.15f);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
                    6, 0.3, 0.08, 0.3, 0.05);
        }
    }

    public static void shatter(ServerLevel level, BlockPos pos, boolean rippleNeighbors) {
        BlockState old = level.getBlockState(pos);
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0f, 0.9f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, old),
                pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                16, 0.35, 0.2, 0.35, 0.08);
        level.sendParticles(ParticleTypes.SPLASH,
                pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                12, 0.35, 0.2, 0.35, 0.1);

        if (rippleNeighbors) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos adj = pos.relative(dir);
                BlockState adjState = level.getBlockState(adj);
                if (adjState.getBlock() instanceof ThinIceBlock && level.random.nextFloat() < 0.55f) {
                    int c = adjState.getValue(CRACKS);
                    if (c < 2) {
                        level.setBlock(adj, adjState.setValue(CRACKS, c + 1), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }
}

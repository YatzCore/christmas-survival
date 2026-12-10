package com.christmassurvival.fishing;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.food.PlacedFoodRules;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Oak carving platter holding a smoked or cured winter fish carved and eaten portion-by-portion (1..6 servings).
 * Nutrition, warmth, portion count, and rendered fish scale all reflect the caught fish's weight and species.
 */
public class PlacedCookedFishBlock extends BaseEntityBlock {
    public static final MapCodec<PlacedCookedFishBlock> CODEC = simpleCodec(PlacedCookedFishBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty PORTIONS = IntegerProperty.create("portions", 1, 6);

    private static final VoxelShape SHAPE_NS = Block.box(1, 0, 2, 15, 5, 14);
    private static final VoxelShape SHAPE_EW = Block.box(2, 0, 1, 14, 5, 15);

    public PlacedCookedFishBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PORTIONS, 2));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PORTIONS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(PORTIONS, 2);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction dir = state.getValue(FACING);
        return (dir == Direction.EAST || dir == Direction.WEST) ? SHAPE_EW : SHAPE_NS;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return dir == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlacedCookedFishBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof PlacedCookedFishBlockEntity be) {
            return be.toItemStack();
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof PlacedCookedFishBlockEntity fishBe && fishBe.isUntouched()) {
            return List.of(fishBe.toItemStack());
        }
        return List.of();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof PlacedCookedFishBlockEntity be)) return;
        if (be.getFishData().cured()) return;
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.34;
            double y = pos.getY() + 0.24;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.004, 0.014 + random.nextDouble() * 0.008, (random.nextDouble() - 0.5) * 0.004);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlacedCookedFishBlockEntity be)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            if (!be.isUntouched()) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                FoodPlacement.giveOrDrop(player, be.toItemStack());
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        CookedFishData data = be.getFishData();
        FishFoodRules.Stats stats = data.stats();
        boolean alwaysEdible = data.trophy() || data.cured();
        if (!player.canEat(alwaysEdible)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            int max = Math.max(1, be.getMaxPortions());
            int remainingBefore = Math.max(1, be.getRemainingPortions());
            int eatenIndex = max - remainingBefore;
            int nutrition = PlacedFoodRules.sliceNutrition(stats.totalNutrition(), max, eatenIndex);
            player.getFoodData().eat(nutrition, stats.saturationModifier());

            float frost = PlacedFoodRules.sliceWarmth(stats.frostClear(), max);
            float glow = PlacedFoodRules.sliceWarmth(stats.glowGain(), max);
            float dry = PlacedFoodRules.sliceWarmth(stats.drySoaked(), max);
            if (frost > 0f || glow > 0f || dry > 0f) {
                ThermalManager.applyWarmth(player, frost, glow, dry);
            }
            if (data.trophy()) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 5, 0));
            }
            if (data.cured()) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 10, 0));
            }

            level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.85f, 1.05f);
            level.gameEvent(player, GameEvent.EAT, pos);

            be.decrementPortion();
            int nextRemaining = be.getRemainingPortions();
            if (nextRemaining <= 0) {
                level.removeBlock(pos, false);
            } else {
                BlockState nextState = state.setValue(PORTIONS, Math.max(1, Math.min(6, nextRemaining)));
                level.setBlock(pos, nextState, Block.UPDATE_ALL);
                level.sendBlockUpdated(pos, nextState, nextState, Block.UPDATE_ALL);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

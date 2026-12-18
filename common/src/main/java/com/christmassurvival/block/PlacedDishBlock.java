package com.christmassurvival.block;

import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.food.PlacedFoodRules;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 3-serving feast bowl or Russian clay pot block. Visibly depletes across 3 servings, emits gentle rising steam
 * when hot, and leaves behind an empty bowl (servings=0) or transitions into {@link PlacedClayPotBlock}.
 */
public class PlacedDishBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty SERVINGS = IntegerProperty.create("servings", 0, 3);
    public static final int MAX_SERVINGS = 3;

    public record Spec(
            Supplier<? extends Item> sourceItem,
            Supplier<? extends Item> containerItem,
            boolean clayPot,
            boolean steaming,
            boolean drinkSound,
            int totalNutrition,
            float saturationModifier,
            float frostClear,
            float glowGain,
            float drySoaked,
            boolean alwaysEdible,
            @Nullable Consumer<ServerPlayer> onServing,
            VoxelShape shape
    ) {}

    private final Spec spec;

    public PlacedDishBlock(Properties properties, Spec spec) {
        super(properties);
        this.spec = spec;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(SERVINGS, MAX_SERVINGS));
    }

    public Spec getSpec() {
        return spec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SERVINGS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(SERVINGS, MAX_SERVINGS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return spec.shape();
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

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(SERVINGS) == MAX_SERVINGS
                ? new ItemStack(spec.sourceItem().get())
                : new ItemStack(spec.containerItem().get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!spec.steaming() || state.getValue(SERVINGS) <= 0) return;
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            double y = pos.getY() + (spec.clayPot() ? 0.54 : 0.36);
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.22;
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.004, 0.015 + random.nextDouble() * 0.008, (random.nextDouble() - 0.5) * 0.004);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int servings = state.getValue(SERVINGS);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                Item dropItem = servings == MAX_SERVINGS ? spec.sourceItem().get() : spec.containerItem().get();
                FoodPlacement.giveOrDrop(player, new ItemStack(dropItem));
                level.removeBlock(pos, false);
                level.playSound(null, pos,
                        spec.clayPot() ? SoundEvents.DECORATED_POT_STEP : SoundEvents.ITEM_PICKUP,
                        SoundSource.PLAYERS, 0.6f, 1.15f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (servings <= 0) {
            return InteractionResult.PASS;
        }
        if (!player.canEat(spec.alwaysEdible())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            int servingIndex = MAX_SERVINGS - servings;
            int nutrition = PlacedFoodRules.sliceNutrition(spec.totalNutrition(), MAX_SERVINGS, servingIndex);
            player.getFoodData().eat(nutrition, spec.saturationModifier());
            float frost = PlacedFoodRules.sliceWarmth(spec.frostClear(), MAX_SERVINGS);
            float glow = PlacedFoodRules.sliceWarmth(spec.glowGain(), MAX_SERVINGS);
            float dry = PlacedFoodRules.sliceWarmth(spec.drySoaked(), MAX_SERVINGS);
            if (frost > 0f || glow > 0f || dry > 0f) {
                ThermalManager.applyWarmth(player, frost, glow, dry);
            }
            if (spec.onServing() != null && player instanceof ServerPlayer sp) {
                spec.onServing().accept(sp);
            }
            if (player instanceof ServerPlayer sp && level instanceof net.minecraft.server.level.ServerLevel sl) {
                com.christmassurvival.surveillance.SurveillanceTracker.onFeastEaten(sp, sl, pos);
            }
            SoundEvent sound = spec.drinkSound() ? SoundEvents.GENERIC_DRINK : SoundEvents.GENERIC_EAT;
            level.playSound(null, pos, sound, SoundSource.PLAYERS, 0.8f, 1.05f);
            level.gameEvent(player, GameEvent.EAT, pos);

            int next = servings - 1;
            if (next <= 0 && spec.clayPot() && ModBlocks.PLACED_CLAY_POT != null) {
                BlockState emptyPot = ModBlocks.PLACED_CLAY_POT.get().defaultBlockState()
                        .setValue(PlacedClayPotBlock.FACING, state.getValue(FACING));
                level.setBlock(pos, emptyPot, Block.UPDATE_ALL);
            } else {
                level.setBlock(pos, state.setValue(SERVINGS, next), Block.UPDATE_ALL);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

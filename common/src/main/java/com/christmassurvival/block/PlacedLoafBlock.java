package com.christmassurvival.block;

import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.food.PlacedFoodRules;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * 4-slice placeable festive loaf/pastry/fruitcake block. Splits total nutrition and warmth across 4 slices
 * while firing the item's full special effect on every slice.
 */
public class PlacedLoafBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, 3);
    public static final int TOTAL_SLICES = 4;

    public record Spec(
            Supplier<? extends Item> sourceItem,
            int totalNutrition,
            float saturationModifier,
            float frostClear,
            float glowGain,
            float drySoaked,
            boolean alwaysEdible,
            SoundEvent eatSound,
            float eatPitch,
            @Nullable Consumer<ServerPlayer> onBite,
            VoxelShape[] shapes
    ) {}

    private final Spec spec;

    public PlacedLoafBlock(Properties properties, Spec spec) {
        super(properties);
        this.spec = spec;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(BITES, 0));
    }

    public Spec getSpec() {
        return spec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BITES);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(BITES, 0);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int bites = state.getValue(BITES);
        return spec.shapes()[Math.min(bites, spec.shapes().length - 1)];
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
        return new ItemStack(spec.sourceItem().get());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int bites = state.getValue(BITES);
        if (player.isShiftKeyDown()) {
            if (bites != 0) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                FoodPlacement.giveOrDrop(player, new ItemStack(spec.sourceItem().get()));
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!player.canEat(spec.alwaysEdible())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            int nutrition = PlacedFoodRules.sliceNutrition(spec.totalNutrition(), TOTAL_SLICES, bites);
            player.getFoodData().eat(nutrition, spec.saturationModifier());
            float frost = PlacedFoodRules.sliceWarmth(spec.frostClear(), TOTAL_SLICES);
            float glow = PlacedFoodRules.sliceWarmth(spec.glowGain(), TOTAL_SLICES);
            float dry = PlacedFoodRules.sliceWarmth(spec.drySoaked(), TOTAL_SLICES);
            if (frost > 0f || glow > 0f || dry > 0f) {
                ThermalManager.applyWarmth(player, frost, glow, dry);
            }
            if (spec.onBite() != null && player instanceof ServerPlayer sp) {
                spec.onBite().accept(sp);
            }
            level.playSound(null, pos, spec.eatSound(), SoundSource.PLAYERS, 0.85f, spec.eatPitch());
            level.gameEvent(player, GameEvent.EAT, pos);

            if (bites < TOTAL_SLICES - 1) {
                level.setBlock(pos, state.setValue(BITES, bites + 1), Block.UPDATE_ALL);
            } else {
                level.removeBlock(pos, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

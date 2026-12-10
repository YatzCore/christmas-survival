package com.christmassurvival.block;

import com.christmassurvival.food.FestiveFood;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
 * Stackable ceramic plate holding 1..4 golden portions (Bliny, Caviar Bliny, or Fish Cutlets).
 * Right-click with the same food item to stack higher, Right-click empty-handed to eat one portion
 * off the top, or Shift+Right-Click to pick one up.
 */
public class PlacedBlinyBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty COUNT = IntegerProperty.create("count", 1, com.christmassurvival.food.PlacedFoodRules.MAX_BLINY);

    private static final VoxelShape[] SHAPES = {
            Block.box(2, 0, 2, 14, 3, 14),
            Block.box(2, 0, 2, 14, 4, 14),
            Block.box(2, 0, 2, 14, 5, 14),
            Block.box(2, 0, 2, 14, 6, 14)
    };

    public record Spec(
            Supplier<? extends Item> sourceItem,
            int nutrition,
            float saturationModifier,
            float frostClear,
            float glowGain,
            float drySoaked,
            boolean alwaysEdible,
            @Nullable Consumer<ServerPlayer> onEat
    ) {}

    private final Spec spec;

    public PlacedBlinyBlock(Properties properties) {
        this(properties, false);
    }

    public PlacedBlinyBlock(Properties properties, boolean caviar) {
        this(properties, caviar
                ? new Spec(() -> ModItems.CAVIAR_BLINY.get(), 10, 0.9f, 20f, 30f, 10f, true, sp -> {
                    sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 10, 0));
                    sp.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LUCK, 20 * 120, 0));
                    FestiveFood.bliny(sp);
                })
                : new Spec(() -> ModItems.BLINY.get(), 6, 0.6f, 10f, 15f, 0f, false, FestiveFood::bliny));
    }

    public PlacedBlinyBlock(Properties properties, Spec spec) {
        super(properties);
        this.spec = spec;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(COUNT, 1));
    }

    public Spec getSpec() {
        return spec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COUNT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(COUNT, 1);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(COUNT) - 1];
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(spec.sourceItem().get()) && !player.isShiftKeyDown()) {
            int count = state.getValue(COUNT);
            if (count >= com.christmassurvival.food.PlacedFoodRules.MAX_BLINY) {
                return ItemInteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(COUNT, count + 1), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.65f, 1.15f);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int count = state.getValue(COUNT);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                FoodPlacement.giveOrDrop(player, new ItemStack(spec.sourceItem().get()));
                if (count > 1) {
                    level.setBlock(pos, state.setValue(COUNT, count - 1), Block.UPDATE_ALL);
                } else {
                    level.removeBlock(pos, false);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!player.canEat(spec.alwaysEdible())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.getFoodData().eat(spec.nutrition(), spec.saturationModifier());
            if (spec.frostClear() > 0f || spec.glowGain() > 0f || spec.drySoaked() > 0f) {
                ThermalManager.applyWarmth(player, spec.frostClear(), spec.glowGain(), spec.drySoaked());
            }
            if (spec.onEat() != null && player instanceof ServerPlayer sp) {
                spec.onEat().accept(sp);
            }
            level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.85f, 1.05f);
            level.gameEvent(player, GameEvent.EAT, pos);
            if (count > 1) {
                level.setBlock(pos, state.setValue(COUNT, count - 1), Block.UPDATE_ALL);
            } else {
                level.removeBlock(pos, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

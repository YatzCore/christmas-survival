package com.christmassurvival.block;

import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.FirewoodRules;
import com.christmassurvival.thermal.HeatSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Stackable Firewood Pile (Поленница): holds 1..4 layers (4 firewood pieces per layer, up to 16 per block).
 * Covered outdoor/indoor piles gradually season Split Firewood into drier Seasoned Firewood.
 */
public class FirewoodPileBlock extends Block {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 4);
    public static final BooleanProperty SEASONED = BooleanProperty.create("seasoned");

    private static final VoxelShape[] SHAPES = {
            Block.box(1, 0, 1, 15, 4, 15),
            Block.box(1, 0, 1, 15, 8, 15),
            Block.box(1, 0, 1, 15, 12, 15),
            Block.box(1, 0, 1, 15, 16, 15)
    };

    public FirewoodPileBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LAYERS, 1)
                .setValue(SEASONED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LAYERS, SEASONED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[Math.max(0, Math.min(3, state.getValue(LAYERS) - 1))];
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(SEASONED);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SEASONED)) return;
        // Covered/sheltered piles dry cleanly into Seasoned Firewood
        if (!HeatSources.isWeatherExposed(level, pos) && random.nextFloat() < FirewoodRules.SEASONING_RANDOM_TICK_CHANCE) {
            level.setBlock(pos, state.setValue(SEASONED, true), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        boolean isSplit = FirewoodRules.isSplitFirewood(stack);
        boolean isSeasoned = FirewoodRules.isSeasonedFirewood(stack);
        if (!isSplit && !isSeasoned) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int cur = state.getValue(LAYERS);
        if (cur >= 4) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            boolean keepSeasoned = state.getValue(SEASONED) && isSeasoned;
            level.setBlock(pos, state.setValue(LAYERS, cur + 1).setValue(SEASONED, keepSeasoned), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.75f, 0.95f + cur * 0.08f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int cur = state.getValue(LAYERS);
        boolean seasoned = state.getValue(SEASONED);
        if (!level.isClientSide()) {
            var item = (seasoned && ModItems.SEASONED_FIREWOOD != null)
                    ? ModItems.SEASONED_FIREWOOD.get()
                    : (ModItems.SPLIT_FIREWOOD != null ? ModItems.SPLIT_FIREWOOD.get() : null);
            if (item != null) {
                int take = player.isSecondaryUseActive() ? cur : 1;
                ItemStack drop = new ItemStack(item, take);
                if (!player.getInventory().add(drop)) {
                    Block.popResource(level, pos.above(), drop);
                }
                int rem = cur - take;
                if (rem <= 0) {
                    level.removeBlock(pos, false);
                } else {
                    level.setBlock(pos, state.setValue(LAYERS, rem), Block.UPDATE_ALL);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7f, 1.1f);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        boolean seasoned = state.getValue(SEASONED);
        if (seasoned && ModItems.SEASONED_FIREWOOD != null) return new ItemStack(ModItems.SEASONED_FIREWOOD.get());
        if (ModItems.SPLIT_FIREWOOD != null) return new ItemStack(ModItems.SPLIT_FIREWOOD.get());
        return ItemStack.EMPTY;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        int layers = state.getValue(LAYERS);
        boolean seasoned = state.getValue(SEASONED);
        var item = (seasoned && ModItems.SEASONED_FIREWOOD != null)
                ? ModItems.SEASONED_FIREWOOD.get()
                : (ModItems.SPLIT_FIREWOOD != null ? ModItems.SPLIT_FIREWOOD.get() : null);
        return item != null ? List.of(new ItemStack(item, layers)) : List.of();
    }
}

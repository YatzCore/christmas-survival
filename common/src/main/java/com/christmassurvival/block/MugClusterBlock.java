package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.food.MugType;
import com.christmassurvival.food.PlacedFoodRules;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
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

import java.util.Arrays;
import java.util.List;

/**
 * Holds 1..4 placed mugs (any mix of warm drinks and empty Ceramic Mugs) in a single block space.
 * Right-click with another mug to add it, Right-click empty-handed to sip the nearest full mug (leaving
 * an empty mug in-place), or Shift+Right-Click to pick up the nearest mug.
 */
public class MugClusterBlock extends BaseEntityBlock {
    public static final MapCodec<MugClusterBlock> CODEC = simpleCodec(MugClusterBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty COUNT = IntegerProperty.create("count", 1, PlacedFoodRules.MAX_MUGS);

    private static final VoxelShape[] SHAPES = {
            Block.box(5, 0, 5, 11, 6, 11),
            Block.box(2, 0, 4, 14, 6, 12),
            Block.box(2, 0, 2, 14, 6, 14),
            Block.box(1, 0, 1, 15, 6, 15)
    };

    public MugClusterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(COUNT, 1));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COUNT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MugClusterBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof MugClusterBlockEntity be && !be.getMugs().isEmpty()) {
            List<MugType> mugs = be.getMugs();
            return mugs.get(mugs.size() - 1).toItemStack();
        }
        return new ItemStack(ModItems.CERAMIC_MUG.get());
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof MugClusterBlockEntity mugBe) {
            return mugBe.toDropStacks();
        }
        return List.of();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof MugClusterBlockEntity be)) return;
        List<MugType> mugs = be.getMugs();
        int count = mugs.size();
        int facing2D = state.getValue(FACING).get2DDataValue();
        for (int i = 0; i < count; i++) {
            if (!mugs.get(i).isSteaming()) continue;
            if (random.nextInt(4) == 0) {
                double[] off = PlacedFoodRules.mugSlotOffset(count, i, facing2D);
                double x = pos.getX() + off[0] + (random.nextDouble() - 0.5) * 0.08;
                double y = pos.getY() + 0.36;
                double z = pos.getZ() + off[1] + (random.nextDouble() - 0.5) * 0.08;
                level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z,
                        (random.nextDouble() - 0.5) * 0.003, 0.014 + random.nextDouble() * 0.007, (random.nextDouble() - 0.5) * 0.003);
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        MugType held = MugType.fromItem(stack.getItem());
        if (held != null && !player.isShiftKeyDown()) {
            int count = state.getValue(COUNT);
            if (count >= PlacedFoodRules.MAX_MUGS) {
                return ItemInteractionResult.FAIL;
            }
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MugClusterBlockEntity be) {
                if (be.addMug(held)) {
                    BlockState next = state.setValue(COUNT, Math.min(PlacedFoodRules.MAX_MUGS, be.count()));
                    level.setBlock(pos, next, Block.UPDATE_ALL);
                    level.sendBlockUpdated(pos, state, next, Block.UPDATE_ALL);
                    level.playSound(null, pos, SoundEvents.DECORATED_POT_PLACE, SoundSource.BLOCKS, 0.75f, 1.15f);
                    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, next));
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MugClusterBlockEntity be)) {
            return InteractionResult.PASS;
        }
        List<MugType> mugs = be.getMugs();
        int count = mugs.size();
        if (count == 0) return InteractionResult.PASS;

        double lx = hit.getLocation().x - pos.getX();
        double lz = hit.getLocation().z - pos.getZ();
        int facing2D = state.getValue(FACING).get2DDataValue();

        if (player.isShiftKeyDown()) {
            boolean[] all = new boolean[count];
            Arrays.fill(all, true);
            int idx = PlacedFoodRules.nearestMugSlot(lx, lz, count, facing2D, all);
            if (idx < 0) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                MugType removed = be.removeSlot(idx);
                if (removed != null) {
                    FoodPlacement.giveOrDrop(player, removed.toItemStack());
                    if (be.count() <= 0) {
                        level.removeBlock(pos, false);
                    } else {
                        BlockState next = state.setValue(COUNT, be.count());
                        level.setBlock(pos, next, Block.UPDATE_ALL);
                        level.sendBlockUpdated(pos, state, next, Block.UPDATE_ALL);
                    }
                    level.playSound(null, pos, SoundEvents.DECORATED_POT_STEP, SoundSource.PLAYERS, 0.6f, 1.2f);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        boolean[] drinkable = new boolean[count];
        for (int i = 0; i < count; i++) {
            drinkable[i] = mugs.get(i).isDrinkable();
        }
        int idx = PlacedFoodRules.nearestMugSlot(lx, lz, count, facing2D, drinkable);
        if (idx < 0) {
            return InteractionResult.PASS;
        }
        if (!player.canEat(true)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            MugType mug = mugs.get(idx);
            mug.drink(sp, level, pos);
            be.markEmpty(idx);
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
            level.gameEvent(player, GameEvent.DRINK, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

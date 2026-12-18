package com.christmassurvival.fishing;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.food.FoodPlacement;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Wall-mounted oak &amp; brass Fish Trophy Plaque. Mount any caught winter fish (or vanilla fish) to display it
 * on your cabin wall and inspect its rolled weight, Trophy star, and angler name.
 */
public class FishTrophyPlaqueBlock extends BaseEntityBlock {
    public static final MapCodec<FishTrophyPlaqueBlock> CODEC = simpleCodec(FishTrophyPlaqueBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape NORTH_SHAPE = Block.box(1, 3, 14, 15, 13, 16);
    private static final VoxelShape SOUTH_SHAPE = Block.box(1, 3, 0, 15, 13, 2);
    private static final VoxelShape WEST_SHAPE  = Block.box(14, 3, 1, 16, 13, 15);
    private static final VoxelShape EAST_SHAPE  = Block.box(0, 3, 1, 2, 13, 15);

    public FishTrophyPlaqueBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            case EAST -> EAST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getOpposite();
        BlockState candidate = this.defaultBlockState().setValue(FACING, facing);
        return candidate.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? candidate : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction dir = state.getValue(FACING);
        BlockPos behind = pos.relative(dir.getOpposite());
        return level.getBlockState(behind).isFaceSturdy(level, behind, dir);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return dir == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FishTrophyPlaqueBlockEntity(pos, state);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(2);
        if (ModItems.FISH_TROPHY_PLAQUE != null) {
            drops.add(new ItemStack(ModItems.FISH_TROPHY_PLAQUE.get()));
        }
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof FishTrophyPlaqueBlockEntity plaque && plaque.hasFish()) {
            drops.add(plaque.getMountedFish().copy());
        }
        return drops;
    }

    private static boolean isMountableFish(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof WinterFishItem || stack.is(ItemTags.FISHES);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FishTrophyPlaqueBlockEntity plaque)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!plaque.hasFish() && isMountableFish(stack)) {
            if (!level.isClientSide()) {
                plaque.setMountedFish(stack);
                if (com.christmassurvival.registry.ModItems.STURGEON != null
                        && stack.is(com.christmassurvival.registry.ModItems.STURGEON.get())) {
                    com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.TROPHY_STURGEON_MOUNTED);
                }
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.85f, 1.05f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FishTrophyPlaqueBlockEntity plaque)) {
            return InteractionResult.PASS;
        }
        if (!plaque.hasFish()) return InteractionResult.PASS;

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                ItemStack removed = plaque.removeFish();
                FoodPlacement.giveOrDrop(player, removed);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ItemStack fish = plaque.getMountedFish();
            FishCatchData data = ModDataComponents.FISH_CATCH != null ? fish.get(ModDataComponents.FISH_CATCH.get()) : null;
            if (data != null) {
                Component msg = data.trophy()
                        ? Component.translatable("message.christmassurvival.plaque_trophy",
                                fish.getHoverName(), data.formattedWeight(), data.anglerName())
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        : Component.translatable("message.christmassurvival.plaque_inspect",
                                fish.getHoverName(), data.formattedWeight(), data.anglerName())
                                .withStyle(ChatFormatting.YELLOW);
                sp.displayClientMessage(msg, true);
            } else {
                sp.displayClientMessage(fish.getHoverName().copy().withStyle(ChatFormatting.YELLOW), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

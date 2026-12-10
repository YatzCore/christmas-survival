package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.delivery.GiftLootTable;
import com.christmassurvival.food.SantaTreatRules;
import com.christmassurvival.garland.GarlandRules;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ChristmasStockingBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ChristmasStockingBlock> CODEC = simpleCodec(ChristmasStockingBlock::new);
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final BooleanProperty NAUGHTY = BooleanProperty.create("naughty");
    public static final BooleanProperty HANGING = WallDecorBlock.HANGING;

    private static final VoxelShape NORTH_SHAPE = Block.box(4, 2, 13, 12, 14, 16);
    private static final VoxelShape SOUTH_SHAPE = Block.box(4, 2, 0, 12, 14, 3);
    private static final VoxelShape WEST_SHAPE = Block.box(13, 2, 4, 16, 14, 12);
    private static final VoxelShape EAST_SHAPE = Block.box(0, 2, 4, 3, 14, 12);
    private static final VoxelShape HANGING_SHAPE = Block.box(4, 2, 4, 12, 16, 12);

    public ChristmasStockingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(FILLED, false)
                .setValue(NAUGHTY, false)
                .setValue(HANGING, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILLED, NAUGHTY, HANGING);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(HANGING) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HANGING) ? new HangingDecorBlockEntity(pos, state) : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(HANGING)) {
            return HANGING_SHAPE;
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            case EAST -> EAST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        if (clicked == Direction.DOWN) {
            BlockState state = this.defaultBlockState()
                    .setValue(HANGING, true)
                    .setValue(FACING, context.getHorizontalDirection().getOpposite());
            return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
        }
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
        BlockState state = this.defaultBlockState().setValue(FACING, facing).setValue(HANGING, false);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HANGING)) {
            return GarlandRules.canHangFromAbove(level, pos.above());
        }
        Direction dir = state.getValue(FACING);
        BlockPos support = pos.relative(dir.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, dir);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(HANGING)) {
            if (direction == Direction.UP && !state.canSurvive(level, pos)) {
                return Blocks.AIR.defaultBlockState();
            }
            return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        }
        if (direction.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (SantaTreatRules.isSantaTreat(stack)) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                int pts = SantaTreatRules.treatPoints(stack, false);
                if (tryOfferTreat(serverPlayer, stack, hand, (ServerLevel) level, pos, pts)) {
                    return ItemInteractionResult.SUCCESS;
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (state.getValue(FILLED)) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                boolean isNaughty = state.getValue(NAUGHTY);
                level.setBlock(pos, state.setValue(FILLED, false).setValue(NAUGHTY, false), Block.UPDATE_ALL);

                if (isNaughty) {
                    ItemStack coal = new ItemStack(ModItems.CURSED_COAL.get(), 3 + serverLevel.random.nextInt(3));
                    Block.popResource(level, pos, coal);
                    if (serverLevel.random.nextFloat() < 0.12f) { // the stocking hides a pair of cursed gloves
                        Block.popResource(level, pos, com.christmassurvival.wearable.WearableLoot.cursedGloves(serverLevel.registryAccess()));
                    }
                    serverLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.25, 0.25, 0.25, 0.04);
                    serverLevel.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
                } else {
                    KarmaTier tier = KarmaManager.effectiveTier(KarmaManager.getRecord(serverPlayer));
                    List<ItemStack> loot = GiftLootTable.rollLoot(tier.isNice() ? tier : KarmaTier.NICE, false, false, false, false, false,
                            com.christmassurvival.wearable.WearableLoot.giftBonusRolls(serverPlayer, tier.isNaughty()), serverLevel.random);
                    for (ItemStack item : loot) {
                        Block.popResource(level, pos, item);
                    }
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 18, 0.3, 0.3, 0.3, 0.05);
                    serverLevel.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7f, 1.4f);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }

    public static boolean tryOfferTreat(ServerPlayer player, ItemStack stack, InteractionHand hand, ServerLevel level, BlockPos pos) {
        return tryOfferTreat(player, stack, hand, level, pos, 20);
    }

    public static boolean tryOfferTreat(ServerPlayer player, ItemStack stack, InteractionHand hand, ServerLevel level, BlockPos pos, int nicePoints) {
        PlayerKarmaRecord record = KarmaManager.getRecord(player);
        long currentDay = level.getDayTime() / 24000L;
        if (record.getLastTreatDay() >= currentDay) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.treats_already_left"), true);
            return false;
        }
        record.setLastTreatDay(currentDay);
        KarmaManager.markDirty(player);

        if (!player.getAbilities().instabuild) {
            if (stack.is(Items.MILK_BUCKET)) {
                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            } else {
                stack.shrink(1);
            }
        }
        KarmaManager.recordDeed(player, DeedType.LEAVE_TREATS, nicePoints);
        level.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.02);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.6f, 1.5f);
        player.displayClientMessage(Component.translatable("message.christmassurvival.treats_accepted", nicePoints), true);
        return true;
    }
}

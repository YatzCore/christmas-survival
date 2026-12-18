package com.christmassurvival.block;

import com.christmassurvival.entity.wildlife.WildlifeRules;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.season.ChristmasSeason;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Hangable or post-mounted wooden bird feeder (Кормушка). Stock with seeds, berries, or winter
 * biscuits to attract Bullfinches and earn Nice karma during winter.
 */
public class BirdFeederBlock extends BaseEntityBlock {
    public static final MapCodec<BirdFeederBlock> CODEC = simpleCodec(BirdFeederBlock::new);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty FEED_LEVEL = IntegerProperty.create("feed_level", 0, WildlifeRules.MAX_FEED_LEVEL);

    private static final VoxelShape STANDING_SHAPE = Shapes.or(
            Block.box(6.0, 0.0, 6.0, 10.0, 3.0, 10.0),
            Block.box(3.0, 3.0, 3.0, 13.0, 13.0, 13.0));
    private static final VoxelShape HANGING_SHAPE = Shapes.or(
            Block.box(3.0, 2.0, 3.0, 13.0, 12.0, 13.0),
            Block.box(7.0, 12.0, 7.0, 9.0, 16.0, 9.0));

    public BirdFeederBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(HANGING, false)
                .setValue(FACING, Direction.NORTH)
                .setValue(FEED_LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, FACING, FEED_LEVEL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING_SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        boolean preferHang = ctx.getClickedFace() == Direction.DOWN;
        BlockState hanging = this.defaultBlockState().setValue(HANGING, true).setValue(FACING, facing);
        BlockState standing = this.defaultBlockState().setValue(HANGING, false).setValue(FACING, facing);
        if (preferHang) {
            if (hanging.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return hanging;
            if (standing.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return standing;
        } else {
            if (standing.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return standing;
            if (hanging.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return hanging;
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HANGING)) {
            BlockPos above = pos.above();
            BlockState st = level.getBlockState(above);
            return Block.canSupportCenter(level, above, Direction.DOWN)
                    || st.is(BlockTags.LEAVES)
                    || st.is(BlockTags.FENCES)
                    || st.getBlock() instanceof SnowloggedBlock;
        }
        BlockPos below = pos.below();
        BlockState st = level.getBlockState(below);
        return st.isFaceSturdy(level, below, Direction.UP)
                || st.is(BlockTags.FENCES)
                || st.getBlock() instanceof SnowloggedBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        boolean supportSide = state.getValue(HANGING) ? direction == Direction.UP : direction == Direction.DOWN;
        if (supportSide && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!WildlifeRules.isBirdFeederFood(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int before = state.getValue(FEED_LEVEL);
        if (before >= WildlifeRules.MAX_FEED_LEVEL) {
            return ItemInteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel sl) {
            int add = WildlifeRules.feederAddAmount(stack);
            int next = Math.min(WildlifeRules.MAX_FEED_LEVEL, before + add);
            sl.setBlock(pos, state.setValue(FEED_LEVEL, next), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            sl.playSound(null, pos, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 0.7f, 1.15f);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.55, pos.getZ() + 0.5,
                    5, 0.25, 0.2, 0.25, 0.02);
            if (player instanceof ServerPlayer sp
                    && WildlifeRules.shouldAwardFeedDeed(before, ChristmasSeason.isSnowAndIceActive())) {
                KarmaManager.recordDeed(sp, DeedType.FEED_WINTER_BIRDS);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BirdFeederBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.BIRD_FEEDER.get(), BirdFeederBlockEntity::serverTick);
    }
}

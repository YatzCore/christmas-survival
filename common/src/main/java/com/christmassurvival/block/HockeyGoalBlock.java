package com.christmassurvival.block;

import com.christmassurvival.item.RefereeWhistleItem;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.sports.IceSportsTeam;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 3-wide × 2-tall Team-Separated Pond Hockey Goal Net (Red Team or Blue Team):
 * auto-expands into hollow U-shaped net frame + flashing top goal beacon.
 * Sneak + Right-Click (or use Red/Blue Dye / Team Flag / Referee Whistle) to switch goal team!
 */
public class HockeyGoalBlock extends BaseEntityBlock {
    public static final MapCodec<HockeyGoalBlock> CODEC = simpleCodec(HockeyGoalBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<HockeyGoalPartRole> ROLE = EnumProperty.create("role", HockeyGoalPartRole.class);
    public static final BooleanProperty FLASHING = BooleanProperty.create("flashing");
    public static final EnumProperty<IceSportsTeam> TEAM = EnumProperty.create("team", IceSportsTeam.class);

    public HockeyGoalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ROLE, HockeyGoalPartRole.CENTER_BOTTOM)
                .setValue(FLASHING, false)
                .setValue(TEAM, IceSportsTeam.RED));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ROLE, FLASHING, TEAM);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return buildRoleShape(state.getValue(ROLE), state.getValue(FACING));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return buildRoleShape(state.getValue(ROLE), state.getValue(FACING));
    }

    private static VoxelShape buildRoleShape(HockeyGoalPartRole role, Direction facing) {
        VoxelShape backNet = rotBox(0, 0, 14, 16, 16, 16, facing);
        return switch (role) {
            case CENTER_BOTTOM -> backNet;
            case LEFT_BOTTOM -> Shapes.or(backNet, rotBox(0, 0, 0, 2, 16, 16, facing));
            case RIGHT_BOTTOM -> Shapes.or(backNet, rotBox(14, 0, 0, 16, 16, 16, facing));
            case TOP_CENTER -> Shapes.or(backNet, rotBox(0, 14, 0, 16, 16, 16, facing));
            case LEFT_TOP -> Shapes.or(backNet, rotBox(0, 0, 0, 2, 16, 16, facing), rotBox(0, 14, 0, 16, 16, 16, facing));
            case RIGHT_TOP -> Shapes.or(backNet, rotBox(14, 0, 0, 16, 16, 16, facing), rotBox(0, 14, 0, 16, 16, 16, facing));
        };
    }

    private static VoxelShape rotBox(double x0, double y0, double z0, double x1, double y1, double z1, Direction facing) {
        return switch (facing) {
            case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        IceSportsTeam targetTeam = null;
        if (stack.is(Items.RED_DYE) || IceSportsTeam.teamOfStack(stack) == IceSportsTeam.RED) {
            targetTeam = IceSportsTeam.RED;
        } else if (stack.is(Items.BLUE_DYE) || IceSportsTeam.teamOfStack(stack) == IceSportsTeam.BLUE) {
            targetTeam = IceSportsTeam.BLUE;
        } else if (player.isShiftKeyDown() && (stack.isEmpty() || stack.getItem() instanceof RefereeWhistleItem)) {
            targetTeam = state.getValue(TEAM).opposite();
        }
        if (targetTeam == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            setGoalTeam(level, pos, state, targetTeam);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 0.8f, 1.15f);
            player.displayClientMessage(Component.translatable(
                    targetTeam == IceSportsTeam.RED
                            ? "message.christmassurvival.goal_team_red"
                            : "message.christmassurvival.goal_team_blue")
                    .withStyle(targetTeam.chatColor(), ChatFormatting.BOLD), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    public static void setGoalTeam(Level level, BlockPos anyPartPos, BlockState state, IceSportsTeam team) {
        Direction facing = state.getValue(FACING);
        BlockPos center = state.getValue(ROLE).centerFromPart(anyPartPos, facing);
        for (HockeyGoalPartRole role : HockeyGoalPartRole.values()) {
            BlockPos p = role.offsetFromCenter(center, facing);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof HockeyGoalBlock) {
                level.setBlock(p, s.setValue(TEAM, team), Block.UPDATE_ALL);
            }
        }
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos center = context.getClickedPos();
        Level level = context.getLevel();
        for (HockeyGoalPartRole role : HockeyGoalPartRole.values()) {
            BlockPos target = role.offsetFromCenter(center, facing);
            if (!level.isInWorldBounds(target) || !level.getBlockState(target).canBeReplaced(context)) {
                return null;
            }
        }
        IceSportsTeam team = IceSportsTeam.RED;
        if (context.getPlayer() != null) {
            IceSportsTeam detected = IceSportsTeam.detectFromGear(context.getPlayer());
            if (detected != null) team = detected;
        }
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(ROLE, HockeyGoalPartRole.CENTER_BOTTOM)
                .setValue(TEAM, team);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        Direction facing = state.getValue(FACING);
        for (HockeyGoalPartRole role : HockeyGoalPartRole.values()) {
            if (role == HockeyGoalPartRole.CENTER_BOTTOM) continue;
            BlockPos target = role.offsetFromCenter(pos, facing);
            level.setBlock(target, state.setValue(ROLE, role), Block.UPDATE_ALL);
        }
        com.christmassurvival.sports.RinkZoneTracker.registerGoal(level, pos);
        if (level instanceof net.minecraft.server.level.ServerLevel sl) {
            com.christmassurvival.sports.RinkZoneTracker.resurfaceIce(sl, pos, 18);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            removeStructure(level, pos, state, !player.getAbilities().instabuild);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && !newState.isAir()) {
            removeStructure(level, pos, state, true);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    private void removeStructure(Level level, BlockPos destroyedPos, BlockState state, boolean dropItem) {
        Direction facing = state.getValue(FACING);
        HockeyGoalPartRole role = state.getValue(ROLE);
        BlockPos center = role.centerFromPart(destroyedPos, facing);
        com.christmassurvival.sports.RinkZoneTracker.unregisterGoal(level, center);
        boolean dropped = false;
        for (HockeyGoalPartRole r : HockeyGoalPartRole.values()) {
            BlockPos p = r.offsetFromCenter(center, facing);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof HockeyGoalBlock) {
                if (dropItem && !dropped && r == HockeyGoalPartRole.CENTER_BOTTOM) {
                    dropped = true;
                    popResource(level, destroyedPos, new ItemStack(this));
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
            }
        }
        if (dropItem && !dropped) {
            popResource(level, destroyedPos, new ItemStack(this));
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(ROLE) == HockeyGoalPartRole.CENTER_BOTTOM
                ? new HockeyGoalBlockEntity(pos, state)
                : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(ROLE) != HockeyGoalPartRole.CENTER_BOTTOM) return null;
        return createTickerHelper(type, ModBlockEntities.HOCKEY_GOAL.get(), HockeyGoalBlockEntity::serverTick);
    }
}

package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The Russian stove: a whitewashed masonry stove two blocks wide, two deep and two tall (see {@link PechPart}).
 *
 * <ul>
 *   <li>Firewood and food go in through the arched mouth at the front. It cooks like a smoker, and some dishes bake
 *   only in a real stove.</li>
 *   <li>Sleep on the warm ledge on top.</li>
 *   <li>Build a chimney on the flue (front right, on top) so the smoke leaves the house. Without one, under a roof,
 *   the stove smokes into the room and cooks slowly.</li>
 * </ul>
 * Every part is this block (so code that asks "is this a pech?" or "is it lit?" works on any part); the mouth-left
 * part holds the block entity.
 */
public class PechBlock extends BaseEntityBlock {
    public static final MapCodec<PechBlock> CODEC = simpleCodec(PechBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final EnumProperty<PechPart> PART = EnumProperty.create("part", PechPart.class);

    public PechBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false)
                .setValue(PART, PechPart.CONTROLLER));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // ---- layout --------------------------------------------------------------------------------------------

    /** The block of {@code part} in the stove whose controller is at {@code controller}. */
    public static BlockPos cell(BlockPos controller, Direction facing, PechPart part) {
        int[] o = part.offset(facing.getStepX(), facing.getStepZ());
        return controller.offset(o[0], o[1], o[2]);
    }

    /** The controller (mouth-left) block of the stove this part belongs to. */
    public static BlockPos controller(BlockPos pos, BlockState state) {
        Direction f = state.getValue(FACING);
        int[] o = state.getValue(PART).offset(f.getStepX(), f.getStepZ());
        return pos.offset(-o[0], -o[1], -o[2]);
    }

    /** Whether all eight parts are in place (unloaded neighbours count as in place). */
    public static boolean isComplete(Level level, BlockPos controller, BlockState controllerState) {
        Direction f = controllerState.getValue(FACING);
        for (PechPart p : PechPart.values()) {
            BlockPos c = cell(controller, f, p);
            if (!level.isLoaded(c)) continue;
            BlockState st = level.getBlockState(c);
            if (!(st.getBlock() instanceof PechBlock) || st.getValue(PART) != p || st.getValue(FACING) != f) return false;
        }
        return true;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        for (PechPart p : PechPart.values()) {
            if (p == PechPart.CONTROLLER) continue;
            BlockPos c = cell(pos, facing, p);
            if (c.getY() >= level.getMaxBuildHeight() || !level.getWorldBorder().isWithinBounds(c)
                    || !level.getBlockState(c).canBeReplaced(context)) {
                Player player = context.getPlayer();
                if (player != null && !level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("message.christmassurvival.pech_no_room"), true);
                }
                return null;
            }
        }
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        Direction f = state.getValue(FACING);
        for (PechPart p : PechPart.values()) {
            if (p == PechPart.CONTROLLER) continue;
            level.setBlock(cell(pos, f, p), state.setValue(PART, p), Block.UPDATE_ALL);
        }
    }

    /** A part whose neighbour in the stove is gone falls apart too (the controller drops the stove). */
    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        Direction f = state.getValue(FACING);
        int[] l = PechPart.localStep(f.getStepX(), f.getStepZ(), dir.getStepX(), dir.getStepY(), dir.getStepZ());
        PechPart expected = state.getValue(PART).neighbour(l[0], l[1], l[2]);
        if (expected != null && !(neighbour.getBlock() instanceof PechBlock && neighbour.getValue(PART) == expected
                && neighbour.getValue(FACING) == f)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
    }

    /** In creative, breaking any part removes the controller first, so nothing drops. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.isCreative() && state.getValue(PART) != PechPart.CONTROLLER) {
            BlockPos ctrl = controller(pos, state);
            BlockState cs = level.getBlockState(ctrl);
            if (cs.getBlock() instanceof PechBlock && cs.getValue(PART) == PechPart.CONTROLLER) {
                level.setBlock(ctrl, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, ctrl, Block.getId(cs));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && state.getValue(PART) == PechPart.CONTROLLER
                && level.getBlockEntity(pos) instanceof PechBlockEntity be) {
            Containers.dropContents(level, pos, be.items());
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return false;
    }

    // ---- block entity --------------------------------------------------------------------------------------

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == PechPart.CONTROLLER ? new PechBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(PART) != PechPart.CONTROLLER) return null;
        if (level.isClientSide()) {
            return PechBlockEntity.clientTicker == null ? null
                    : createTickerHelper(type, ModBlockEntities.PECH.get(), PechBlockEntity::clientTick);
        }
        return createTickerHelper(type, ModBlockEntities.PECH.get(), PechBlockEntity::serverTick);
    }

    // ---- use -----------------------------------------------------------------------------------------------

    private static boolean atMouth(BlockState state, BlockHitResult hit) {
        return state.getValue(PART).isMouth() && hit.getDirection() == state.getValue(FACING);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos ctrl = controller(pos, state);
        if (!(level.getBlockEntity(ctrl) instanceof PechBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (atMouth(state, hit) && PechBlockEntity.cookable(level, stack)) {
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            if (be.insert(player.getAbilities().instabuild ? stack.copy() : stack)) {
                level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
                return ItemInteractionResult.CONSUME;
            }
            player.displayClientMessage(Component.translatable("message.christmassurvival.pech_full"), true);
            return ItemInteractionResult.CONSUME;
        }
        // Wet valenki, mittens or fruit on a side of the stove go into the niche there
        Direction face = hit.getDirection();
        if (PechBlockEntity.dryable(stack) && face.getAxis().isHorizontal() && face.getAxis() != state.getValue(FACING).getAxis()) {
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            if (be.insertNiche(player.getAbilities().instabuild ? stack.copy() : stack)) {
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8f, 1.0f);
            } else {
                player.displayClientMessage(Component.translatable("message.christmassurvival.pech_niche_full"), true);
            }
            return ItemInteractionResult.CONSUME;
        }
        int fuel = fuelTicksFor(stack);
        if (fuel > 0 && hit.getDirection() != Direction.UP) {
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            if (be.addFuel(fuel, com.christmassurvival.thermal.FirewoodRules.isSeasonedFirewood(stack))) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.7f, 1.0f);
                if (!be.draught().good) {
                    player.displayClientMessage(Component.translatable("message.christmassurvival.pech_smoky"), true);
                    com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.PECH_SMOKY);
                } else {
                    com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.PECH_LIT);
                }
            }
            return ItemInteractionResult.CONSUME;   // a full firebox takes no more, but the click is still the stove's
        }
        // A block in hand (a chimney for the flue, say) is placed, not slept on
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        BlockPos ctrl = controller(pos, state);
        if (!(level.getBlockEntity(ctrl) instanceof PechBlockEntity be)) return InteractionResult.CONSUME;
        if (atMouth(state, hit) || player.isShiftKeyDown()) {
            sp.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inv, p) -> new PechMenu(id, inv, be.inventory, be.data),
                    Component.translatable("container.christmassurvival.pech")));
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.4f, 0.7f);
            return InteractionResult.CONSUME;
        }
        BlockPos bed = cell(ctrl, state.getValue(FACING), PechPart.BED);
        sp.startSleepInBed(bed).ifLeft(problem -> {
            if (problem.getMessage() != null) {
                sp.displayClientMessage(problem.getMessage(), true);
            }
        });
        return InteractionResult.CONSUME;
    }

    public static int fuelTicksFor(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int wood = com.christmassurvival.thermal.FirewoodRules.firewoodFuelTicks(stack);
        if (wood > 0) return wood;
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || (ModItems.CURSED_COAL != null && stack.is(ModItems.CURSED_COAL.get()))) {
            return 2400;
        }
        if (stack.is(Items.COAL_BLOCK)) return 14400;
        if (com.christmassurvival.thermal.FirewoodRules.isChoppableLog(stack)) return 600;
        if (stack.is(ItemTags.PLANKS)) return 400;
        if (stack.is(Items.STICK)) return 150;
        return 0;
    }

    /** Only the two mouth blocks glow when the fire is lit. */
    public static int lightLevel(BlockState state) {
        return state.getValue(LIT) && state.getValue(PART).isMouth() ? 13 : 0;
    }
}

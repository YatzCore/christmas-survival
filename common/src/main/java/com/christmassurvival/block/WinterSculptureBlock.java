package com.christmassurvival.block;

import com.christmassurvival.sculpt.SculptingRecipes;
import com.christmassurvival.sculpt.SculptingRecipes.Size;
import com.christmassurvival.item.WinterSculptureItem;
import com.christmassurvival.sculpt.PresetPaint;
import com.christmassurvival.sculpt.PresetSurface;
import com.christmassurvival.item.AuroraBrushItem;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Decorative preset sculpture, with the same motif preserved through placement, pick block and drops.
 */
public class WinterSculptureBlock extends Block implements EntityBlock {
    public static final BooleanProperty PAINTED = BooleanProperty.create("painted");

    @Override public PresetSculptureBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PresetSculptureBlockEntity(pos, state);
    }

    @Override protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(PAINTED) ? RenderShape.ENTITYBLOCK_ANIMATED : RenderShape.MODEL;
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<SculptingRecipes.Motif> MOTIF =
            EnumProperty.create("motif", SculptingRecipes.Motif.class);

    /** Local coordinates in the north-facing model, starting at the front left corner. */
    public enum Part implements StringRepresentable {
        MEDIUM, SMALL, LARGE, LARGE_X, LARGE_Y, LARGE_XY, LARGE_Z, LARGE_XZ, LARGE_YZ, LARGE_XYZ;

        public Size size() {
            return this == MEDIUM ? Size.MEDIUM : this == SMALL ? Size.SMALL : Size.LARGE;
        }

        public static Part base(Size size) {
            return switch (size) {
                case SMALL -> SMALL;
                case MEDIUM -> MEDIUM;
                case LARGE -> LARGE;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public BlockPos offset(Direction facing) {
            int bits = ordinal() - LARGE.ordinal();
            return BlockPos.ZERO.relative(facing.getClockWise(), bits & 1)
                    .above((bits >> 1) & 1).relative(facing.getOpposite(), (bits >> 2) & 1);
        }
    }

    public static final EnumProperty<Part> SIZE = EnumProperty.create("size", Part.class);
    private static final VoxelShape MINI = Block.box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape MINI_LOW = Block.box(4, 0, 4, 12, 6, 12);
    private static final VoxelShape TOP_LOW = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape TALL = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape LOW = Block.box(1, 0, 1, 15, 12, 15);
    private final boolean ice;

    public WinterSculptureBlock(boolean ice, Properties properties) {
        super(properties);
        this.ice = ice;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(PAINTED, false).setValue(FACING, Direction.NORTH).setValue(SIZE, Part.MEDIUM)
                .setValue(MOTIF, SculptingRecipes.Motif.SNOWFLAKE));
    }

    public boolean isIce() {
        return ice;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MOTIF, SIZE, PAINTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var stack = ctx.getItemInHand();
        var facing = ctx.getHorizontalDirection().getOpposite();
        var state = defaultBlockState().setValue(FACING, facing).setValue(MOTIF, WinterSculptureItem.getMotif(stack));
        var part = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(SIZE);
        if (part == null || part == Part.MEDIUM) return state;
        if (part == Part.SMALL) return state.setValue(SIZE, part);
        if (part != Part.LARGE) return null;
        Level level = ctx.getLevel();
        var player = ctx.getPlayer();
        for (Part other : Part.values()) {
            if (other.size() != Size.LARGE) continue;
            BlockPos target = ctx.getClickedPos().offset(other.offset(facing));
            if (!level.isInWorldBounds(target) || !level.getWorldBorder().isWithinBounds(target)
                    || !level.getBlockState(target).canBeReplaced(ctx)
                    || !level.isUnobstructed(state.setValue(SIZE, other), target, CollisionContext.empty())
                    || (player != null && (!level.mayInteract(player, target)
                    || !player.mayUseItemAt(target, ctx.getClickedFace(), stack)))) return null;
        }
        return state.setValue(SIZE, Part.LARGE);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (state.getValue(SIZE) == Part.LARGE) for (Part part : Part.values()) {
            if (part.size() == Size.LARGE && part != Part.LARGE) {
                level.setBlock(pos.offset(part.offset(state.getValue(FACING))), state.setValue(SIZE, part), UPDATE_ALL);
            }
        }
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (!level.isClientSide && data != null && level.getBlockEntity(pos) instanceof PresetSculptureBlockEntity be) {
            be.restore(PresetPaint.read(data.copyTag(), state.getValue(MOTIF)));
        }
    }

    // Only the mined cell drops an item. Its anchor removes the remaining matching pieces without loot.
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        Part part = state.getValue(SIZE);
        if (level.isClientSide || part.size() != Size.LARGE || replacement.is(this)) return;
        var facing = state.getValue(FACING);
        if (part != Part.LARGE) {
            BlockPos anchor = pos.subtract(part.offset(facing));
            if (level.getBlockState(anchor) == state.setValue(SIZE, Part.LARGE)) level.removeBlock(anchor, false);
            return;
        }
        for (Part other : Part.values()) {
            if (other.size() != Size.LARGE || other == part) continue;
            BlockPos cell = pos.offset(other.offset(facing));
            if (level.getBlockState(cell) == state.setValue(SIZE, other)) level.removeBlock(cell, false);
        }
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
        if (context instanceof EntityCollisionContext ctx && ctx.getEntity() instanceof net.minecraft.world.entity.player.Player player
                && player.isHolding(stack -> stack.getItem() instanceof AuroraBrushItem)) {
            return PresetSurface.of(state.getValue(MOTIF)).shape(state.getValue(SIZE), state.getValue(FACING));
        }
        return bounds(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return bounds(state);
    }

    private VoxelShape bounds(BlockState state) {
        boolean low = switch (state.getValue(MOTIF)) {
            case SLEIGH, GIFT, FOX -> true;
            default -> false;
        };
        var part = state.getValue(SIZE);
        return switch (part.size()) {
            case SMALL -> low ? MINI_LOW : MINI;
            case MEDIUM -> low ? LOW : TALL;
            case LARGE -> low && part.offset(Direction.NORTH).getY() == 1 ? TOP_LOW : net.minecraft.world.phys.shapes.Shapes.block();
        };
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return item(state, level.getBlockEntity(pos));
    }

    private ItemStack item(BlockState state, net.minecraft.world.level.block.entity.BlockEntity be) {
        var result = SculptingRecipes.sculptureStack(ice, state.getValue(MOTIF), state.getValue(SIZE).size());
        return be instanceof PresetSculptureBlockEntity preset ? preset.paint().attach(result) : result;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of(item(state, builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY)));
    }
}

package com.christmassurvival.fishing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Perimeter wall and roof panels of the Pop-Up 3x3x3 Canvas Ice Fishing Tent.
 * Thin outer panels keep the interior spacious; breaking or Shift+Right-Clicking any panel packs the entire tent.
 */
public class IceTentPartBlock extends Block {
    public enum Part implements StringRepresentable {
        WALL_LOWER("wall_lower"),
        WALL_UPPER("wall_upper"),
        CORNER_LOWER("corner_lower"),
        CORNER_UPPER("corner_upper"),
        ROOF("roof");

        private final String name;
        Part(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    private static final VoxelShape ROOF_SHAPE = Block.box(0, 0, 0, 16, 4, 16);
    private static final VoxelShape WALL_NORTH = Block.box(0, 0, 0, 16, 16, 2.5);
    private static final VoxelShape WALL_SOUTH = Block.box(0, 0, 13.5, 16, 16, 16);
    private static final VoxelShape WALL_WEST  = Block.box(0, 0, 0, 2.5, 16, 16);
    private static final VoxelShape WALL_EAST  = Block.box(13.5, 0, 0, 16, 16, 16);
    private static final VoxelShape CORNER_NW  = Shapes.or(WALL_NORTH, WALL_WEST);
    private static final VoxelShape CORNER_NE  = Shapes.or(WALL_NORTH, WALL_EAST);
    private static final VoxelShape CORNER_SE  = Shapes.or(WALL_SOUTH, WALL_EAST);
    private static final VoxelShape CORNER_SW  = Shapes.or(WALL_SOUTH, WALL_WEST);

    public IceTentPartBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, Part.WALL_LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Part part = state.getValue(PART);
        if (part == Part.ROOF) return ROOF_SHAPE;
        Direction facing = state.getValue(FACING);
        if (part == Part.CORNER_LOWER || part == Part.CORNER_UPPER) {
            return switch (facing) {
                case EAST -> CORNER_NE;
                case SOUTH -> CORNER_SE;
                case WEST -> CORNER_SW;
                default -> CORNER_NW;
            };
        }
        return switch (facing) {
            case SOUTH -> WALL_SOUTH;
            case WEST -> WALL_WEST;
            case EAST -> WALL_EAST;
            default -> WALL_NORTH;
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            BlockPos master = IceTentBlock.findMaster(level, pos);
            if (master != null) {
                IceTentBlock.packUpTent(level, master, player, !player.getAbilities().instabuild);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            BlockPos master = IceTentBlock.findMaster(level, pos);
            if (master != null) {
                IceTentBlock.packUpTent(level, master, null, !player.getAbilities().instabuild);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return IceTentBlock.createTentStack(IceTentBlock.dyeColorAt(level, pos));
    }
}

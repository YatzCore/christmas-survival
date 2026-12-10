package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Multiface wall-mounted horizontal holiday strand (Garland, Tinsel, Lights).
 * Supports placing strands on all 4 horizontal wall faces inside the same air block
 * (inner corners!) and auto-connects seamlessly across straight walls, 90-degree
 * inner corners, and 90-degree outer corners around pillars.
 */
public class WallStrandBlock extends Block {
    public static final MapCodec<WallStrandBlock> CODEC = simpleCodec(WallStrandBlock::new);

    public enum StrandFace implements StringRepresentable {
        NONE("none"),
        SINGLE("single"),
        LEFT("left"),
        RIGHT("right"),
        BOTH("both");

        private final String name;

        StrandFace(String name) {
            this.name = name;
        }

        public boolean isActive() {
            return this != NONE;
        }

        public boolean hasLeft() {
            return this == LEFT || this == BOTH;
        }

        public boolean hasRight() {
            return this == RIGHT || this == BOTH;
        }

        public static StrandFace of(boolean left, boolean right) {
            if (left && right) return BOTH;
            if (left) return LEFT;
            if (right) return RIGHT;
            return SINGLE;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public enum EdgeConnection {
        NONE,
        STRAIGHT,
        INNER_CORNER,
        OUTER_CORNER
    }

    // Each property indicates a strand mounted on that wall of this air block
    // (e.g. SOUTH = attached to pos.south() at z=16, facing North into the room).
    public static final EnumProperty<StrandFace> NORTH = EnumProperty.create("north", StrandFace.class);
    public static final EnumProperty<StrandFace> SOUTH = EnumProperty.create("south", StrandFace.class);
    public static final EnumProperty<StrandFace> EAST = EnumProperty.create("east", StrandFace.class);
    public static final EnumProperty<StrandFace> WEST = EnumProperty.create("west", StrandFace.class);

    private static final VoxelShape SHAPE_NORTH = Block.box(0, 6, 0, 16, 15, 3.5);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0, 6, 12.5, 16, 15, 16);
    private static final VoxelShape SHAPE_WEST = Block.box(0, 6, 0, 3.5, 15, 16);
    private static final VoxelShape SHAPE_EAST = Block.box(12.5, 6, 0, 16, 15, 16);
    private static final VoxelShape[] SHAPE_CACHE = buildShapeCache();

    @Nullable
    private Supplier<? extends ItemLike> pickItem;

    public WallStrandBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, StrandFace.NONE)
                .setValue(SOUTH, StrandFace.NONE)
                .setValue(EAST, StrandFace.NONE)
                .setValue(WEST, StrandFace.NONE));
    }

    private static VoxelShape[] buildShapeCache() {
        VoxelShape[] cache = new VoxelShape[16];
        for (int mask = 0; mask < 16; mask++) {
            VoxelShape s = Shapes.empty();
            if ((mask & 1) != 0) s = Shapes.or(s, SHAPE_NORTH);
            if ((mask & 2) != 0) s = Shapes.or(s, SHAPE_SOUTH);
            if ((mask & 4) != 0) s = Shapes.or(s, SHAPE_EAST);
            if ((mask & 8) != 0) s = Shapes.or(s, SHAPE_WEST);
            cache[mask] = s.isEmpty() ? SHAPE_SOUTH : s;
        }
        return cache;
    }

    @SuppressWarnings("unchecked")
    public <T extends WallStrandBlock> T withPickItem(Supplier<? extends ItemLike> pickItem) {
        this.pickItem = pickItem;
        return (T) this;
    }

    @Nullable
    public ItemLike getPickItem() {
        return pickItem != null ? pickItem.get() : null;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemLike item = getPickItem();
        if (item != null) {
            return new ItemStack(item);
        }
        return super.getCloneItemStack(level, pos, state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST);
    }

    public static EnumProperty<StrandFace> propertyFor(Direction wallDir) {
        return switch (wallDir) {
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> throw new IllegalArgumentException("Horizontal direction expected: " + wallDir);
        };
    }

    public static boolean hasFace(BlockState state, Direction wallDir) {
        if (!(state.getBlock() instanceof WallStrandBlock) || !wallDir.getAxis().isHorizontal()) {
            return false;
        }
        return state.getValue(propertyFor(wallDir)).isActive();
    }

    public static boolean hasAnyFace(BlockState state) {
        return state.getValue(NORTH).isActive()
                || state.getValue(SOUTH).isActive()
                || state.getValue(EAST).isActive()
                || state.getValue(WEST).isActive();
    }

    /** Neighbor direction matching model's x=0 (left) edge for a strand mounted on wallDir. */
    public static Direction leftDir(Direction wallDir) {
        return wallDir.getClockWise();
    }

    /** Neighbor direction matching model's x=16 (right) edge for a strand mounted on wallDir. */
    public static Direction rightDir(Direction wallDir) {
        return wallDir.getCounterClockWise();
    }

    /**
     * Checks how the edge in {@code edgeDir} (leftDir or rightDir) of a strand mounted on {@code wallDir}
     * connects to neighboring strands: straight wall, 90-degree inner corner (same block),
     * or 90-degree outer corner (wrapping around the solid support block).
     */
    public EdgeConnection getEdgeConnection(BlockState state, LevelReader level, BlockPos pos,
                                            Direction wallDir, Direction edgeDir) {
        // 1. Inner 90-degree corner: same air block also has a strand on the perpendicular wall edgeDir
        if (hasFace(state, edgeDir)) {
            return EdgeConnection.INNER_CORNER;
        }
        // 2. Straight wall continuation: neighbor in edgeDir has this same strand on the same wallDir
        BlockState straightNeighbor = level.getBlockState(pos.relative(edgeDir));
        if (straightNeighbor.is(this) && hasFace(straightNeighbor, wallDir)) {
            return EdgeConnection.STRAIGHT;
        }
        // 3. Outer 90-degree corner: diagonally around the support block (pos + wallDir + edgeDir)
        //    mounted on the adjacent side of that same corner pillar (wallDir = edgeDir.getOpposite())
        BlockPos outerPos = pos.relative(wallDir).relative(edgeDir);
        BlockState outerNeighbor = level.getBlockState(outerPos);
        if (outerNeighbor.is(this) && hasFace(outerNeighbor, edgeDir.getOpposite())) {
            return EdgeConnection.OUTER_CORNER;
        }
        return EdgeConnection.NONE;
    }

    public BlockState computeConnections(BlockState state, LevelReader level, BlockPos pos) {
        BlockState result = state;
        for (Direction wallDir : Direction.Plane.HORIZONTAL) {
            EnumProperty<StrandFace> prop = propertyFor(wallDir);
            if (result.getValue(prop).isActive()) {
                boolean left = getEdgeConnection(result, level, pos, wallDir, leftDir(wallDir)) != EdgeConnection.NONE;
                boolean right = getEdgeConnection(result, level, pos, wallDir, rightDir(wallDir)) != EdgeConnection.NONE;
                result = result.setValue(prop, StrandFace.of(left, right));
            }
        }
        return result;
    }

    /** Returns a new BlockState with {@code wallDir} added and connections updated, or null if invalid. */
    @Nullable
    public BlockState withFaceAdded(BlockState existing, Direction wallDir, LevelReader level, BlockPos pos) {
        if (!wallDir.getAxis().isHorizontal()) return null;
        if (!canAttachTo(level, pos, wallDir)) return null;
        BlockState base = existing.is(this) ? existing : this.defaultBlockState();
        if (hasFace(base, wallDir)) return null;
        base = base.setValue(propertyFor(wallDir), StrandFace.SINGLE);
        return computeConnections(base, level, pos);
    }

    public static boolean canAttachTo(LevelReader level, BlockPos pos, Direction wallDir) {
        BlockPos support = pos.relative(wallDir);
        return level.getBlockState(support).isFaceSturdy(level, support, wallDir.getOpposite());
    }

    /** Notifies the 4 horizontal diagonal neighbors so outer corners update immediately on place/break. */
    public void notifyOuterCorners(Level level, BlockPos pos) {
        BlockPos[] diagonals = {
                pos.north().east(),
                pos.north().west(),
                pos.south().east(),
                pos.south().west()
        };
        for (BlockPos dPos : diagonals) {
            BlockState dState = level.getBlockState(dPos);
            if (dState.is(this)) {
                BlockState updated = computeConnections(dState, level, dPos);
                if (updated != dState) {
                    level.setBlock(dPos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = (state.getValue(NORTH).isActive() ? 1 : 0)
                | (state.getValue(SOUTH).isActive() ? 2 : 0)
                | (state.getValue(EAST).isActive() ? 4 : 0)
                | (state.getValue(WEST).isActive() ? 8 : 0);
        return SHAPE_CACHE[mask];
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        ItemLike item = getPickItem();
        if (item != null && context.getItemInHand().is(item.asItem())) {
            Direction clickedFace = context.getClickedFace();
            if (clickedFace.getAxis().isHorizontal()) {
                return !hasFace(state, clickedFace.getOpposite());
            }
        }
        return false;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        if (!clicked.getAxis().isHorizontal()) return null;
        Direction wallDir = clicked.getOpposite();
        BlockPos pos = context.getClickedPos();
        return withFaceAdded(context.getLevel().getBlockState(pos), wallDir, context.getLevel(), pos);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction wallDir : Direction.Plane.HORIZONTAL) {
            if (hasFace(state, wallDir) && canAttachTo(level, pos, wallDir)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState updated = state;
        if (direction.getAxis().isHorizontal() && hasFace(updated, direction) && !canAttachTo(level, pos, direction)) {
            updated = updated.setValue(propertyFor(direction), StrandFace.NONE);
            // If other faces survive in this inner corner, drop the detached strand item so nothing is lost
            if (hasAnyFace(updated) && level instanceof Level realLevel && !realLevel.isClientSide()) {
                ItemLike item = getPickItem();
                if (item != null) {
                    Block.popResource(realLevel, pos, new ItemStack(item));
                }
            }
        }
        if (!hasAnyFace(updated)) {
            return Blocks.AIR.defaultBlockState();
        }
        return computeConnections(updated, level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            notifyOuterCorners(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!level.isClientSide() && !state.is(newState.getBlock())) {
            notifyOuterCorners(level, pos);
        }
    }
}

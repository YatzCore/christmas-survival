package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.thermal.ChimneyTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A chimney. Stack it on a Russian stove's flue (front right, on top) and up through the roof, or on a banya stove or
 * against its side; it may turn sideways a few blocks. The stove's smoke climbs it and leaves at the open top.
 *
 * <p>It fits itself to what it joins: a brick stack with a whitewashed collar on the Russian stove, an iron pipe with a
 * flange on the banya stove (and pipe all the way up), an iron stub into the banya stove from a chimney standing
 * beside it, a brick plinth on the ground, a corbelled cap at the top, and joints to chimney blocks beside it.</p>
 *
 * <p>While a lit stove's smoke goes up it the chimney is hot ({@link #HEAT} 2): it warms the air around it (an iron pipe
 * more than brick) and melts the snow off its top. Once the fire is out it cools over a couple of minutes.</p>
 */
public class ChimneyBlock extends Block {
    public static final MapCodec<ChimneyBlock> CODEC = simpleCodec(ChimneyBlock::new);
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    /** An iron pipe instead of brick: on a banya stove, and on such a pipe. */
    public static final BooleanProperty PIPE = BooleanProperty.create("pipe");
    public static final EnumProperty<Base> BASE = EnumProperty.create("base", Base.class);
    public static final EnumProperty<Link> NORTH = EnumProperty.create("north", Link.class);
    public static final EnumProperty<Link> EAST = EnumProperty.create("east", Link.class);
    public static final EnumProperty<Link> SOUTH = EnumProperty.create("south", Link.class);
    public static final EnumProperty<Link> WEST = EnumProperty.create("west", Link.class);
    /**
     * Where it goes through a roof, ceiling or wall (built in on three sides or more) it fills its whole cell, so there
     * is no gap round it: brick all through, or for an iron pipe the steel pass-through box banyas have.
     */
    public static final BooleanProperty THROUGH = BooleanProperty.create("through");
    /** 0 cold, 1 cooling, 2 hot (smoke of a lit stove going up it). */
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 2);

    public static final Map<Direction, EnumProperty<Link>> SIDES = new EnumMap<>(Map.of(
            Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH, Direction.WEST, WEST));

    /** What the chimney stands on. */
    public enum Base implements StringRepresentable {
        /** More chimney. */
        CHIMNEY("chimney"),
        /** Anything else: the ground, a roof, a wall. */
        GROUND("ground"),
        /** A Russian stove's flue. */
        PECH("pech"),
        /** A banya stove. */
        KAMENKA("kamenka");

        private final String name;

        Base(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** What is beside it on one side. */
    public enum Link implements StringRepresentable {
        NONE("none"),
        /** Another chimney block: a sideways run. */
        CHIMNEY("chimney"),
        /** A banya stove: the smoke comes in through an iron stub. */
        STOVE("stove");

        private final String name;

        Link(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private static final VoxelShape BRICK = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape IRON = Block.box(4, 0, 4, 12, 16, 12);
    private static final Map<Direction, VoxelShape> BRICK_ARM = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(2, 0, 0, 14, 16, 2), Direction.SOUTH, Block.box(2, 0, 14, 14, 16, 16),
            Direction.WEST, Block.box(0, 0, 2, 2, 16, 14), Direction.EAST, Block.box(14, 0, 2, 16, 16, 14)));
    private static final Map<Direction, VoxelShape> IRON_ARM = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(4, 0, 0, 12, 16, 4), Direction.SOUTH, Block.box(4, 0, 12, 12, 16, 16),
            Direction.WEST, Block.box(0, 0, 4, 4, 16, 12), Direction.EAST, Block.box(12, 0, 4, 16, 16, 12)));

    public ChimneyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TOP, true).setValue(PIPE, false).setValue(BASE, Base.GROUND)
                .setValue(NORTH, Link.NONE).setValue(EAST, Link.NONE).setValue(SOUTH, Link.NONE).setValue(WEST, Link.NONE)
                .setValue(THROUGH, false).setValue(HEAT, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TOP, PIPE, BASE, NORTH, EAST, SOUTH, WEST, THROUGH, HEAT);
    }

    // ---- fitting itself to its neighbours ----------------------------------------------------------------------

    /** This chimney as it should look at {@code pos}, keeping its heat. */
    public BlockState fitted(BlockGetter level, BlockPos pos, BlockState state) {
        BlockState below = level.getBlockState(pos.below());
        Base base;
        boolean pipe;
        if (below.getBlock() instanceof ChimneyBlock) {
            base = Base.CHIMNEY;
            pipe = below.getValue(PIPE);
        } else if (below.getBlock() instanceof PechBlock && below.getValue(PechBlock.PART) == PechPart.FLUE) {
            base = Base.PECH;
            pipe = false;
        } else if (below.getBlock() instanceof KamenkaBlock) {
            base = Base.KAMENKA;
            pipe = true;
        } else {
            base = Base.GROUND;
            pipe = false;
        }
        BlockState s = state.setValue(BASE, base).setValue(PIPE, pipe)
                .setValue(TOP, !(level.getBlockState(pos.above()).getBlock() instanceof ChimneyBlock));
        int built = 0;
        for (Map.Entry<Direction, EnumProperty<Link>> e : SIDES.entrySet()) {
            BlockPos np = pos.relative(e.getKey());
            BlockState n = level.getBlockState(np);
            Link link = n.getBlock() instanceof ChimneyBlock ? Link.CHIMNEY
                    : n.getBlock() instanceof KamenkaBlock && base != Base.KAMENKA ? Link.STOVE : Link.NONE;
            s = s.setValue(e.getValue(), link);
            if (link == Link.NONE && !n.getCollisionShape(level, np).isEmpty()) built++;
        }
        return s.setValue(THROUGH, built >= 3);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return fitted(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        return fitted(level, pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (state.getValue(THROUGH)) return Shapes.block();
        boolean pipe = state.getValue(PIPE);
        VoxelShape shape = pipe ? IRON : BRICK;
        for (Map.Entry<Direction, EnumProperty<Link>> e : SIDES.entrySet()) {
            if (state.getValue(e.getValue()) == Link.CHIMNEY) {
                shape = Shapes.or(shape, (pipe ? IRON_ARM : BRICK_ARM).get(e.getKey()));
            }
        }
        return shape;
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(THROUGH) ? 15 : super.getLightBlock(state, level, pos);   // the roof stays a roof
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return false;   // a roof chimney still roofs the cell under it
    }

    // ---- heat --------------------------------------------------------------------------------------------------

    /**
     * A lit stove's smoke runs up {@code r}: every chimney block on the way is hot (and fitted, so chimneys built
     * before they knew how to join take their shape too).
     */
    public static void warm(ServerLevel level, ChimneyTrace.Result r) {
        warmAtLeast(level, r, 2);
    }

    /** Ensures every chimney block on an active/cooling flue path is at least {@code minHeat} (1 warm, 2 hot). */
    public static void warmAtLeast(ServerLevel level, ChimneyTrace.Result r, int minHeat) {
        if (r.draught() != ChimneyTrace.Draught.CHIMNEY) return;
        int target = Math.max(0, Math.min(2, minHeat));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int[] p = r.path();
        for (int i = 0; i + 2 < p.length; i += 3) {
            m.set(p[i], p[i + 1], p[i + 2]);
            BlockState st = level.getBlockState(m);
            if (!(st.getBlock() instanceof ChimneyBlock chimney)) continue;
            int nextHeat = Math.max(st.getValue(HEAT), target);
            BlockState hot = chimney.fitted(level, m, st).setValue(HEAT, nextHeat);
            if (hot != st) {
                BlockPos pos = m.immutable();
                level.setBlock(pos, hot, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                com.christmassurvival.thermal.HeatMelt.markChunkDirty(level, pos);
            }
        }
    }

    /** Warms any brick chimney stacked directly atop a lit furnace, campfire, or open fire. */
    public static void warmChimneyAbove(ServerLevel level, BlockPos heatSourcePos) {
        if (!(level.getBlockState(heatSourcePos.above()).getBlock() instanceof ChimneyBlock)) return;
        warm(level, trace(level, heatSourcePos));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HEAT) > 0;
    }

    /** Cools a step (unless a lit stove warms it again first), and melts the snow off a warm top. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(TOP)) {
            BlockPos up = pos.above();
            BlockState snow = level.getBlockState(up);
            if (snow.is(Blocks.SNOW)) {
                int layers = snow.getValue(SnowLayerBlock.LAYERS);
                level.setBlock(up, layers > 1 ? snow.setValue(SnowLayerBlock.LAYERS, layers - 1) : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.FALLING_WATER, up.getX() + 0.5, up.getY() + 0.2, up.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.0);
            } else if (snow.is(Blocks.SNOW_BLOCK)) {
                level.setBlock(up, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 7), Block.UPDATE_ALL);
            }
        }
        level.setBlock(pos, state.setValue(HEAT, state.getValue(HEAT) - 1), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        com.christmassurvival.thermal.HeatMelt.markChunkDirty(level, pos);
    }

    // ---- smoke -------------------------------------------------------------------------------------------------

    /** Where the smoke of a fire under {@code flue} goes: up the chimney standing on it, or not (see ChimneyTrace). */
    public static ChimneyTrace.Result trace(Level level, BlockPos flue) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        return ChimneyTrace.trace(flue.getX(), flue.getY(), flue.getZ(), new ChimneyTrace.Cells() {
            public boolean loaded(int x, int y, int z) {
                return level.isLoaded(m.set(x, y, z));
            }

            public boolean chimney(int x, int y, int z) {
                return level.getBlockState(m.set(x, y, z)).getBlock() instanceof ChimneyBlock;
            }

            public boolean open(int x, int y, int z) {
                m.set(x, y, z);
                return !level.getBlockState(m).isCollisionShapeFullBlock(level, m);
            }

            public boolean sky(int x, int y, int z) {
                // Under no roof at all: a glass roof keeps the smoke in too
                return y >= level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            }
        });
    }

    /**
     * A banya stove's smoke: up a chimney standing on it, or one built against its side (which leaves the stones open
     * for the water). The first chimney that draws wins.
     */
    public static ChimneyTrace.Result traceStove(Level level, BlockPos stove) {
        ChimneyTrace.Result top = trace(level, stove);
        if (top.draught().good) return top;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos side = stove.relative(d);
            if (!level.isLoaded(side) || !(level.getBlockState(side).getBlock() instanceof ChimneyBlock)) continue;
            ChimneyTrace.Result r = trace(level, side.below());
            if (r.draught().good) return r;
        }
        return top;
    }
}

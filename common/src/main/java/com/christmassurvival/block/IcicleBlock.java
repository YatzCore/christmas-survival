package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hanging icicle under snowy eaves, roofs and tree limbs.
 *
 * <p>Like real icicles they grow slowly while snow above melts in the daytime and refreezes: the tip
 * gets longer (size 1..3), then keeps growing down into the block below, up to {@link #MAX_LENGTH}
 * blocks. Blocks of the icicle that continue below are {@link #COLUMN}. They melt near strong light or
 * in warm places.
 *
 * <p>Big icicles are dangerous: they crack and fall when a player lingers underneath, now and then on
 * their own during the day thaw, when their support breaks, or when hit by a projectile. A falling
 * icicle hurts whoever it lands on and shatters.
 */
public class IcicleBlock extends Block implements Fallable {
    public static final MapCodec<IcicleBlock> CODEC = simpleCodec(IcicleBlock::new);
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 1, 3);
    /** True when the icicle continues into the block below (this block is a thick upper part). */
    public static final BooleanProperty COLUMN = BooleanProperty.create("column");
    /** Longest icicle, in blocks. */
    public static final int MAX_LENGTH = 3;
    /** Ticks between the warning crack and the fall: enough to step aside if you listen. */
    private static final int CRACK_DELAY = 22;

    private static final VoxelShape SHAPE_SMALL = Block.box(5.5, 8.5, 5.5, 12.5, 16, 10.5);
    private static final VoxelShape SHAPE_MEDIUM = Block.box(5.0, 4.0, 5.0, 13.0, 16, 11.0);
    private static final VoxelShape SHAPE_LARGE = Block.box(3.0, 0.5, 5.0, 13.5, 16, 11.0);
    private static final VoxelShape SHAPE_COLUMN = Block.box(3.0, 0.0, 4.5, 13.5, 16, 11.5);

    public IcicleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SIZE, 3).setValue(COLUMN, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZE, COLUMN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(COLUMN)) return SHAPE_COLUMN;
        return switch (state.getValue(SIZE)) {
            case 1 -> SHAPE_SMALL;
            case 2 -> SHAPE_MEDIUM;
            default -> SHAPE_LARGE;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        if (aboveState.getBlock() instanceof IcicleBlock) return aboveState.getValue(COLUMN);
        return aboveState.isFaceSturdy(level, above, Direction.DOWN) || aboveState.is(BlockTags.LEAVES);
    }

    // ---------------------------------------------------------------- growth, melting, thaw falls

    /** Local Y offset (0..1) of the hanging icicle tip for a given SIZE (1..3). */
    public static double tipYOffset(int size) {
        return switch (size) {
            case 1 -> 0.53;
            case 2 -> 0.25;
            default -> 0.03;
        };
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(COLUMN)) return;
        boolean warmLight = level.getBrightness(LightLayer.BLOCK, pos) >= 10;
        boolean sunnyThaw = level.isDay() && level.getBrightness(LightLayer.SKY, pos) >= 10;
        boolean springThaw = !ChristmasSeason.isClientSnowAndIceActive();
        if (!warmLight && !sunnyThaw && !springThaw) return;

        float dripChance = (warmLight || springThaw) ? 0.22f : 0.09f;
        if (random.nextFloat() >= dripChance) return;

        double tipY = tipYOffset(state.getValue(SIZE));
        double jx = (random.nextDouble() - 0.5) * 0.14;
        double jz = (random.nextDouble() - 0.5) * 0.14;
        level.addParticle(ParticleTypes.DRIPPING_WATER,
                pos.getX() + 0.5 + jx, pos.getY() + tipY, pos.getZ() + 0.5 + jz,
                0.0, 0.0, 0.0);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!ModConfig.get().hangingIciclesEnabled) return;
        boolean tip = !state.getValue(COLUMN);
        boolean cold = isCold(level, pos);
        boolean warmLight = level.getBrightness(LightLayer.BLOCK, pos) >= 12
                || com.christmassurvival.thermal.HeatMelt.meltsAt(level, pos);

        // Melting: only the tip shrinks, dripping, until the icicle is gone
        if (!cold || warmLight) {
            if (tip && random.nextFloat() < 0.5f) {
                shrinkTip(level, pos, state);
            }
            return;
        }

        BlockPos top = chainTop(level, pos);
        int length = chainLength(level, top);
        boolean thawing = level.isDay() && level.getBrightness(LightLayer.SKY, pos) >= 10;

        // Heavy icicles sometimes let go on their own while the sun loosens them
        if (thawing && length >= 2 && random.nextFloat() < 0.006f * length) {
            startCracking(level, top);
            return;
        }

        // Growth needs meltwater: snow or ice on/at the support, and grows mostly in the day
        if (!tip || !hasMeltwaterSource(level, top)) return;
        float chance = thawing ? 0.30f : 0.08f;
        if (random.nextFloat() >= chance) return;

        int size = state.getValue(SIZE);
        if (size < 3) {
            level.setBlock(pos, state.setValue(SIZE, size + 1), Block.UPDATE_ALL);
            return;
        }
        BlockPos below = pos.below();
        if (length < MAX_LENGTH && level.getBlockState(below).isAir() && level.getBlockState(below.below()).isAir()) {
            level.setBlock(pos, state.setValue(COLUMN, true), Block.UPDATE_ALL);
            level.setBlock(below, this.defaultBlockState().setValue(SIZE, 1), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.35f, 1.6f);
        }
    }

    private void shrinkTip(ServerLevel level, BlockPos pos, BlockState state) {
        int size = state.getValue(SIZE);
        level.sendParticles(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 2, 0.1, 0.0, 0.1, 0.0);
        if (size > 1) {
            level.setBlock(pos, state.setValue(SIZE, size - 1), Block.UPDATE_ALL);
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        // The block above was the upper part of this icicle: it becomes the new tip
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        if (aboveState.getBlock() instanceof IcicleBlock && aboveState.getValue(COLUMN)) {
            level.setBlock(above, aboveState.setValue(COLUMN, false), Block.UPDATE_ALL);
        }
    }

    private static boolean isCold(ServerLevel level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        if (biome.coldEnoughToSnow(pos)) return true;
        return level.dimension() == Level.OVERWORLD && ChristmasSeason.isSnowAndIceActive() && biome.hasPrecipitation();
    }

    private static boolean hasMeltwaterSource(ServerLevel level, BlockPos top) {
        BlockPos support = top.above();
        BlockState supportState = level.getBlockState(support);
        BlockState onTop = level.getBlockState(support.above());
        if (supportState.is(BlockTags.SNOW) || supportState.is(BlockTags.ICE)) return true;
        if (onTop.is(BlockTags.SNOW) || onTop.is(BlockTags.ICE)) return true;
        return supportState.is(BlockTags.LEAVES) && level.isRaining();
    }

    // ---------------------------------------------------------------- chain helpers

    /** The highest block of the icicle that contains {@code pos}. */
    public static BlockPos chainTop(LevelReader level, BlockPos pos) {
        BlockPos p = pos;
        for (int i = 0; i < MAX_LENGTH + 2; i++) {
            BlockState above = level.getBlockState(p.above());
            if (!(above.getBlock() instanceof IcicleBlock) || !above.getValue(COLUMN)) break;
            p = p.above();
        }
        return p;
    }

    /** Length in blocks of the icicle hanging from {@code top}. */
    public static int chainLength(LevelReader level, BlockPos top) {
        int length = 0;
        BlockPos p = top;
        while (length < MAX_LENGTH + 2) {
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof IcicleBlock)) break;
            length++;
            if (!s.getValue(COLUMN)) break;
            p = p.below();
        }
        return length;
    }

    /** True for icicles heavy enough to hurt: at least one full block long. */
    public static boolean isDangerous(LevelReader level, BlockPos anyPos) {
        BlockPos top = chainTop(level, anyPos);
        BlockState topState = level.getBlockState(top);
        return topState.getBlock() instanceof IcicleBlock
                && (topState.getValue(COLUMN) || topState.getValue(SIZE) >= 3);
    }

    /** Cracks audibly, then the whole icicle falls a moment later. */
    public static void startCracking(ServerLevel level, BlockPos anyPos) {
        BlockPos top = chainTop(level, anyPos);
        BlockState topState = level.getBlockState(top);
        if (!(topState.getBlock() instanceof IcicleBlock block)) return;
        if (level.getBlockTicks().hasScheduledTick(top, block)) return;
        level.playSound(null, top, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.9f, 0.55f);
        level.playSound(null, top, SoundEvents.POWDER_SNOW_BREAK, SoundSource.BLOCKS, 0.7f, 1.3f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, top.getX() + 0.5, top.getY() + 0.9, top.getZ() + 0.5,
                8, 0.3, 0.05, 0.3, 0.01);
        level.scheduleTick(top, block, CRACK_DELAY);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // The warning crack is over: the icicle lets go
        detachAndFall(level, pos, state);
    }

    // ---------------------------------------------------------------- falling

    /** Detaches this icicle into a damaging falling stalactite; the parts below follow it down. */
    public static void detachAndFall(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof IcicleBlock)) return;
        int size = state.getValue(SIZE);
        boolean column = state.getValue(COLUMN);
        if (size <= 1 && !column) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            shatterVisuals(level, pos);
            return;
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
        falling.dropItem = false;
        if (column) {
            falling.setHurtsEntities(4.0f, 20);
        } else {
            falling.setHurtsEntities(size >= 3 ? 3.0f : 2.0f, 14);
        }
        level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.65f, 1.45f);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            if (level instanceof ServerLevel sl) {
                detachAndFall(sl, pos, state);
                return level.getBlockState(pos);
            }
            return Blocks.AIR.defaultBlockState();
        }
        // The part below was broken off: this block becomes the tip again
        if (direction == Direction.DOWN && state.getValue(COLUMN) && !(neighborState.getBlock() instanceof IcicleBlock)) {
            return state.setValue(COLUMN, false);
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel sl) {
            detachAndFall(sl, hit.getBlockPos(), state);
        }
    }

    @Override
    public void onLand(Level level, BlockPos pos, BlockState state, BlockState replaceableState, FallingBlockEntity fallingBlock) {
        if (level instanceof ServerLevel sl) {
            // Shatter on landing instead of standing upright as an inverted icicle!
            sl.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            shatterVisuals(sl, pos);
        }
    }

    @Override
    public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity fallingBlock) {
        if (level instanceof ServerLevel sl) {
            shatterVisuals(sl, pos);
        }
    }

    private static void shatterVisuals(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.75f, 1.35f);
        level.sendParticles(ParticleTypes.SNOWFLAKE,
                pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                10, 0.25, 0.25, 0.25, 0.06);
    }
}

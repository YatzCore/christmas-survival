package com.christmassurvival.thermal;

import com.christmassurvival.block.ChimneyBlock;
import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.KamenkaBlockEntity;
import com.christmassurvival.block.LightPower;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.block.PechPart;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * How much each kind of fire warms the air around it. Every source has a heat (°C added right beside it) and a
 * reach (blocks); the warmth fades with distance and is gone at the reach. Standing among several, the strongest
 * counts in full and the others add a third of theirs.
 *
 * <p>A campfire warms a whole camp, lava scorches, a furnace or chimney warms its surroundings, a torch or lantern
 * takes a chill edge off, and a candle warms your hands.</p>
 */
public final class HeatSources {
    private HeatSources() {}

    public record Heat(float c, float reach) {}

    public static final Heat LAVA = new Heat(42f, 5.5f);
    public static final Heat CAMPFIRE = new Heat(30f, 6f);
    public static final Heat PECH = new Heat(28f, 5f);           // counted across its whole 2x2x2 masonry body
    public static final Heat KAMENKA = new Heat(28f, 5f);
    public static final Heat PIPE_HOT = new Heat(26f, 4.2f);     // a banya stove's iron pipe, smoke going up it
    public static final Heat FIRE = new Heat(24f, 4.5f);
    public static final Heat CHIMNEY_HOT = new Heat(23f, 4.0f);  // active brick chimney carrying hot flue gases
    public static final Heat SOUL_CAMPFIRE = new Heat(22f, 5f);  // the blue flame burns cooler
    public static final Heat BLAST_FURNACE = new Heat(22f, 4f);
    public static final Heat GREENHOUSE_HEATER = new Heat(18f, 6f); // gentle radiant conservatory radiator stove
    public static final Heat SMOKER = new Heat(18f, 3.5f);
    public static final Heat FURNACE = new Heat(17f, 3.5f);
    public static final Heat SOUL_FIRE = new Heat(15f, 3.5f);
    public static final Heat PIPE_WARM = new Heat(14f, 2.8f);    // ... cooling after the fire is out
    public static final Heat MAGMA = new Heat(14f, 2.8f);
    public static final Heat OTHER = new Heat(14f, 3f);          // anything else tagged christmassurvival:heat_sources
    public static final Heat SAMOVAR = new Heat(13f, 2.8f);
    public static final Heat CHRISTMAS_TREE = new Heat(12f, 5f); // the lights and the cosy glow of the yolka
    public static final Heat CHIMNEY_WARM = new Heat(11f, 2.5f);
    public static final Heat TORCH = new Heat(4f, 2f);
    public static final Heat LANTERN = new Heat(3f, 1.75f);
    public static final Heat SOUL_TORCH = new Heat(2.5f, 1.75f);
    public static final Heat WALL_LIGHTS = new Heat(2.5f, 2f);
    public static final Heat SOUL_LANTERN = new Heat(2f, 1.5f);
    public static final Heat JACK_O_LANTERN = new Heat(2f, 1.5f);
    public static final Heat CANDLE = new Heat(1.5f, 1.25f);

    /** Blocks searched around a spot, sideways (the farthest reach) and up and down. */
    public static final int SCAN = 6, SCAN_Y = 4;
    /** Several fires together never heat past this. */
    public static final float MAX_LIFT_C = 45f;
    /** The lift (°C) at which you are warmed through: frost melts at full speed and the blizzard can't get at you. */
    public static final float FULL_WARMTH_C = 20f;

    /** Whether {@code heat} physically warms snow/ice rather than being purely decorative lights. */
    public static boolean isMeltSource(Heat heat) {
        return heat != null && heat != CHRISTMAS_TREE && heat != WALL_LIGHTS;
    }

    /** Fast palette predicate matching any non-BlockEntity block that can melt snow/ice. */
    public static boolean isPotentialNonBeMeltBlock(BlockState st) {
        return !st.isAir() && !st.hasBlockEntity() && isMeltSource(heatOf(st));
    }

    /** The warmth (°C) of {@code heat} at {@code distance} blocks: full beside it, fading smoothly to 0 at the reach. */
    public static float contribution(Heat heat, double distance) {
        if (heat == null || distance >= heat.reach()) return 0f;
        double k = 1.0 - Math.max(0.0, distance) / heat.reach();
        return (float) (heat.c() * Math.pow(k, 1.5));
    }

    /** Running sum for several sources: the strongest in full, a third of each of the others, capped. */
    public static final class Sum {
        private float best, rest;

        public void add(float lift) {
            if (lift <= 0f) return;
            if (lift > best) {
                rest += best;
                best = lift;
            } else {
                rest += lift;
            }
        }

        public float lift() {
            return Math.min(MAX_LIFT_C, best + rest / 3f);
        }
    }

    /** 0..1: how much the fire warms the body through (thaws, dries, keeps the blizzard off). */
    public static float warmth(float liftC) {
        return Math.max(0f, Math.min(1f, liftC / FULL_WARMTH_C));
    }

    /** Distance from {@code target} to the nearest block of the 2x2x2 Pech stove rooted at {@code controller}. */
    public static double pechBoxDistance(int ctrlX, int ctrlY, int ctrlZ, int faceX, int faceZ,
                                         int targetX, int targetY, int targetZ, boolean biasUpward) {
        int[] s = PechPart.sideStep(faceX, faceZ);
        int ox = ctrlX + s[0] - faceX;
        int oz = ctrlZ + s[1] - faceZ;
        int minX = Math.min(ctrlX, ox), maxX = Math.max(ctrlX, ox);
        int minY = ctrlY, maxY = ctrlY + 1;
        int minZ = Math.min(ctrlZ, oz), maxZ = Math.max(ctrlZ, oz);
        int clampedX = Math.max(minX, Math.min(maxX, targetX));
        int clampedY = Math.max(minY, Math.min(maxY, targetY));
        int clampedZ = Math.max(minZ, Math.min(maxZ, targetZ));
        double dx = clampedX - targetX;
        double rawDy = clampedY - targetY;
        double dy = biasUpward ? (rawDy < 0 ? rawDy * 0.75 : rawDy * 1.25) : rawDy;
        double dz = clampedZ - targetZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Residual heat curve for unlit stoves whose brick masonry or bathhouse stones still hold warmth (20..100). */
    public static Heat storedMasonryHeat(Heat fullHeat, int storedLevel) {
        if (storedLevel < PechBlockEntity.NICHE_MIN_HEAT) return null;
        float frac = Math.min(1f, storedLevel / 100f);
        return new Heat(fullHeat.c() * 0.85f * frac, fullHeat.reach() * (0.55f + 0.30f * frac));
    }

    /** What heat a block gives off based strictly on its BlockState, or null. */
    public static Heat heatOf(BlockState st) {
        if (st.isAir()) return null;
        if (st.hasProperty(BlockStateProperties.LIT) && !st.getValue(BlockStateProperties.LIT)) return null;
        Block b = st.getBlock();
        if (b == Blocks.LAVA || b == Blocks.LAVA_CAULDRON) return LAVA;
        if (b == Blocks.SOUL_CAMPFIRE) return SOUL_CAMPFIRE;
        if (b instanceof CampfireBlock) return CAMPFIRE;
        if (b == Blocks.FIRE) return FIRE;
        if (b == Blocks.SOUL_FIRE) return SOUL_FIRE;
        if (b == Blocks.MAGMA_BLOCK) return MAGMA;
        if (b == Blocks.BLAST_FURNACE) return BLAST_FURNACE;
        if (b == Blocks.SMOKER) return SMOKER;
        if (b == Blocks.FURNACE || b instanceof AbstractFurnaceBlock) return FURNACE;
        if (b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH) return SOUL_TORCH;
        if (b == Blocks.TORCH || b == Blocks.WALL_TORCH) return TORCH;
        if (b == Blocks.SOUL_LANTERN) return SOUL_LANTERN;
        if (b == Blocks.LANTERN) return LANTERN;
        if (b == Blocks.JACK_O_LANTERN) return JACK_O_LANTERN;
        if (b instanceof AbstractCandleBlock) return st.hasProperty(BlockStateProperties.LIT) ? CANDLE : null;
        if (ModBlocks.PECH != null && b == ModBlocks.PECH.get()) {
            // count the stove once, at its mouth, not each of its eight blocks
            return st.getValue(PechBlock.PART) == PechPart.CONTROLLER ? PECH : null;
        }
        if (ModBlocks.KAMENKA != null && b == ModBlocks.KAMENKA.get()) return KAMENKA;
        if (b instanceof ChimneyBlock) {
            int heat = st.getValue(ChimneyBlock.HEAT);
            boolean pipe = st.getValue(ChimneyBlock.PIPE);
            if (heat == 0) return null;
            return pipe ? (heat == 2 ? PIPE_HOT : PIPE_WARM) : (heat == 2 ? CHIMNEY_HOT : CHIMNEY_WARM);
        }
        if (ModBlocks.SAMOVAR != null && b == ModBlocks.SAMOVAR.get()) return SAMOVAR;
        if (ModBlocks.GREENHOUSE_HEATER != null && b == ModBlocks.GREENHOUSE_HEATER.get()) return GREENHOUSE_HEATER;
        if (st.hasProperty(LightPower.PROPERTY) && st.getValue(LightPower.PROPERTY) == LightPower.OFF) return null;
        if (ModBlocks.CHRISTMAS_TREE != null && b == ModBlocks.CHRISTMAS_TREE.get()) return CHRISTMAS_TREE;
        if (st.is(ModBlocks.HEAT_SOURCES)) {
            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
            if (path.equals("christmas_tree_part")) return null;   // the tree counts once, at its base
            if (path.equals("wall_christmas_lights")) return WALL_LIGHTS;
            return OTHER;
        }
        return null;
    }

    /**
     * Live heat of a block at {@code pos}: handles unlit warm masonry ({@link PechBlockEntity} /
     * {@link KamenkaBlockEntity}) in addition to stateless blockstate heat.
     */
    public static Heat heatAt(LevelReader level, BlockPos pos, BlockState st) {
        if (st.getBlock() instanceof PechBlock) {
            if (st.getValue(PechBlock.PART) != PechPart.CONTROLLER) return null;
            if (st.getValue(PechBlock.LIT)) return PECH;
            if (level.getBlockEntity(pos) instanceof PechBlockEntity be) {
                return storedMasonryHeat(PECH, be.heat());
            }
            return null;
        }
        if (st.getBlock() instanceof KamenkaBlock) {
            if (st.getValue(KamenkaBlock.LIT)) return KAMENKA;
            if (level.getBlockEntity(pos) instanceof KamenkaBlockEntity be && be.stoneHeat() >= KamenkaBlockEntity.STEAM_MIN_STONE_HEAT) {
                return storedMasonryHeat(KAMENKA, be.stoneHeat());
            }
            return null;
        }
        return heatOf(st);
    }

    private record Cached(float lift, long at) {}

    private static final java.util.Map<Long, Cached> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * {@link #liftAt} for mobs: a herd standing together shares one scan, and a spot is scanned again only after a
     * second.
     */
    public static float liftCached(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        long key = pos.asLong() * 31L + level.dimension().location().hashCode();
        Cached c = CACHE.get(key);
        if (c != null && now - c.at() >= 0 && now - c.at() < 20L) return c.lift();
        if (CACHE.size() > 4096) CACHE.clear();
        float lift = liftAt(level, pos);
        CACHE.put(key, new Cached(lift, now));
        return lift;
    }

    public static void clear() {
        CACHE.clear();
    }

    /**
     * Outdoor weather effectiveness [0.5 .. 1.0]: howling wind and wet snow strip heat away from exposed fires,
     * stoves, chimneys, and furnaces proportionally to storm intensity.
     */
    public static float openWeatherEfficiency(WinterWeatherPhase phase, float phaseProgress, boolean snowActive) {
        if (!snowActive || phase == null) return 1.0f;
        float p = Math.max(0f, Math.min(1f, phaseProgress));
        return switch (phase) {
            case CLEAR -> 1.00f;
            case AFTER_BLIZZARD_CALM -> 0.95f;
            case LIGHT_SNOW -> 0.85f;
            case HEAVY_SNOW -> 0.70f;
            case BLIZZARD_EASING -> 0.60f + 0.25f * p;
            case BLIZZARD -> 0.50f;
        };
    }

    /**
     * Weather efficiency at a heat source: sky-exposed sources take the full storm penalty; roofed/indoor sources
     * retain 60% more of their output (still chilled slightly by storm draughts).
     */
    public static float weatherEfficiency(WinterWeatherPhase phase, float phaseProgress,
                                          boolean snowActive, boolean exposedToWeather) {
        float open = openWeatherEfficiency(phase, phaseProgress, snowActive);
        return exposedToWeather ? open : 1.0f - 0.4f * (1.0f - open);
    }

    /** Scales a {@link Heat} profile by a weather effectiveness factor. */
    public static Heat scaleHeat(Heat heat, float efficiency) {
        if (heat == null || efficiency <= 0f) return null;
        if (efficiency >= 0.999f) return heat;
        return new Heat(heat.c() * efficiency, heat.reach() * (0.85f + 0.15f * efficiency));
    }

    /**
     * True if {@code pos} sits outdoors in a precipitation biome with no motion-blocking roof above it (glass, slabs,
     * stairs, planks, chimney blocks, leaves above {@code pos} all protect from wind and snow).
     */
    public static boolean isWeatherExposed(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !level.getBiome(pos).value().hasPrecipitation()) return false;
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
    }

    /** True if any top cell of the 2x2x2 Pech stove sits unroofed in a precipitation biome. */
    public static boolean isPechWeatherExposed(ServerLevel level, BlockPos ctrl, Direction facing) {
        if (level.dimension() != Level.OVERWORLD || !level.getBiome(ctrl).value().hasPrecipitation()) return false;
        int fx = facing.getStepX(), fz = facing.getStepZ();
        int[] s = PechPart.sideStep(fx, fz);
        int topY = ctrl.getY() + 1;
        for (int side = 0; side <= 1; side++) {
            for (int back = 0; back <= 1; back++) {
                int x = ctrl.getX() + s[0] * side - fx * back;
                int z = ctrl.getZ() + s[1] * side - fz * back;
                if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) <= topY + 1) return true;
            }
        }
        return false;
    }

    /** Weather efficiency at a single block source for the Overworld's current winter phase. */
    public static float weatherEfficiencyAt(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !ChristmasSeason.isSnowAndIceActive()) return 1.0f;
        MinecraftServer server = level.getServer();
        float progress = server != null ? NaughtyListSavedData.get(server).getPhaseProgress() : 0f;
        return weatherEfficiency(ChristmasSeason.getServerPhase(), progress, true, isWeatherExposed(level, pos));
    }

    /** Weather efficiency for a 2x2x2 Pech stove's current shelter state and winter phase. */
    public static float pechWeatherEfficiencyAt(ServerLevel level, BlockPos ctrl, Direction facing) {
        if (level.dimension() != Level.OVERWORLD || !ChristmasSeason.isSnowAndIceActive()) return 1.0f;
        MinecraftServer server = level.getServer();
        float progress = server != null ? NaughtyListSavedData.get(server).getPhaseProgress() : 0f;
        return weatherEfficiency(ChristmasSeason.getServerPhase(), progress, true, isPechWeatherExposed(level, ctrl, facing));
    }

    /** The warmth (°C) fires add to the air of the cell at {@code pos}. */
    public static float liftAt(ServerLevel level, BlockPos pos) {
        Sum sum = new Sum();
        LongOpenHashSet seenPechs = null;
        BlockPos.MutableBlockPos cur = new BlockPos.MutableBlockPos();
        boolean snowActive = level.dimension() == Level.OVERWORLD && ChristmasSeason.isSnowAndIceActive();
        WinterWeatherPhase phase = snowActive ? ChristmasSeason.getServerPhase() : null;
        float progress = 0f;
        if (snowActive) {
            MinecraftServer server = level.getServer();
            if (server != null) progress = NaughtyListSavedData.get(server).getPhaseProgress();
        }

        for (int dx = -SCAN; dx <= SCAN; dx++) {
            for (int dz = -SCAN; dz <= SCAN; dz++) {
                for (int dy = -SCAN_Y; dy <= SCAN_Y; dy++) {
                    cur.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    BlockState st = level.getBlockState(cur);
                    if (st.getBlock() instanceof PechBlock) {
                        BlockPos ctrl = st.getValue(PechBlock.PART) == PechPart.CONTROLLER
                                ? cur.immutable() : PechBlock.controller(cur, st);
                        if (seenPechs == null) seenPechs = new LongOpenHashSet(4);
                        if (!seenPechs.add(ctrl.asLong())) continue;
                        BlockState ctrlState = level.getBlockState(ctrl);
                        Heat h = heatAt(level, ctrl, ctrlState);
                        if (h == null) continue;
                        Direction f = ctrlState.getValue(PechBlock.FACING);
                        if (snowActive) {
                            h = scaleHeat(h, weatherEfficiency(phase, progress, true, isPechWeatherExposed(level, ctrl, f)));
                        }
                        sum.add(contribution(h, pechBoxDistance(ctrl.getX(), ctrl.getY(), ctrl.getZ(),
                                f.getStepX(), f.getStepZ(), pos.getX(), pos.getY(), pos.getZ(), true)));
                        continue;
                    }
                    Heat h = heatAt(level, cur, st);
                    if (h == null) continue;
                    if (snowActive && isMeltSource(h)) {
                        h = scaleHeat(h, weatherEfficiency(phase, progress, true, isWeatherExposed(level, cur)));
                    }
                    // warm air rises: a fire below you reaches a little farther than one above
                    double vy = dy < 0 ? dy * 0.75 : dy * 1.25;
                    sum.add(contribution(h, Math.sqrt(dx * dx + vy * vy + dz * dz)));
                }
            }
        }
        return sum.lift();
    }
}

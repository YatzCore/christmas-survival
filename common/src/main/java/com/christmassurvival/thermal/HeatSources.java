package com.christmassurvival.thermal;

import com.christmassurvival.block.LightPower;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * How much each kind of fire warms the air around it. Every source has a heat (°C added right beside it) and a
 * reach (blocks); the warmth fades with distance and is gone at the reach. Standing among several, the strongest
 * counts in full and the others add a third of theirs.
 *
 * <p>A campfire warms a whole camp, lava scorches, a furnace warms whoever stands at it, a torch or a lantern
 * barely takes the edge off, a candle warms your hands.</p>
 */
public final class HeatSources {
    private HeatSources() {}

    public record Heat(float c, float reach) {}

    public static final Heat LAVA = new Heat(40f, 5f);
    public static final Heat CAMPFIRE = new Heat(30f, 6f);
    public static final Heat FIRE = new Heat(24f, 4f);
    public static final Heat PECH = new Heat(22f, 4f);         // its house is warmed by the room model, this is its side
    public static final Heat KAMENKA = new Heat(22f, 4f);
    public static final Heat SOUL_CAMPFIRE = new Heat(18f, 5f);  // the blue flame burns cooler
    public static final Heat BLAST_FURNACE = new Heat(16f, 3.5f);
    public static final Heat SMOKER = new Heat(13f, 3f);
    public static final Heat FURNACE = new Heat(12f, 3f);
    public static final Heat SOUL_FIRE = new Heat(12f, 3f);
    public static final Heat MAGMA = new Heat(10f, 2f);
    public static final Heat PIPE_HOT = new Heat(12f, 2.5f);     // a banya stove's iron pipe, smoke going up it
    public static final Heat PIPE_WARM = new Heat(6f, 2f);       // ... cooling after the fire is out
    public static final Heat CHIMNEY_HOT = new Heat(7f, 2.5f);   // brick holds the heat in more
    public static final Heat CHIMNEY_WARM = new Heat(3.5f, 2f);
    public static final Heat SAMOVAR = new Heat(9f, 2.5f);
    public static final Heat CHRISTMAS_TREE = new Heat(12f, 5f); // the lights and the cosy glow of the yolka
    public static final Heat OTHER = new Heat(10f, 3f);          // anything else tagged christmassurvival:heat_sources
    public static final Heat TORCH = new Heat(4f, 2f);
    public static final Heat LANTERN = new Heat(3f, 1.75f);
    public static final Heat WALL_LIGHTS = new Heat(2.5f, 2f);
    public static final Heat CANDLE = new Heat(1.5f, 1.25f);
    public static final Heat JACK_O_LANTERN = new Heat(2f, 1.5f);

    /** Blocks searched around a spot, sideways (the farthest reach) and up and down. */
    public static final int SCAN = 6, SCAN_Y = 3;
    /** Several fires together never heat past this. */
    public static final float MAX_LIFT_C = 45f;
    /** The lift (°C) at which you are warmed through: frost melts at full speed and the blizzard can't get at you. */
    public static final float FULL_WARMTH_C = 20f;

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

    /** What heat a block gives off, or null (unlit, switched off or not a heat source at all). */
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
        if (b == Blocks.FURNACE) return FURNACE;
        if (b == Blocks.TORCH || b == Blocks.WALL_TORCH) return TORCH;
        if (b == Blocks.LANTERN) return LANTERN;
        if (b == Blocks.JACK_O_LANTERN) return JACK_O_LANTERN;
        if (b instanceof AbstractCandleBlock) return st.hasProperty(BlockStateProperties.LIT) ? CANDLE : null;
        if (ModBlocks.PECH != null && b == ModBlocks.PECH.get()) {
            // count the stove once, at its mouth, not each of its eight blocks
            return st.getValue(com.christmassurvival.block.PechBlock.PART) == com.christmassurvival.block.PechPart.CONTROLLER ? PECH : null;
        }
        if (ModBlocks.KAMENKA != null && b == ModBlocks.KAMENKA.get()) return KAMENKA;
        if (b instanceof com.christmassurvival.block.ChimneyBlock) {
            int heat = st.getValue(com.christmassurvival.block.ChimneyBlock.HEAT);
            boolean pipe = st.getValue(com.christmassurvival.block.ChimneyBlock.PIPE);
            if (heat == 0) return null;
            return pipe ? (heat == 2 ? PIPE_HOT : PIPE_WARM) : (heat == 2 ? CHIMNEY_HOT : CHIMNEY_WARM);
        }
        if (ModBlocks.SAMOVAR != null && b == ModBlocks.SAMOVAR.get()) return SAMOVAR;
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

    /** The warmth (°C) fires add to the air of the cell at {@code pos}. */
    public static float liftAt(ServerLevel level, BlockPos pos) {
        Sum sum = new Sum();
        BlockPos.MutableBlockPos cur = new BlockPos.MutableBlockPos();
        for (int dx = -SCAN; dx <= SCAN; dx++) {
            for (int dz = -SCAN; dz <= SCAN; dz++) {
                for (int dy = -SCAN_Y; dy <= SCAN_Y; dy++) {
                    cur.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    Heat h = heatOf(level.getBlockState(cur));
                    if (h == null) continue;
                    // warm air rises: a fire below you reaches a little farther than one above
                    double vy = dy < 0 ? dy * 0.75 : dy * 1.25;
                    sum.add(contribution(h, Math.sqrt(dx * dx + vy * vy + dz * dz)));
                }
            }
        }
        return sum.lift();
    }
}

package com.christmassurvival.thermal;

import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashSet;
import java.util.Set;

/**
 * Fires melt the snow and ice around them, each by its own heat (see {@link HeatSources}) and the weather: where
 * the fire lifts the air above freezing, snow settles layer by layer, ice thins and cracks into water and icicle
 * tips drip away, the nearest first. A campfire clears a wide ring on a mild day but only its own hearth in a
 * blizzard; a furnace or a samovar just the snow at its foot.
 *
 * <p>Every two seconds, for the fires that have a block entity (campfires, furnaces, the stoves, the samovar) within
 * two chunks of a player; the yolka keeps its snow. Torches, lava and fire melt by their light, as in vanilla.</p>
 */
public final class HeatMelt {
    private HeatMelt() {}

    private static final int PERIOD = 40, CHUNKS = 2, MAX_TRIES = 24;

    /** The lift a fire must give for the air to rise above freezing here (at least half a degree). */
    public static float need(float outsideC) {
        return Math.max(0.5f, 1f - outsideC);
    }

    /** How far (blocks) {@code heat} melts in air at {@code outsideC}: where its warmth still reaches {@link #need}. */
    public static float meltRadius(HeatSources.Heat heat, float outsideC) {
        float need = need(outsideC);
        if (heat == null || need >= heat.c()) return 0f;
        return (float) (heat.reach() * (1.0 - Math.pow(need / heat.c(), 2.0 / 3.0)));
    }

    /** 0..1: how likely a spot melts a step this round; near the fire it goes quickly, at the edge slowly. */
    public static float meltChance(float lift, float need, float heatC) {
        if (lift < need) return 0f;
        return 0.15f + 0.85f * Math.min(1f, (lift - need) / Math.max(0.5f, heatC - need));
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % PERIOD != 0 || !ChristmasSeason.isActive()) return;
        ServerLevel level = server.overworld();
        if (level == null || level.players().isEmpty()) return;
        Set<Long> done = new HashSet<>();
        RandomSource rng = level.random;
        for (ServerPlayer player : level.players()) {
            int pcx = player.blockPosition().getX() >> 4, pcz = player.blockPosition().getZ() >> 4;
            for (int cx = pcx - CHUNKS; cx <= pcx + CHUNKS; cx++) {
                for (int cz = pcz - CHUNKS; cz <= pcz + CHUNKS; cz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        BlockPos src = be.getBlockPos();
                        HeatSources.Heat heat = HeatSources.heatOf(be.getBlockState());
                        // the yolka's and the garlands' glow is cosy, not hot: the snow around the tree stays
                        if (heat == null || heat == HeatSources.CHRISTMAS_TREE || heat == HeatSources.WALL_LIGHTS
                                || !done.add(src.asLong())) continue;
                        meltAround(level, src, heat, rng);
                    }
                }
            }
        }
    }

    private static void meltAround(ServerLevel level, BlockPos src, HeatSources.Heat heat, RandomSource rng) {
        float outside = AirTemperature.outsideC(level, src);
        float radius = meltRadius(heat, outside);
        if (radius < 0.75f) return;
        float need = need(outside);
        int tries = Math.min(MAX_TRIES, 2 + Math.round(radius * radius * 1.5f));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            double ang = rng.nextDouble() * Math.PI * 2, r = Math.sqrt(rng.nextDouble()) * (radius + 0.5);
            int dx = (int) Math.round(Math.cos(ang) * r), dz = (int) Math.round(Math.sin(ang) * r);
            int dy = rng.nextInt(5) - 2;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float lift = HeatSources.contribution(heat, d);
            if (rng.nextFloat() >= meltChance(lift, need, heat.c())) continue;
            p.set(src.getX() + dx, src.getY() + dy, src.getZ() + dz);
            if (level.isLoaded(p)) meltOne(level, p.immutable());
        }
    }

    /** One step of melting: a snow layer less, a snow block to layers, ice to thin ice to water, an icicle tip gone. */
    private static void meltOne(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        Block b = st.getBlock();
        if (b == Blocks.SNOW) {
            int layers = st.getValue(SnowLayerBlock.LAYERS);
            level.setBlock(pos, layers > 1 ? st.setValue(SnowLayerBlock.LAYERS, layers - 1) : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            drip(level, pos);
        } else if (b == Blocks.SNOW_BLOCK) {
            level.setBlock(pos, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 7), Block.UPDATE_ALL);
            drip(level, pos);
        } else if (b instanceof LakeIceBlock && ModBlocks.THIN_ICE != null) {
            level.setBlock(pos, ModBlocks.THIN_ICE.get().defaultBlockState(), Block.UPDATE_ALL);
            drip(level, pos);
        } else if (b instanceof ThinIceBlock) {
            int cracks = st.getValue(ThinIceBlock.CRACKS);
            level.setBlock(pos, cracks < 2 ? st.setValue(ThinIceBlock.CRACKS, cracks + 1) : water(level, pos), Block.UPDATE_ALL);
            drip(level, pos);
        } else if (b == Blocks.ICE || b == Blocks.FROSTED_ICE) {
            level.setBlock(pos, water(level, pos), Block.UPDATE_ALL);
            drip(level, pos);
        } else if (b instanceof IcicleBlock && !(level.getBlockState(pos.below()).getBlock() instanceof IcicleBlock)) {
            level.removeBlock(pos, false);
            drip(level, pos);
        }
    }

    /** Ice melts to water where it rests on something (as vanilla ice does), into air over a drop. */
    private static BlockState water(ServerLevel level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.blocksMotion() || below.liquid() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static void drip(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.3, 0.1, 0.3, 0.0);
    }

    public static void clear() {}
}

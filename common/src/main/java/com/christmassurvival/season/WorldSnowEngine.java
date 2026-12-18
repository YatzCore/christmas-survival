package com.christmassurvival.season;

import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.config.ModConfig;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.thermal.HeatMelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Full-world snow & shoreline-ice engine:
 * 1. A continuous world-space 2D noise blanket driven by global {@code worldSnowDepth} gives each
 *    column its target snow height.
 * 2. Newly sent chunks are brought up to date right before they reach clients
 *    ({@link #onBeforeSendChunk}).
 * 3. A world-wide scheduler visits every loaded chunk in all players' render distance in shuffled
 *    order ({@link SnowChunkRing}), a few scattered columns at a time, so snow thickens (and melts)
 *    at the same rate everywhere: no ring around the player, no chunk grid.
 */
public final class WorldSnowEngine {
    private static final int DISCOVERY_CHECKS_PER_PLAYER = 28;

    private static ServerLevel trackedLevel = null;
    /** Shared per-tick time budget for pre-send catch-up and its overflow list. */
    private static final CatchUpBudget CATCH_UP = new CatchUpBudget(SnowRules.PRESEND_BUDGET_NANOS, System::nanoTime);

    // Circular render-distance offset table cached for current viewDistance
    private static int cachedRadius = -1;
    private static int[][] circularOffsets = new int[0][];
    private static int discoveryCursor = 0;

    // Shuffled ring of in-view chunks + per-chunk column permutation progress
    private static final SnowChunkRing RING = new SnowChunkRing();
    private static final Random RING_RNG = new Random();
    /** While > 0, the scheduler settles snow down toward a lowered depth (set by depth commands). */
    private static int settleLatchTicks = 0;
    /** While > 0, the scheduler grows snow toward a raised depth even under clear skies (set by depth commands). */
    private static int growLatchTicks = 0;
    /** True during a depth-command settle: settling may jump several layers per visit. */
    private static boolean fastSettle = false;
    /** Stale ring entries checked per tick while IDLE, so the ring can't bloat during calm weather. */
    private static final int IDLE_PRUNE_CHECKS = 64;

    /** Set by {@link #stepIceField} during one chunk visit: a cell could still advance / retreatable engine ice was seen. */
    private static boolean visitIcePending = false;
    private static boolean visitIceSeen = false;

    private WorldSnowEngine() {}

    /** Resets transient scheduler state whenever the Overworld instance changes (world reload/switch). */
    private static void ensureLevel(ServerLevel level) {
        if (trackedLevel != level) {
            trackedLevel = level;
            RING.clear();
            settleLatchTicks = 0;
            growLatchTicks = 0;
            discoveryCursor = 0;
            CATCH_UP.clear();
        }
    }

    private static int oneCycleTicks() {
        int perTick = Math.max(1, SnowRules.columnsPerTick(RING.size()));
        int cycleTicks = (int) Math.ceil(RING.size() * 256 / (double) perTick);
        return Math.max(SnowRules.CYCLE_TICKS, cycleTicks + 20);
    }

    /** Called when the global depth is lowered by command: settle every in-view chunk down for about one full cycle. */
    public static void requestSettleCycle() {
        growLatchTicks = 0;
        settleLatchTicks = oneCycleTicks();
    }

    /** Called when the global depth is raised by command: grow every in-view chunk up for about one full cycle. */
    public static void requestGrowCycle() {
        settleLatchTicks = 0;
        growLatchTicks = oneCycleTicks();
    }

    /**
     * Vanilla's own weather tick (freeze water to Ice, add snow layers) runs only inside simulation
     * distance, which shows up as a square. While the season runs in the Overworld this engine owns
     * snow and ice everywhere, so vanilla's step is switched off there.
     */
    public static boolean vanillaSnowAllowed(boolean isOverworld, boolean snowAndIceActive) {
        return !(isOverworld && snowAndIceActive);
    }

    /** Vanilla freezing stays on when realistic ice is disabled in config, since the engine then never freezes water. */
    public static boolean vanillaFreezeAllowed(boolean isOverworld, boolean snowAndIceActive, boolean realisticIce) {
        return !(isOverworld && snowAndIceActive && realisticIce);
    }

    /**
     * Realistic ice off: vanilla froze warm-biome water to Ice in season, so the season end melts it as
     * before. Realistic ice on: minecraft:ice is never removed by the engine.
     */
    public static boolean seasonEndMeltsVanillaIce(boolean realisticIce) {
        return !realisticIce;
    }

    // ==================== CONTINUOUS WORLD-SPACE SNOW NOISE ====================

    /** Deterministic fast integer hash -> [0.0, 1.0]. */
    public static float hash2D(int ix, int iz) {
        int h = ix * 374761393 + iz * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        return (h & 0xFFFF) / 65535.0f;
    }

    /** Allocation-free 2D smooth value noise in [0.0, 1.0], continuous across all chunk borders. */
    public static float valueNoise2D(float x, float z) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        float fx = x - x0;
        float fz = z - z0;
        float ux = fx * fx * (3.0f - 2.0f * fx);
        float uz = fz * fz * (3.0f - 2.0f * fz);

        float v00 = hash2D(x0, z0);
        float v10 = hash2D(x0 + 1, z0);
        float v01 = hash2D(x0, z0 + 1);
        float v11 = hash2D(x0 + 1, z0 + 1);

        float a = v00 + (v10 - v00) * ux;
        float b = v01 + (v11 - v01) * ux;
        return a + (b - a) * uz;
    }

    /** Two-octave continuous world-space blanket noise [0.0, 1.0] for organic drifts & zero chunk seams. */
    public static float snowBlanketNoise(int worldX, int worldZ) {
        float macro = valueNoise2D(worldX * 0.055f, worldZ * 0.055f);
        float detail = valueNoise2D(worldX * 0.17f + 31.7f, worldZ * 0.17f - 19.3f);
        return macro * 0.74f + detail * 0.26f;
    }

    /** Wind facts of open, level ground: no lee, no scour, no slope. */
    private static final SnowField.WindFacts FLAT_FACTS = new SnowField.WindFacts(0f, 0f, 0f);

    // Rounded heightmap sample offsets along the drift wind (upwind d = 1..3, downwind 3), set once per
    // tick / catch-up from the saved drift so columns do no float math or SavedData lookups.
    private static int up1X = -1, up1Z = 0, up2X = -2, up2Z = 0, up3X = -3, up3Z = 0, down3X = 3, down3Z = 0;

    /** Resolves the unit drift wind into the sample offsets used by {@link #sampleWindFacts}. */
    private static void loadDriftOffsets(float[] driftWind) {
        float[] u = ColdClimate.unitDrift(driftWind);
        up1X = -Math.round(u[0]);
        up1Z = -Math.round(u[1]);
        up2X = -Math.round(u[0] * 2f);
        up2Z = -Math.round(u[1] * 2f);
        up3X = -Math.round(u[0] * 3f);
        up3Z = -Math.round(u[1] * 3f);
        down3X = Math.round(u[0] * 3f);
        down3Z = Math.round(u[1] * 3f);
    }

    /**
     * Pure deterministic target snow height (0..14 layers total; 9..14 = 8-layer base + upper drift block)
     * for a column of open, level ground (flat wind facts) at global {@code worldSnowDepth}.
     */
    public static int computeTargetLayers(int worldX, int worldZ, float worldSnowDepth, boolean banked, boolean onLeaves) {
        return targetLayersFor(worldX, worldZ, worldSnowDepth, banked, onLeaves, FLAT_FACTS);
    }

    /**
     * Target snow height shaped by the wind: reads the drift wind and the loaded heightmap
     * 1..3 blocks upwind and 3 downwind of the column ({@code h0} = its MOTION_BLOCKING height).
     */
    public static int computeTargetLayers(ServerLevel level, int worldX, int worldZ, int h0,
                                          float worldSnowDepth, boolean banked, boolean onLeaves) {
        MinecraftServer server = level.getServer();
        if (server != null) {
            loadDriftOffsets(NaughtyListSavedData.get(server).getDriftWind());
        }
        return fieldTargetLayers(level, null, worldX, worldZ, h0, worldSnowDepth, banked, onLeaves);
    }

    /** Engine path: like the level overload, but uses the offsets already loaded this tick / catch-up. */
    private static int fieldTargetLayers(ServerLevel level, LevelChunk chunk, int worldX, int worldZ, int h0,
                                         float worldSnowDepth, boolean banked, boolean onLeaves) {
        if (worldSnowDepth <= 0.015f) return 0;
        LevelChunk own = chunk;
        if (own == null || own.getPos().x != (worldX >> 4) || own.getPos().z != (worldZ >> 4)) {
            own = level.getChunkSource().getChunkNow(worldX >> 4, worldZ >> 4);
        }
        int ground = own != null ? groundY(own, worldX, worldZ, h0) : h0;
        return targetLayersFor(worldX, worldZ, worldSnowDepth, banked, onLeaves,
                sampleWindFacts(level, own, worldX, worldZ, ground));
    }

    /**
     * Snow field target: {@link SnowField#targetLayers} from the snowfall, the wind facts and the smooth
     * blanket noise; leaves keep their thin canopy cap; walls/doors bank via {@link SnowField#bankedLayers}.
     */
    private static int targetLayersFor(int worldX, int worldZ, float worldSnowDepth, boolean banked,
                                       boolean onLeaves, SnowField.WindFacts facts) {
        int layers = fieldLayersUncapped(worldX, worldZ, worldSnowDepth, banked, onLeaves, facts);
        if (!onLeaves) layers = scaleDepth(layers); // the thin canopy cap on leaves stays as it is
        return Math.min(maxLayers(), layers);
    }

    /** The config's snow depth multiplier; snow that would lie keeps at least one layer. */
    static int scaleDepth(int layers) {
        float m = com.christmassurvival.config.ModConfig.get().snowDepthMultiplier;
        if (layers <= 0 || Math.abs(m - 1f) < 0.001f) return layers;
        return Math.max(1, Math.round(layers * m));
    }

    /** The config's cap on snow depth, in layers (8 a full block, up to 15 with a drift on top). */
    static int maxLayers() {
        return Math.max(1, Math.min(15, com.christmassurvival.config.ModConfig.get().maxSnowLayers));
    }

    private static int fieldLayersUncapped(int worldX, int worldZ, float worldSnowDepth, boolean banked,
                                           boolean onLeaves, SnowField.WindFacts facts) {
        if (worldSnowDepth <= 0.015f) return 0;

        float n = snowBlanketNoise(worldX, worldZ);

        // Leaves keep a realistic 1-2 layer snowy canopy instead of jagged snow towers (unshaped by wind).
        // Below depth 1 they fill in with the flat field, so canopies do not whiten before the ground.
        if (onLeaves) {
            if (worldSnowDepth < 1.0f && SnowField.targetLayers(worldSnowDepth, FLAT_FACTS, n) <= 0) return 0;
            return (worldSnowDepth >= 2.0f && n > 0.45f) ? 2 : 1;
        }

        int base = SnowField.targetLayers(worldSnowDepth, facts, n);

        if (banked) {
            // Banked snowdrifts against doors/walls pile reliably high (9..14 layers at peak blizzard!)
            return SnowField.bankedLayers(worldSnowDepth, n, base);
        }
        return base;
    }

    /** Wind facts of one column from the cached drift offsets; samples in unloaded chunks read as {@code h0}. */
    private static SnowField.WindFacts sampleWindFacts(ServerLevel level, LevelChunk chunk, int worldX, int worldZ, int h0) {
        return SnowField.windFacts(h0,
                heightAt(level, chunk, worldX + up1X, worldZ + up1Z, h0),
                heightAt(level, chunk, worldX + up2X, worldZ + up2Z, h0),
                heightAt(level, chunk, worldX + up3X, worldZ + up3Z, h0),
                heightAt(level, chunk, worldX + down3X, worldZ + down3Z, h0));
    }

    /** MOTION_BLOCKING height at (x, z) from a loaded chunk only ({@code hint} reused when it contains it). */
    private static int heightAt(ServerLevel level, LevelChunk hint, int x, int z, int fallback) {
        int cx = x >> 4;
        int cz = z >> 4;
        LevelChunk c = hint;
        if (c == null || c.getPos().x != cx || c.getPos().z != cz) {
            c = level.getChunkSource().getChunkNow(cx, cz);
            if (c == null) return fallback;
        }
        return groundY(c, x, z, c.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15));
    }

    /** Scratch position for {@link #groundY}; server thread only. */
    private static final BlockPos.MutableBlockPos GROUND_PROBE = new BlockPos.MutableBlockPos();

    /**
     * Ground height under the engine's own snow: steps down (at most 2) while the surface block at
     * {@code y} is engine snow, so drifts and snowlogged plants never read as terrain crests.
     */
    private static int groundY(LevelChunk c, int x, int z, int y) {
        for (int i = 0; i < 2 && isEngineSnow(c.getBlockState(GROUND_PROBE.set(x, y, z))); i++) {
            y--;
        }
        return y;
    }

    /** Snow the engine places: snow layers, snow blocks, and snowlogged plants (not snowlogged fences). */
    private static boolean isEngineSnow(BlockState st) {
        return st.getBlock() instanceof SnowLayerBlock
                || st.is(Blocks.SNOW_BLOCK)
                || (st.getBlock() instanceof SnowloggedBlock && !st.getValue(SnowloggedBlock.SOLID_COLLISION));
    }

    /**
     * Pure deterministic target snow depth [0..5] for forest floors underneath tree canopies:
     * Wind blows snow beneath branches shortly after open terrain begins coating (depth >= 0.25),
     * carpets woodland grass/ferns/flowers continuously during Light/Heavy Snow (1-2 layers),
     * and builds 2-4 layer drifts (up to 5 against trunks/walls) during Blizzards.
     */
    public static int computeUnderTreeTargetLayers(int worldX, int worldZ, float worldSnowDepth, boolean banked) {
        return Math.min(maxLayers(), scaleDepth(underTreeLayersUncapped(worldX, worldZ, worldSnowDepth, banked)));
    }

    private static int underTreeLayersUncapped(int worldX, int worldZ, float worldSnowDepth, boolean banked) {
        if (worldSnowDepth < 0.18f) return 0;

        float n = snowBlanketNoise(worldX, worldZ);
        float effective = (worldSnowDepth - 0.14f) * 0.78f;
        if (effective < 1.0f) {
            return (n <= effective * 1.15f) ? 1 : 0;
        }
        int base = Math.max(1, Math.min(4, Math.round(effective * (0.68f + 0.48f * n))));
        if (banked && worldSnowDepth >= 1.85f) {
            return Math.min(5, base + 1);
        }
        return base;
    }

    // ==================== PRE-SEND CHUNK CATCH-UP (ZERO POP-IN, ZERO SQUARES) ====================

    /**
     * Hooked from {@link com.christmassurvival.mixin.PlayerChunkSenderMixin} right BEFORE a chunk
     * is packed and sent to a player's client. Any newly explored or distant chunk catches up
     * to the world's current snow blanket in ~0.25ms before transmission — zero extra network
     * packets, zero Sodium rebuilds, and seamless snow all the way to the horizon!
     */
    public static void onBeforeSendChunk(ServerLevel level, LevelChunk chunk) {
        if (level.dimension() != Level.OVERWORLD) return;
        MinecraftServer server = level.getServer();
        if (server == null) return;
        ensureLevel(level);

        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        boolean snowActive = ChristmasSeason.isSnowAndIceActive();
        int targetEpoch = snowActive ? data.getTargetSnowEpoch() : 0;
        long chunkKey = chunk.getPos().toLong();
        int chunkEpoch = data.getChunkSnowEpoch(chunkKey);

        if (chunkEpoch == targetEpoch && !iceCatchUpNeeded(data, chunkKey, snowActive)) return;

        long start = CATCH_UP.tryBegin();
        if (start < 0L) {
            // Over this tick's budget (mass load: login/teleport): caught up first thing next tick
            CATCH_UP.defer(chunkKey);
            return;
        }
        try {
            catchUpChunkDirect(level, chunk, data, snowActive, targetEpoch);
        } finally {
            CATCH_UP.end(start);
        }
    }

    /**
     * Season on with realistic ice: a chunk whose ice was never settled, was woken by a neighbour's
     * front, or lags the climate by a real step settles its lakes on send ({@link SnowRules#iceCatchUpOnSend});
     * small drift is left to live visits. Season-off retreat is left to live visits (and the thaw
     * catch-up), since the field rule for retreat moves one stage per visit.
     */
    private static boolean iceCatchUpNeeded(NaughtyListSavedData data, long chunkKey, boolean snowActive) {
        if (!snowActive || !ModConfig.get().realisticIcePhysics) return false;
        return SnowRules.iceCatchUpOnSend(data.getChunkIceEpoch(chunkKey), ColdClimate.iceEpoch(data.getColdBands()));
    }

    /** Brings one chunk straight to where the world is: grow up to the target, settle down to it, or thaw. */
    private static void catchUpChunkDirect(ServerLevel level, LevelChunk chunk, NaughtyListSavedData data,
                                           boolean snowActive, int targetEpoch) {
        long chunkKey = chunk.getPos().toLong();
        float worldDepth = data.getWorldSnowDepth();
        loadDriftOffsets(data.getDriftWind());
        boolean iceCatchUp = iceCatchUpNeeded(data, chunkKey, snowActive);
        int lightCutoff = SnowRules.lightCutoff(data.getWinterPhase(), worldDepth);
        // Order is pinned so catch-up sees the same inputs a live visit would:
        // (1) freeze only (no thickening yet), (2) snow, which can now lie on the new ice,
        // (3) full settle, re-reading the snow on top, so thickening is insulated like on live visits.
        // The ice cells and their inputs are gathered once; step (3) re-reads only the snow on top.
        ChunkIceGrid ice = null;
        IceField.Stage[] preThinGrid = null;
        if (iceCatchUp) {
            ice = collectChunkIce(level, chunk, data, lightCutoff);
            if (ice != null) {
                preThinGrid = ice.grid.clone();
                settleChunkIce(level, chunk, data, ice, IceField.Stage.THIN);
            }
        }
        int chunkEpoch = data.getChunkSnowEpoch(chunkKey);
        if (chunkEpoch != targetEpoch) {
            if (snowActive && chunkEpoch < targetEpoch) {
                if (SnowRules.isOldSnowRevision(chunkEpoch)) {
                    // Snow laid by an older revision (noise blanket): settle columns above the field down
                    // to it first, then grow, so the one-time re-evaluation leaves no seams
                    applyChunkThawDirect(level, chunk, worldDepth, false, targetEpoch, data);
                }
                applyChunkSnowDirect(level, chunk, worldDepth, targetEpoch, data);
            } else {
                applyChunkThawDirect(level, chunk, worldDepth, !snowActive, targetEpoch, data);
            }
        } else if (snowActive && worldDepth > 0.015f && ice != null && preThinGrid != null) {
            // Chunk already caught up its snow previously, but new ice cells just froze (e.g. algae holes healing)
            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();
            boolean[][] precipGrid = sampleChunkPrecipGrid(level, chunk, minX, minZ);
            if (precipGrid != null) {
                for (int i = 0; i < 256; i++) {
                    if (preThinGrid[i] == IceField.Stage.WATER && ice.grid[i] != IceField.Stage.WATER) {
                        int lx = i & 15;
                        int lz = i >> 4;
                        if (precipGrid[lx >> 2][lz >> 2]) {
                            applyColumnSnow(level, chunk, minX + lx, minZ + lz, lx, lz, worldDepth, lightCutoff, true);
                        }
                    }
                }
            }
        }
        if (iceCatchUp) {
            boolean pending = false;
            if (ice != null) {
                ice.refreshSnow(chunk);
                pending = settleChunkIce(level, chunk, data, ice, IceField.Stage.LAKE);
            }
            data.setChunkIceEpoch(chunkKey, SnowRules.iceEpochAfterCycle(true, data.getChunkIceEpoch(chunkKey),
                    ColdClimate.iceEpoch(data.getColdBands()), pending, false));
        }
    }

    /** Direct settle (season on, depth fell) or full thaw of warm biomes (season off) for one chunk. */
    private static void applyChunkThawDirect(ServerLevel level, LevelChunk chunk, float worldDepth,
                                             boolean fullThaw, int targetEpoch, NaughtyListSavedData data) {
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        boolean[][] precipGrid = sampleChunkPrecipGrid(level, chunk, minX, minZ);
        // Season off: one retreat step per column (shore first); live visits finish the rest
        boolean retreatIce = fullThaw && ModConfig.get().realisticIcePhysics;
        float[] bands = data.getColdBands();
        visitIceSeen = false;
        if (precipGrid != null) {
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    if (precipGrid[lx >> 2][lz >> 2]) {
                        applyColumnThawOrSettle(level, chunk, minX + lx, minZ + lz, lx, lz, worldDepth, fullThaw, true);
                    }
                }
            }
        }
        if (retreatIce) {
            // Every cell's retreat step is decided from the chunk as it stands, then all are written,
            // so one cell opening up can't let the next one in scan order retreat too (no streaks)
            BlockPos[] cellPos = new BlockPos[256];
            IceField.Stage[] next = new IceField.Stage[256];
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    int i = lz * 16 + lx;
                    BlockPos icePos = columnIceCell(level, chunk, minX + lx, minZ + lz, lx, lz, true);
                    if (icePos == null) continue;
                    IceField.Stage cur = fieldStage(chunk.getBlockState(icePos), true);
                    IceField.Stage n = retreatStep(level, chunk, bands, icePos, cur);
                    if (n != cur) {
                        cellPos[i] = icePos;
                        next[i] = n;
                    }
                }
            }
            for (int i = 0; i < 256; i++) {
                if (cellPos[i] != null) {
                    writeIceStage(level, chunk, data, cellPos[i], next[i]);
                }
            }
        }
        if (retreatIce && visitIceSeen && data.getChunkIceEpoch(chunk.getPos().toLong()) == 0) {
            // Engine ice is still here: mark the chunk so live visits keep retreating it after the snow is gone
            data.setChunkIceEpoch(chunk.getPos().toLong(), 1);
        }
        data.setChunkSnowEpoch(chunk.getPos(), targetEpoch);
    }

    /** Catches up chunks that were sent after the pre-send budget ran out, within this tick's budget. */
    private static void drainOverflow(ServerLevel level, NaughtyListSavedData data) {
        if (CATCH_UP.deferredCount() == 0) return;
        boolean snowActive = ChristmasSeason.isSnowAndIceActive();
        int targetEpoch = snowActive ? data.getTargetSnowEpoch() : 0;
        ServerChunkCache chunkSource = level.getChunkSource();
        while (CATCH_UP.deferredCount() > 0) {
            long start = CATCH_UP.tryBegin();
            if (start < 0L) break;
            long key = CATCH_UP.pollDeferred();
            try {
                LevelChunk chunk = chunkSource.getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
                if (chunk != null) {
                    catchUpChunkDirect(level, chunk, data, snowActive, targetEpoch);
                }
            } finally {
                CATCH_UP.end(start);
            }
        }
    }

    /** Fast single-chunk direct catch-up (strictly avoids touching unloaded neighbor chunks). */
    private static void applyChunkSnowDirect(ServerLevel level, LevelChunk chunk,
                                             float worldDepth, int targetEpoch, NaughtyListSavedData data) {
        if (worldDepth <= 0.015f) {
            data.setChunkSnowEpoch(chunk.getPos(), targetEpoch);
            return;
        }

        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        boolean[][] precipGrid = sampleChunkPrecipGrid(level, chunk, minX, minZ);
        if (precipGrid == null) {
            // Entire chunk is a dry biome (Desert, Savanna, Badlands) -> skip all 256 columns!
            data.setChunkSnowEpoch(chunk.getPos(), targetEpoch);
            return;
        }

        int lightCutoff = SnowRules.lightCutoff(data.getWinterPhase(), worldDepth);

        applyChunkColumnsDirect(level, chunk, minX, minZ, precipGrid, worldDepth, lightCutoff);
        data.setChunkSnowEpoch(chunk.getPos(), targetEpoch);
    }

    private static void applyChunkColumnsDirect(ServerLevel level, LevelChunk chunk, int minX, int minZ,
                                                boolean[][] precipGrid, float worldDepth, int lightCutoff) {
        for (int lz = 0; lz < 16; lz++) {
            int qz = lz >> 2;
            for (int lx = 0; lx < 16; lx++) {
                if (!precipGrid[lx >> 2][qz]) continue;
                applyColumnSnow(level, chunk, minX + lx, minZ + lz, lx, lz, worldDepth, lightCutoff, true);
            }
        }
    }

    /** One chunk's ice-field cells and their inputs, gathered once per catch-up. */
    private static final class ChunkIceGrid {
        final IceField.Stage[] grid = new IceField.Stage[256];
        final IceField.Stage[] cellMax = new IceField.Stage[256];
        final BlockPos[] cellPos = new BlockPos[256];
        final float[] cold = new float[256];
        final int[] depth = new int[256];
        final boolean[] flowing = new boolean[256];
        final boolean[] shore = new boolean[256];
        final int[] snow = new int[256];

        /** Snow on top is the one input the snow catch-up between the two passes can change. */
        void refreshSnow(LevelChunk chunk) {
            for (int i = 0; i < 256; i++) {
                if (cellPos[i] != null) {
                    snow[i] = SnowIcePhysics.getSnowLayers(chunk.getBlockState(cellPos[i].above()));
                }
            }
        }
    }

    /**
     * Fresh-chunk ice catch-up, gathering step: builds the chunk's 16x16 surface-water grid. Cells that
     * are not field water/ice (land, vanilla ice, cracked thin ice, flowing water) sit in the grid as inert
     * water; field cells in dry biomes or at or above the light cutoff never freeze; lit cells where vanilla
     * ice would melt stop at Thin Ice. Land and ice around a cell, in this or a loaded neighbour chunk,
     * reach the grid as {@code shore}. Cells are found exactly as live visits find them
     * ({@link #columnIceCell}, including water under tree canopies) with the same snow-on-top input.
     * Returns null if the chunk has no field cell that could freeze (nothing to settle).
     */
    private static ChunkIceGrid collectChunkIce(ServerLevel level, LevelChunk chunk, NaughtyListSavedData data,
                                                int lightCutoff) {
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        boolean[][] precipGrid = sampleChunkPrecipGrid(level, chunk, minX, minZ);
        if (precipGrid == null) return null; // dry chunk: nothing freezes in season
        float[] bands = data.getColdBands();
        ChunkIceGrid g = new ChunkIceGrid();
        boolean any = false;
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int i = lz * 16 + lx;
                g.grid[i] = IceField.Stage.WATER;
                g.cellMax[i] = IceField.Stage.LAKE;
                g.cold[i] = NO_FREEZE;
                g.depth[i] = 1;
                BlockPos icePos = columnIceCell(level, chunk, minX + lx, minZ + lz, lx, lz, false);
                if (icePos == null) continue;
                BlockState st = chunk.getBlockState(icePos);
                g.grid[i] = fieldStage(st, false);
                g.cellPos[i] = icePos;
                if (!precipGrid[lx >> 2][lz >> 2]) continue; // dry biome: never freezes
                int light = level.getBrightness(LightLayer.BLOCK, icePos);
                if (light >= lightCutoff || HeatMelt.preventsIce(level, icePos)) continue; // lit or warmed: never freezes
                any = true;
                g.cellMax[i] = IceField.maxStageForLight(light, lakeIceLightBlock(level, icePos));
                g.depth[i] = waterDepth(chunk, icePos);
                g.flowing[i] = isFlowing(level, icePos, st);
                g.cold[i] = localColdAt(level, bands, icePos);
                g.shore[i] = countLoadedShoreOrIceNeighbors(level, icePos) >= 1;
                g.snow[i] = SnowIcePhysics.getSnowLayers(chunk.getBlockState(icePos.above()));
            }
        }
        return any ? g : null;
    }

    /**
     * Fresh-chunk ice catch-up, settle step: repeats the live field rule until it settles
     * ({@link IceField#settleGrid}), with every cell capped at {@code maxStage} (THIN for the freeze-only
     * pass before snow catch-up) and its own light cap, then writes the changed blocks. Returns true if
     * some cell could still advance afterwards (the chunk must not be stamped done).
     */
    private static boolean settleChunkIce(ServerLevel level, LevelChunk chunk, NaughtyListSavedData data,
                                          ChunkIceGrid g, IceField.Stage maxStage) {
        IceField.Stage[] before = g.grid.clone();
        IceField.Stage[] caps = new IceField.Stage[256];
        for (int i = 0; i < 256; i++) {
            caps[i] = IceField.cap(g.cellMax[i], maxStage);
        }
        IceField.settleGrid(g.grid, g.cold, g.depth, g.flowing, g.shore, g.snow, caps, 16, 16);
        for (int i = 0; i < 256; i++) {
            if (g.cellPos[i] != null && g.grid[i] != before[i]) {
                writeIceStage(level, chunk, data, g.cellPos[i], g.grid[i]);
            }
        }
        return IceField.anyCanAdvance(g.grid, g.cold, g.depth, g.flowing, g.shore, g.snow, g.cellMax, 16, 16);
    }

    /** Light the Lake Ice block would block at {@code pos} (vanilla's melt rule subtracts it). */
    private static int lakeIceLightBlock(ServerLevel level, BlockPos pos) {
        return ModBlocks.LAKE_ICE.get().defaultBlockState().getLightBlock(level, pos);
    }

    // ==================== WORLD-WIDE SNOW SCHEDULER ====================

    /** Advances the simulated cold bands and drift wind one tick; persists every 100 ticks. */
    private static void advanceClimate(ServerLevel level, NaughtyListSavedData data,
                                       WinterWeatherPhase phase, boolean seasonOn) {
        long gameTime = level.getGameTime();
        ColdClimate.advanceBands(data.getColdBands(),
                ColdClimate.refTempC(phase, seasonOn, level.getDayTime()), seasonOn, ColdClimate.TICK_HOURS);
        float wind = phase.targetWind(data.getPhaseProgress());
        ColdClimate.blendDriftWind(data.getDriftWind(),
                ChristmasSeason.windDirX(gameTime, wind), ChristmasSeason.windDirZ(gameTime, wind),
                wind, seasonOn && phase.isSnowing());
        if (gameTime % 100L == 0L) {
            data.setDirty();
        }
    }

    /**
     * Ticked once per server tick on the Overworld by {@link ChristmasSeasonManager}.
     * Advances global {@code worldSnowDepth}, then visits in-view chunks in shuffled order, 16 scattered
     * columns per visit, sized so every in-view column is visited about once per
     * {@link SnowRules#CYCLE_TICKS} ticks. One global {@link SnowMode} decides whether visits add
     * snow, settle it, thaw it, or do nothing.
     */
    public static void tickOverworldSnow(ServerLevel level, NaughtyListSavedData data, WinterWeatherPhase phase) {
        ensureLevel(level);
        CATCH_UP.resetTick();
        drainOverflow(level, data);

        boolean snowActive = ChristmasSeason.isSnowAndIceActive();
        advanceClimate(level, data, phase, snowActive);
        loadDriftOffsets(data.getDriftWind());
        float prevDepth = data.getWorldSnowDepth();
        advanceWorldSnowDepth(level, data, phase, snowActive);
        float worldDepth = data.getWorldSnowDepth();
        boolean settleLatch = settleLatchTicks > 0;
        boolean growLatch = growLatchTicks > 0;
        SnowMode mode = SnowMode.resolve(snowActive, phase, prevDepth, worldDepth, settleLatch, growLatch);
        boolean latch = (mode == SnowMode.SETTLE && settleLatch) || (mode == SnowMode.GROW && growLatch);
        fastSettle = mode == SnowMode.SETTLE && settleLatch;
        if (settleLatchTicks > 0) settleLatchTicks--;
        if (growLatchTicks > 0) growLatchTicks--;

        int targetEpoch = snowActive ? data.getTargetSnowEpoch() : 0;
        boolean iceOn = ModConfig.get().realisticIcePhysics;
        float[] bands = data.getColdBands();
        int targetIceEpoch = ColdClimate.iceEpoch(bands);
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;

        // 1. Discovery: feed every loaded chunk within any player's circular render distance into the ring
        int viewRadius = Math.max(4, Math.min(24, level.getServer().getPlayerList().getViewDistance() + 1));
        int[][] offsets = getCircularOffsets(viewRadius);
        ServerChunkCache chunkSource = level.getChunkSource();

        int[] playerXs = new int[players.size()];
        int[] playerZs = new int[players.size()];
        int playerCount = 0;
        for (ServerPlayer player : players) {
            if (player.isSpectator()) continue;
            ChunkPos center = player.chunkPosition();
            playerXs[playerCount] = center.x;
            playerZs[playerCount] = center.z;
            playerCount++;
            for (int i = 0; i < DISCOVERY_CHECKS_PER_PLAYER && offsets.length > 0; i++) {
                int idx = (discoveryCursor + i) % offsets.length;
                LevelChunk loaded = chunkSource.getChunkNow(center.x + offsets[idx][0], center.z + offsets[idx][1]);
                if (loaded != null) {
                    RING.add(loaded.getPos().toLong(), targetEpoch, targetIceEpoch, RING_RNG);
                }
            }
        }
        if (offsets.length > 0) {
            discoveryCursor = (discoveryCursor + DISCOVERY_CHECKS_PER_PLAYER) % offsets.length;
        }
        if (playerCount == 0 || RING.size() == 0) return;
        if (playerCount < playerXs.length) {
            playerXs = java.util.Arrays.copyOf(playerXs, playerCount);
            playerZs = java.util.Arrays.copyOf(playerZs, playerCount);
        }

        if (mode == SnowMode.IDLE && !iceOn) {
            // Nothing to write, but keep dropping chunks that unloaded or left every view so the ring stays small
            int checks = Math.min(IDLE_PRUNE_CHECKS, RING.size());
            for (int i = 0; i < checks && RING.size() > 0; i++) {
                SnowChunkRing.Entry entry = RING.next();
                int cx = ChunkPos.getX(entry.key);
                int cz = ChunkPos.getZ(entry.key);
                if (chunkSource.getChunkNow(cx, cz) == null
                        || !SnowChunkRing.inAnyView(cx, cz, playerXs, playerZs, viewRadius)) {
                    RING.removeLast();
                }
            }
            return;
        }
        // IDLE with realistic ice: no snow work, but chunks whose ice is behind are still visited (the
        // visit loop prunes what it touches; a separate prune pass would skew which entries get visits)

        // 2. Visit chunks in shuffled order, a batch of scattered columns each
        int visits = (int) Math.ceil(SnowRules.columnsPerTick(RING.size()) / (double) SnowRules.COLUMNS_PER_VISIT);
        int lightCutoff = SnowRules.lightCutoff(phase, worldDepth);

        for (int v = 0; v < visits && RING.size() > 0; v++) {
            SnowChunkRing.Entry entry = RING.next();
            int cx = ChunkPos.getX(entry.key);
            int cz = ChunkPos.getZ(entry.key);
            LevelChunk chunk = chunkSource.getChunkNow(cx, cz);
            if (chunk == null || !SnowChunkRing.inAnyView(cx, cz, playerXs, playerZs, viewRadius)) {
                RING.removeLast();
                continue;
            }

            int chunkEpoch = data.getChunkSnowEpoch(entry.key);
            boolean snowWork = mode != SnowMode.IDLE && !SnowRules.skipVisit(mode, chunkEpoch, targetEpoch, latch);
            boolean iceWork = iceOn && ColdClimate.needsIceWork(snowActive, data.getChunkIceEpoch(entry.key), targetIceEpoch);
            if (!snowWork && !iceWork) continue;
            // Every visit steps the ice field when realistic ice is on; snow work only when the snow mode asks
            boolean doIce = iceOn;
            if (!snowWork) entry.snowSkipped = true;

            int minX = chunk.getPos().getMinBlockX();
            int minZ = chunk.getPos().getMinBlockZ();
            // In season the precipitation grid also gates freezing (dry biomes never freeze)
            boolean needGrid = snowWork || snowActive;
            boolean[][] precipGrid = needGrid ? sampleChunkPrecipGrid(level, chunk, minX, minZ) : null;
            visitIcePending = false;
            visitIceSeen = false;
            if (SnowRules.skipDryChunk(needGrid && precipGrid == null, snowActive, doIce)) {
                entry.cursor = 256; // dry chunk (desert, savanna, badlands): nothing to do this cycle
            } else {
                boolean grow = snowWork && mode == SnowMode.GROW && precipGrid != null;
                long sampled0 = 0L, sampled1 = 0L, sampled2 = 0L, sampled3 = 0L;
                for (int s = 0; s < SnowRules.COLUMNS_PER_VISIT && entry.cursor < 256; s++) {
                    int col = SnowChunkRing.columnIndex(entry.key, entry.cursor++);
                    int lx = col & 15;
                    int lz = col >> 4;
                    boolean wet = precipGrid != null && precipGrid[lx >> 2][lz >> 2];
                    if (snowWork && wet) {
                        if (mode == SnowMode.GROW) {
                            applyColumnSnow(level, chunk, minX + lx, minZ + lz, lx, lz, worldDepth, lightCutoff, false);
                            long bit = 1L << (col & 63);
                            switch (col >> 6) {
                                case 0 -> sampled0 |= bit;
                                case 1 -> sampled1 |= bit;
                                case 2 -> sampled2 |= bit;
                                default -> sampled3 |= bit;
                            }
                        } else {
                            applyColumnThawOrSettle(level, chunk, minX + lx, minZ + lz, lx, lz, worldDepth,
                                    mode == SnowMode.THAW, false);
                        }
                    }
                    if (doIce) {
                        applyColumnIce(level, chunk, data, minX + lx, minZ + lz, lx, lz, lightCutoff, snowActive,
                                snowActive && !wet, bands);
                    }
                }
                if (grow) {
                    raiseColumnsBehindNeighbours(level, chunk, minX, minZ, precipGrid, worldDepth, lightCutoff,
                            new long[]{sampled0, sampled1, sampled2, sampled3});
                }
            }
            if (visitIcePending) entry.icePending = true;
            if (visitIceSeen) entry.iceSeen = true;

            if (entry.cursor >= 256) {
                // One full 256-column cycle done for this chunk. Snow is stamped only if every step did snow work.
                if (!entry.snowSkipped) {
                    data.setChunkSnowEpoch(entry.key,
                            SnowRules.epochAfterCycle(mode, latch, chunkEpoch, entry.startEpoch, targetEpoch));
                }
                if (doIce) {
                    data.setChunkIceEpoch(entry.key, SnowRules.iceEpochAfterCycle(snowActive,
                            data.getChunkIceEpoch(entry.key), entry.iceStartEpoch, entry.icePending, entry.iceSeen));
                }
                entry.cursor = 0;
                entry.startEpoch = targetEpoch;
                entry.iceStartEpoch = targetIceEpoch;
                entry.snowSkipped = false;
                entry.icePending = false;
                entry.iceSeen = false;
            }
        }
    }

    private static void advanceWorldSnowDepth(ServerLevel level, NaughtyListSavedData data,
                                              WinterWeatherPhase phase, boolean snowActive) {
        float cur = data.getWorldSnowDepth();
        if (!snowActive) {
            if (cur > 0.0f) {
                data.setWorldSnowDepth(Math.max(0.0f, cur - 0.00075f));
            }
            return;
        }

        switch (phase) {
            case LIGHT_SNOW -> {
                if (cur < 1.20f) {
                    data.setWorldSnowDepth(Math.min(1.20f, cur + 0.00036f));
                }
            }
            case HEAVY_SNOW -> {
                if (cur < 2.30f) {
                    data.setWorldSnowDepth(Math.min(2.30f, cur + 0.00058f));
                }
            }
            case BLIZZARD -> {
                if (cur < 4.00f) {
                    data.setWorldSnowDepth(Math.min(4.00f, cur + 0.00095f));
                }
            }
            case BLIZZARD_EASING -> {
                if (cur < 4.00f) {
                    data.setWorldSnowDepth(Math.min(4.00f, cur + 0.00018f));
                }
            }
            case AFTER_BLIZZARD_CALM -> {
                // Crisp peaceful stillness: drifts stay untouched!
            }
            case CLEAR -> {
                // On sunny days, deep post-blizzard drifts gently settle back down toward a cozy winter blanket (1.10)
                if (level.isDay() && cur > 1.10f) {
                    data.setWorldSnowDepth(Math.max(1.10f, cur - 0.00012f));
                }
            }
        }
    }

    /**
     * Applies snow accumulation to a single sky-exposed column, plus wind-driven under-canopy snow on
     * the forest floor when overhead blocks are strictly tree foliage. Ice is stepped separately
     * ({@link #applyColumnIce}). Returns true if at least one block state was modified.
     */
    private static boolean applyColumnSnow(ServerLevel level, LevelChunk chunk,
                                           int worldX, int worldZ, int lx, int lz,
                                           float worldDepth, int lightCutoff, boolean directJump) {
        int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz) + 1;
        BlockPos top = new BlockPos(worldX, topY, worldZ);
        if (!level.canSeeSky(top)) return false;

        boolean modified = false;

        // Check whether this column sits over a tree canopy (leaves at or directly below top snow)
        BlockPos belowTopPos = top.below();
        BlockState belowTopState = chunk.getBlockState(belowTopPos);
        boolean isTreeColumn = belowTopState.is(BlockTags.LEAVES)
                || (SnowIcePhysics.getSnowLayers(belowTopState) > 0
                && chunk.getBlockState(belowTopPos.below()).is(BlockTags.LEAVES));

        // 1. Primary surface (open ground, rooftop, lake ice, or upper tree crown)
        // Light warmth protection & incomplete-snow / fence step-back
        ColumnTarget surface = resolveSnowTarget(level, chunk, top, belowTopPos, belowTopState, lightCutoff);
        if (surface != null) {
            int target = surfaceTargetLayers(level, chunk, worldX, worldZ, topY, worldDepth, surface);
            if (target > 0 && applySnowAtPos(level, surface.pos, surface.state, surface.belowLayers, target, lightCutoff, directJump)) {
                modified = true;
            }
        }

        // 2. Wind-driven under-tree forest floor snow (scans down through canopy; strictly stops at house roofs/caves!)
        if (isTreeColumn && worldDepth >= 0.18f) {
            if (applyUnderTreeColumnSnow(level, chunk, worldX, worldZ, topY - 1, worldDepth, lightCutoff, directJump)) {
                modified = true;
            }
        }
        return modified;
    }

    /** Field target of a column's primary surface snow (leaves keep the canopy cap; walls/doors bank). */
    private static int surfaceTargetLayers(ServerLevel level, LevelChunk chunk, int worldX, int worldZ, int topY,
                                           float worldDepth, ColumnTarget surface) {
        boolean onLeaves = surface.belowState.is(BlockTags.LEAVES);
        boolean banked = !onLeaves && worldDepth >= 1.65f && isBankedAgainstLoadedStructure(level, surface.pos);
        return fieldTargetLayers(level, chunk, worldX, worldZ, topY - 1, worldDepth, banked, onLeaves);
    }

    /**
     * Speckle fallback on a GROW visit: after the sampled columns, every other precipitation column of the
     * chunk that is at least one layer below its target and has a 4-neighbour already at or above that target
     * is raised by the usual one-layer rule ({@link SnowRules#raiseTowardNeighbour}). Decisions read a snapshot
     * of the chunk's surface layers taken before any write, so a raise never spreads within the pass;
     * neighbours across the chunk edge are read from loaded chunks only. Only columns behind a higher
     * neighbour (a necessary condition) pay for a target computation.
     */
    private static void raiseColumnsBehindNeighbours(ServerLevel level, LevelChunk chunk, int minX, int minZ,
                                                     boolean[][] precipGrid, float worldDepth, int lightCutoff,
                                                     long[] sampled) {
        int[] layers = new int[256];
        for (int i = 0; i < 256; i++) {
            layers[i] = surfaceSnowLayers(chunk, minX + (i & 15), minZ + (i >> 4), i & 15, i >> 4);
        }
        ServerChunkCache cache = level.getChunkSource();
        LevelChunk west = cache.getChunkNow(chunk.getPos().x - 1, chunk.getPos().z);
        LevelChunk east = cache.getChunkNow(chunk.getPos().x + 1, chunk.getPos().z);
        LevelChunk north = cache.getChunkNow(chunk.getPos().x, chunk.getPos().z - 1);
        LevelChunk south = cache.getChunkNow(chunk.getPos().x, chunk.getPos().z + 1);
        for (int i = 0; i < 256; i++) {
            if ((sampled[i >> 6] & (1L << (i & 63))) != 0L) continue; // already stepped this visit
            int lx = i & 15;
            int lz = i >> 4;
            if (!precipGrid[lx >> 2][lz >> 2]) continue;
            int cur = layers[i];
            int maxN = -1;
            maxN = Math.max(maxN, lx > 0 ? layers[i - 1] : edgeLayers(west, minX - 1, minZ + lz, 15, lz));
            maxN = Math.max(maxN, lx < 15 ? layers[i + 1] : edgeLayers(east, minX + 16, minZ + lz, 0, lz));
            maxN = Math.max(maxN, lz > 0 ? layers[i - 16] : edgeLayers(north, minX + lx, minZ - 1, lx, 15));
            maxN = Math.max(maxN, lz < 15 ? layers[i + 16] : edgeLayers(south, minX + lx, minZ + 16, lx, 0));
            if (maxN <= cur) continue; // no neighbour higher than this column: it can't be behind one
            int worldX = minX + lx;
            int worldZ = minZ + lz;
            int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz) + 1;
            BlockPos top = new BlockPos(worldX, topY, worldZ);
            if (!level.canSeeSky(top)) continue;
            BlockPos belowTopPos = top.below();
            ColumnTarget surface = resolveSnowTarget(level, chunk, top, belowTopPos, chunk.getBlockState(belowTopPos), lightCutoff);
            if (surface == null) continue;
            int target = surfaceTargetLayers(level, chunk, worldX, worldZ, topY, worldDepth, surface);
            if (!SnowRules.raiseTowardNeighbour(cur, target, maxN)) continue;
            applySnowAtPos(level, surface.pos, surface.state, surface.belowLayers, target, lightCutoff, false);
        }
    }

    /** Surface snow layers of a column in a loaded neighbour chunk, or -1 if that chunk isn't loaded. */
    private static int edgeLayers(LevelChunk c, int worldX, int worldZ, int lx, int lz) {
        return c == null ? -1 : surfaceSnowLayers(c, worldX, worldZ, lx, lz);
    }

    /**
     * Total surface snow layers of a column (0..15): the snow at or just under the first block above the
     * MOTION_BLOCKING height, plus 8 when it lies on a full 8-layer base, or its upper drift when it is one.
     */
    private static int surfaceSnowLayers(LevelChunk c, int worldX, int worldZ, int lx, int lz) {
        BlockPos.MutableBlockPos p = GROUND_PROBE;
        int y = c.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz) + 1;
        int l = SnowIcePhysics.getSnowLayers(c.getBlockState(p.set(worldX, y, worldZ)));
        if (l == 0) {
            y--;
            l = SnowIcePhysics.getSnowLayers(c.getBlockState(p.set(worldX, y, worldZ)));
            if (l == 0) return 0;
        }
        if (SnowIcePhysics.getSnowLayers(c.getBlockState(p.set(worldX, y - 1, worldZ))) == 8) return 8 + l;
        if (l == 8) return 8 + SnowIcePhysics.getSnowLayers(c.getBlockState(p.set(worldX, y + 1, worldZ)));
        return l;
    }

    private static boolean applyUnderTreeColumnSnow(ServerLevel level, LevelChunk chunk,
                                                    int worldX, int worldZ, int canopyStartY,
                                                    float worldDepth, int lightCutoff, boolean directJump) {
        BlockPos groundPos = findUnderTreeFloor(chunk, worldX, worldZ, canopyStartY, level.getMinBuildHeight());
        if (groundPos == null) return false;

        BlockPos underGroundPos = groundPos.below();
        BlockState underGroundState = chunk.getBlockState(underGroundPos);

        ColumnTarget underTree = resolveSnowTarget(level, chunk, groundPos, underGroundPos, underGroundState, lightCutoff);
        if (underTree == null) return false;

        boolean banked = worldDepth >= 1.85f && isBankedAgainstLoadedStructure(level, underTree.pos);
        int target = computeUnderTreeTargetLayers(worldX, worldZ, worldDepth, banked);
        if (target <= 0) return false;
        return applySnowAtPos(level, underTree.pos, underTree.state, underTree.belowLayers, target, lightCutoff, directJump);
    }

    private record ColumnTarget(BlockPos pos, BlockState state, BlockState belowState, int belowLayers) {}

    private static ColumnTarget resolveSnowTarget(ServerLevel level, LevelChunk chunk,
                                                  BlockPos top, BlockPos belowPos, BlockState belowState,
                                                  int lightCutoff) {
        if (level.getBrightness(LightLayer.BLOCK, top) >= lightCutoff || HeatMelt.preventsSnow(level, top)) return null;

        BlockState hereState = chunk.getBlockState(top);
        int hereLayers = SnowIcePhysics.getSnowLayers(hereState);
        int belowLayers = SnowIcePhysics.getSnowLayers(belowState);

        // Step down onto incomplete snow layers (2..7) or fences so they thicken/snowlog cleanly
        if (hereLayers == 0 && ((belowLayers > 0 && belowLayers < 8)
                || (hereState.isAir() && SnowloggedBlock.canSnowlog(belowState)))) {
            top = belowPos;
            hereState = belowState;
            belowPos = top.below();
            belowState = chunk.getBlockState(belowPos);
            belowLayers = SnowIcePhysics.getSnowLayers(belowState);
            if (level.getBrightness(LightLayer.BLOCK, top) >= lightCutoff || HeatMelt.preventsSnow(level, top)) return null;
        }
        if (isAnyIce(belowState) && (!com.christmassurvival.config.ModConfig.get().snowOnLakeIce
                || com.christmassurvival.sports.RinkZoneTracker.isProtectedRinkIce(level, top))) {
            return null;
        }
        return new ColumnTarget(top, hereState, belowState, belowLayers);
    }

    // ==================== ICE FIELD (loaded-only, no dice) ====================

    /** localCold for cells that must never freeze (lit water, non-field cells in the catch-up grid). */
    private static final float NO_FREEZE = -1f;

    /**
     * The one ice-field cell of a column, or null: the sky-exposed surface block (looking through snow
     * on top) if it is field water/ice, else the forest floor under a tree canopy. A column whose
     * surface is leaves can't also have a field surface, so there is at most one cell per column.
     * Live visits and the catch-up grid both use this, so they see the same cells.
     */
    private static BlockPos columnIceCell(ServerLevel level, LevelChunk chunk, int worldX, int worldZ, int lx, int lz,
                                          boolean retreat) {
        int surfY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz);
        BlockPos surf = new BlockPos(worldX, surfY, worldZ);
        if (!level.canSeeSky(surf.above())) return null;
        BlockPos icePos = resolveIcePos(chunk, surf);
        if (fieldStage(chunk.getBlockState(icePos), retreat) != null) return icePos;
        BlockState surfState = chunk.getBlockState(surf);
        boolean isTreeColumn = surfState.is(BlockTags.LEAVES)
                || (SnowIcePhysics.getSnowLayers(surfState) > 0 && chunk.getBlockState(surf.below()).is(BlockTags.LEAVES));
        if (!isTreeColumn) return null;
        BlockPos groundPos = findUnderTreeFloor(chunk, worldX, worldZ, surfY, level.getMinBuildHeight());
        if (groundPos == null) return null;
        BlockPos floorPos = resolveIcePos(chunk, groundPos.below());
        return fieldStage(chunk.getBlockState(floorPos), retreat) != null ? floorPos : null;
    }

    /**
     * Steps the ice field once for one column ({@link #columnIceCell}). Season on grows ice toward the
     * climate's stage (never in a dry biome, {@code dry}); season off retreats engine ice in naturally warm
     * biomes. Returns true if a block changed.
     */
    private static boolean applyColumnIce(ServerLevel level, LevelChunk chunk, NaughtyListSavedData data,
                                          int worldX, int worldZ, int lx, int lz,
                                          int lightCutoff, boolean seasonOn, boolean dry, float[] bands) {
        if (seasonOn && dry) return false;
        BlockPos icePos = columnIceCell(level, chunk, worldX, worldZ, lx, lz, !seasonOn);
        return icePos != null && stepIceField(level, chunk, data, icePos, lightCutoff, seasonOn, bands);
    }

    /**
     * One field step at a field cell:
     * water -> Thin Ice -> Lake Ice while the season runs; Lake Ice -> Thin Ice -> water after it ends
     * (warm biomes only, shore or open water first). Vanilla ice is never changed; cracked Thin Ice only retreats.
     */
    private static boolean stepIceField(ServerLevel level, LevelChunk chunk, NaughtyListSavedData data, BlockPos icePos,
                                        int lightCutoff, boolean seasonOn, float[] bands) {
        BlockState st = chunk.getBlockState(icePos);
        IceField.Stage cur = fieldStage(st, !seasonOn);
        if (cur == null) return false;
        IceField.Stage next;
        if (seasonOn) {
            if (cur == IceField.Stage.LAKE) return false;
            int light = level.getBrightness(LightLayer.BLOCK, icePos);
            if (light >= lightCutoff || HeatMelt.preventsIce(level, icePos)) return false; // lit or warmed water never freezes
            int depth = waterDepth(chunk, icePos);
            boolean flowing = isFlowing(level, icePos, st);
            int snowOnTop = SnowIcePhysics.getSnowLayers(chunk.getBlockState(icePos.above()));
            // Where vanilla would melt Lake Ice by light, water stops at Thin Ice (nothing melts in season)
            IceField.Stage target = IceField.cap(
                    IceField.targetStage(localColdAt(level, bands, icePos), depth, flowing, snowOnTop),
                    IceField.maxStageForLight(light, lakeIceLightBlock(level, icePos)));
            if (target.ordinal() <= cur.ordinal()) return false;
            boolean touches = countLoadedShoreOrIceNeighbors(level, icePos) >= 1;
            if (!IceField.canAdvance(cur, target, touches)) return false;
            visitIcePending = true;
            next = IceField.nextStage(cur, target, touches, true, false);
        } else {
            next = retreatStep(level, chunk, bands, icePos, cur);
        }
        if (next == cur) return false;
        writeIceStage(level, chunk, data, icePos, next);
        return true;
    }

    /**
     * Season off: the stage engine ice at {@code icePos} retreats to now (naturally warm biomes only, shore or
     * open water first), without writing it. Sets {@link #visitIceSeen} for ice that can still retreat.
     */
    private static IceField.Stage retreatStep(ServerLevel level, LevelChunk chunk, float[] bands, BlockPos icePos,
                                              IceField.Stage cur) {
        if (cur == null || cur == IceField.Stage.WATER) return cur;
        if (!isNaturallyWarmBiome(level, icePos)) return cur;
        int depth = waterDepth(chunk, icePos);
        boolean flowing = isFlowing(level, icePos, chunk.getBlockState(icePos));
        float offset = localOffsetAt(level, icePos);
        boolean retreatNow = IceField.retreatTarget(ColdClimate.localCold(bands, offset), depth, flowing);
        // Only ice that can retreat now, or will once its bands lose their cold, keeps the chunk visited
        if (SnowRules.canEventuallyRetreat(retreatNow, offset)) visitIceSeen = true;
        if (!retreatNow) return cur;
        return IceField.nextStage(cur, IceField.Stage.WATER, touchesLoadedShoreOrOpenWater(level, icePos), false, true);
    }

    /**
     * Writes a field stage. Ice opening to water takes the snow lying on it along (it would float).
     * A change on the chunk's edge wakes the chunk on that side, so a front reaching it keeps creeping.
     */
    private static void writeIceStage(ServerLevel level, LevelChunk chunk, NaughtyListSavedData data,
                                      BlockPos pos, IceField.Stage stage) {
        switch (stage) {
            case WATER -> {
                BlockPos above = pos.above();
                BlockState aboveState = chunk.getBlockState(above);
                if (SnowIcePhysics.getSnowLayers(aboveState) > 0) {
                    BlockPos upper = above.above();
                    BlockState upperState = chunk.getBlockState(upper);
                    if (SnowIcePhysics.getSnowLayers(upperState) > 0) {
                        SnowIcePhysics.setSnowLayers(level, upper, upperState, 0);
                    }
                    SnowIcePhysics.setSnowLayers(level, above, aboveState, 0);
                }
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            case THIN -> {
                trimSubmergedAlgaeBelow(level, pos, chunk.getBlockState(pos));
                level.setBlock(pos, ModBlocks.THIN_ICE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            case LAKE -> {
                trimSubmergedAlgaeBelow(level, pos, chunk.getBlockState(pos));
                level.setBlock(pos, ModBlocks.LAKE_ICE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        for (int[] off : SnowRules.edgeWakeOffsets(pos.getX() & 15, pos.getZ() & 15)) {
            int nx = cx + off[0];
            int nz = cz + off[1];
            long key = ChunkPos.asLong(nx, nz);
            // Never grow the saved map along the unexplored frontier: a never-sent chunk settles on send anyway
            if (level.getChunkSource().getChunkNow(nx, nz) != null || data.getChunkIceEpoch(key) != 0) {
                data.setChunkIceEpoch(key, SnowRules.ICE_EPOCH_WAKE);
            }
        }
    }

    /** True for submerged aquatic plants (kelp & seagrass) that fill a full water block up to the surface. */
    public static boolean isSubmergedAlgae(BlockState st) {
        Block b = st.getBlock();
        return b instanceof KelpBlock
                || b instanceof KelpPlantBlock
                || b instanceof SeagrassBlock
                || b instanceof TallSeagrassBlock;
    }

    /** True for source water or submerged algae in source water that should freeze into surface ice. */
    public static boolean isFreezableWater(BlockState st) {
        if (st.is(Blocks.WATER)) {
            return st.getFluidState().isSource();
        }
        if (!isSubmergedAlgae(st)) return false;
        net.minecraft.world.level.material.FluidState fluid = st.getFluidState();
        return fluid.isSource() && (fluid.is(net.minecraft.tags.FluidTags.WATER)
                || net.minecraft.world.level.material.Fluids.WATER.isSame(fluid.getType()));
    }

    /**
     * Returns the safe replacement state for {@code pos.below()} when {@code replaced} is frozen into ice,
     * or null if no trimming is needed. Prevents tall seagrass lower halves from turning into underwater air
     * pockets via {@link DoublePlantBlock}'s shape check, and caps kelp stems with a full-age kelp head.
     */
    @Nullable
    public static BlockState trimmedAlgaeStateBelow(BlockState replaced, BlockState below) {
        Block rep = replaced.getBlock();
        if (rep instanceof KelpBlock || rep instanceof KelpPlantBlock) {
            if (below.is(Blocks.KELP_PLANT)) {
                return Blocks.KELP.defaultBlockState().setValue(KelpBlock.AGE, KelpBlock.MAX_AGE);
            }
            if (below.getBlock() instanceof KelpPlantBlock) {
                return Blocks.WATER.defaultBlockState();
            }
        } else if (rep instanceof TallSeagrassBlock) {
            if (below.is(Blocks.TALL_SEAGRASS)) {
                return Blocks.SEAGRASS.defaultBlockState();
            }
            if (below.getBlock() instanceof TallSeagrassBlock) {
                return Blocks.WATER.defaultBlockState();
            }
        }
        return null;
    }

    /** Cleanly trims any multi-block algae stem/base directly beneath {@code pos} before placing ice at {@code pos}. */
    public static void trimSubmergedAlgaeBelow(ServerLevel level, BlockPos pos, BlockState replaced) {
        if (!isSubmergedAlgae(replaced)) return;
        BlockPos belowPos = pos.below();
        BlockState trimmed = trimmedAlgaeStateBelow(replaced, level.getBlockState(belowPos));
        if (trimmed != null) {
            level.setBlock(belowPos, trimmed, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Field stage of a block: freezable water (including surface kelp/seagrass), Thin Ice, or Lake Ice; null for anything the field leaves alone.
     * Cracked Thin Ice is left alone by growth but retreats like Thin Ice after the season ({@code retreat}).
     */
    private static IceField.Stage fieldStage(BlockState st, boolean retreat) {
        if (isFreezableWater(st)) {
            return IceField.Stage.WATER;
        }
        if (st.getBlock() instanceof ThinIceBlock) {
            return IceField.thinIceStage(st.getValue(ThinIceBlock.CRACKS), retreat);
        }
        if (st.getBlock() instanceof LakeIceBlock) {
            return IceField.Stage.LAKE;
        }
        return null;
    }

    /** Looks through up to two snow blocks (base + upper drift) lying on the surface to the block under them. */
    private static BlockPos resolveIcePos(LevelChunk chunk, BlockPos surface) {
        BlockPos pos = surface;
        for (int i = 0; i < 2 && SnowIcePhysics.getSnowLayers(chunk.getBlockState(pos)) > 0; i++) {
            pos = pos.below();
        }
        return pos;
    }

    /** The surface cell (water or engine ice, which was water) counts as 1, plus water/submerged algae below it, up to the scan cap. */
    private static int waterDepth(LevelChunk chunk, BlockPos surface) {
        int depth = 1;
        BlockPos.MutableBlockPos cursor = surface.mutable();
        while (depth < IceField.MAX_DEPTH_SCAN) {
            cursor.move(Direction.DOWN);
            BlockState below = chunk.getBlockState(cursor);
            if (!below.is(Blocks.WATER) && !isSubmergedAlgae(below)) break;
            depth++;
        }
        return depth;
    }

    /** The surface fluid is not a source, or a loaded horizontal neighbour is flowing water. */
    private static boolean isFlowing(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getFluidState().isEmpty() && !state.getFluidState().isSource()) return true;
        ServerChunkCache cache = level.getChunkSource();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos adj = pos.relative(dir);
            if ((adj.getX() >> 4) != (pos.getX() >> 4) || (adj.getZ() >> 4) != (pos.getZ() >> 4)) {
                if (cache.getChunkNow(adj.getX() >> 4, adj.getZ() >> 4) == null) continue;
            }
            net.minecraft.world.level.material.FluidState fluid = level.getFluidState(adj);
            if (fluid.is(net.minecraft.tags.FluidTags.WATER) && !fluid.isSource()) return true;
        }
        return false;
    }

    /** Band cold at this block's biome base temperature and height (not patched by the season's biome mixin). */
    private static float localColdAt(ServerLevel level, float[] bands, BlockPos pos) {
        return ColdClimate.localCold(bands, localOffsetAt(level, pos));
    }

    private static float localOffsetAt(ServerLevel level, BlockPos pos) {
        return ColdClimate.localOffsetC(level.getBiome(pos).value().getBaseTemperature(), pos.getY());
    }

    /** Any ice, engine-owned or vanilla (explicit checks, so this holds without the ice tag loaded). */
    private static boolean isAnyIce(BlockState st) {
        return st.is(BlockTags.ICE) || st.is(Blocks.ICE) || st.is(Blocks.PACKED_ICE) || st.is(Blocks.BLUE_ICE)
                || st.getBlock() instanceof ThinIceBlock || st.getBlock() instanceof LakeIceBlock;
    }

    private static boolean applySnowAtPos(ServerLevel level, BlockPos top, BlockState hereState,
                                          int belowLayers, int target, int lightCutoff, boolean directJump) {
        int hereLayers = SnowIcePhysics.getSnowLayers(hereState);

        // Case A: Air right above an 8-layer snow block -> 2nd drift block against walls/doors
        if (hereState.isAir() && belowLayers == 8) {
            int upperTarget = Math.max(0, target - 8);
            if (upperTarget <= 0) return false;
            int nextUpper = directJump ? Math.min(7, upperTarget) : SnowRules.nextLayersToward(0, Math.min(7, upperTarget));
            BlockState snow =Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, nextUpper);
            if (snow.canSurvive(level, top)) {
                level.setBlock(top, snow, Block.UPDATE_CLIENTS);
                return true;
            }
            return false;
        }

        // Case B: Existing upper drift layer on top of an 8-layer base snow block
        if (hereLayers > 0 && belowLayers == 8) {
            int upperTarget = Math.max(0, Math.min(7, target - 8));
            if (hereLayers < upperTarget) {
                int next = directJump ? upperTarget : SnowRules.nextLayersToward(hereLayers, upperTarget);
                return SnowIcePhysics.setSnowLayers(level, top, hereState, next);
            }
            return false;
        }

        // Case C: Base surface snow or snowloggable grass/flower/fern/bush/sapling/fence
        int baseTarget = Math.min(8, target);
        if (hereLayers == 0) {
            if (SnowIcePhysics.placeOrStackSnow(level, top, baseTarget, true, false)) {
                int firstLayers = directJump ? baseTarget : SnowRules.nextLayersToward(0, baseTarget);
                if (firstLayers > 1) {
                    BlockState placed = level.getBlockState(top);
                    SnowIcePhysics.setSnowLayers(level, top, placed, firstLayers);
                }
                if (directJump && target > 8 && baseTarget == 8) {
                    BlockPos above = top.above();
                    if (com.christmassurvival.block.GarlandLightNodeBlock.isOpen(level.getBlockState(above)) && level.canSeeSky(above)
                            && level.getBrightness(LightLayer.BLOCK, above) < lightCutoff && !HeatMelt.preventsSnow(level, above)) {
                        int upper = Math.min(7, target - 8);
                        level.setBlock(above, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, upper), Block.UPDATE_CLIENTS);
                    }
                }
                return true;
            }
            return false;
        }

        if (hereLayers < baseTarget) {
            int next = directJump ? baseTarget : SnowRules.nextLayersToward(hereLayers, baseTarget);
            return SnowIcePhysics.setSnowLayers(level, top, hereState, next);
        }

        if (hereLayers == 8 && target > 8) {
            BlockPos above = top.above();
            if (com.christmassurvival.block.GarlandLightNodeBlock.isOpen(level.getBlockState(above)) && level.canSeeSky(above)
                    && level.getBrightness(LightLayer.BLOCK, above) < lightCutoff && !HeatMelt.preventsSnow(level, above)) {
                int nextUpper = directJump ? Math.min(7, target - 8) : SnowRules.nextLayersToward(0, Math.min(7, target - 8));
                level.setBlock(above, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, nextUpper), Block.UPDATE_CLIENTS);
                return true;
            }
        }
        return false;
    }

    /** Gently settles deep post-blizzard drifts on sunny days OR fully thaws warm biomes (both canopy & under-tree floor) when season is OFF. */
    private static boolean applyColumnThawOrSettle(ServerLevel level, LevelChunk chunk,
                                                   int worldX, int worldZ, int lx, int lz,
                                                   float worldDepth, boolean fullThaw, boolean direct) {
        if (!direct) {
            return thawOrSettleColumnOnce(level, chunk, worldX, worldZ, lx, lz, worldDepth, fullThaw, false);
        }
        // Direct catch-up: repeat so stacked snow melts (and, with realistic ice off, the ice under it opens) in one go
        boolean any = false;
        for (int i = 0; i < 3; i++) {
            if (!thawOrSettleColumnOnce(level, chunk, worldX, worldZ, lx, lz, worldDepth, fullThaw, true)) break;
            any = true;
        }
        return any;
    }

    private static boolean thawOrSettleColumnOnce(ServerLevel level, LevelChunk chunk,
                                                  int worldX, int worldZ, int lx, int lz,
                                                  float worldDepth, boolean fullThaw, boolean direct) {
        int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz) + 1;
        BlockPos top = new BlockPos(worldX, topY, worldZ);
        if (!level.canSeeSky(top)) return false;
        if (fullThaw && !isNaturallyWarmBiome(level, top)) return false;

        BlockPos belowTopPos = top.below();
        BlockState belowTopState = chunk.getBlockState(belowTopPos);
        boolean isTreeColumn = belowTopState.is(BlockTags.LEAVES)
                || (SnowIcePhysics.getSnowLayers(belowTopState) > 0
                && chunk.getBlockState(belowTopPos.below()).is(BlockTags.LEAVES));

        boolean changed = thawOrSettleAtPos(level, chunk, worldX, worldZ, topY - 1, top, worldDepth, fullThaw, false, direct);

        if (isTreeColumn) {
            BlockPos groundPos = findUnderTreeFloor(chunk, worldX, worldZ, topY - 1, level.getMinBuildHeight());
            if (groundPos != null && thawOrSettleAtPos(level, chunk, worldX, worldZ, topY - 1, groundPos, worldDepth, fullThaw, true, direct)) {
                changed = true;
            }
        }
        return changed;
    }

    private static boolean thawOrSettleAtPos(ServerLevel level, LevelChunk chunk, int worldX, int worldZ, int h0,
                                             BlockPos top, float worldDepth, boolean fullThaw, boolean underTree,
                                             boolean direct) {
        BlockPos targetPos = SnowIcePhysics.getSnowLayers(chunk.getBlockState(top)) > 0 ? top
                : (SnowIcePhysics.getSnowLayers(chunk.getBlockState(top.below())) > 0 ? top.below() : null);

        if (targetPos != null) {
            BlockState st = chunk.getBlockState(targetPos);
            int cur = SnowIcePhysics.getSnowLayers(st);
            if (fullThaw) {
                return SnowIcePhysics.setSnowLayers(level, targetPos, st, direct ? 0 : Math.max(0, cur - 2));
            }
            boolean stackedOnSnow = SnowIcePhysics.getSnowLayers(chunk.getBlockState(targetPos.below())) > 0;
            // Banking is judged at the base block, so drifts against walls/doors keep their height while settling
            BlockPos basePos = stackedOnSnow ? targetPos.below() : targetPos;
            int target;
            if (underTree) {
                boolean banked = worldDepth >= 1.85f && isBankedAgainstLoadedStructure(level, basePos);
                target = computeUnderTreeTargetLayers(worldX, worldZ, worldDepth, banked);
            } else {
                // Judged like growth (applyColumnSnow): snow resting on leaves keeps the canopy rule
                boolean onLeaves = chunk.getBlockState(basePos.below()).is(BlockTags.LEAVES);
                boolean banked = !onLeaves && worldDepth >= 1.65f && isBankedAgainstLoadedStructure(level, basePos);
                target = fieldTargetLayers(level, chunk, worldX, worldZ, h0, worldDepth, banked, onLeaves);
            }
            int desired = SnowRules.settleDesired(target, stackedOnSnow);
            if (cur > desired) {
                return SnowIcePhysics.setSnowLayers(level, targetPos, st,
                        direct ? desired : SnowRules.settleStep(cur, desired, fastSettle));
            }
            return false;
        }

        if (fullThaw) {
            // Realistic ice: engine ice retreats through the ice field (applyColumnIce); vanilla ice is left alone.
            // Realistic ice off: vanilla froze this warm-biome water in season, so it melts with the season as before.
            BlockPos below = top.below();
            BlockState belowState = chunk.getBlockState(below);
            if (seasonEndMeltsVanillaIce(ModConfig.get().realisticIcePhysics)
                    && (belowState.is(Blocks.ICE) || belowState.getBlock() instanceof ThinIceBlock
                    || belowState.getBlock() instanceof LakeIceBlock)) {
                level.setBlock(below, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
                return true;
            }
            if (belowState.is(ModBlocks.ICICLE.get())) {
                IcicleBlock.detachAndFall(level, below, belowState);
                return true;
            }
        }
        return false;
    }

    /**
     * Walks downward from a snowy tree canopy through air, leaves, vines, logs, snow-on-branches,
     * and upper tall-grass halves to locate the true natural forest floor underneath.
     * Immediately stops and returns null if ANY non-foliage man-made block (planks, slabs, glass,
     * bricks, etc.) is encountered so buildings/shelters built under trees stay 100% snow-free inside.
     */
    private static BlockPos findUnderTreeFloor(LevelChunk chunk, int worldX, int worldZ, int canopyStartY, int minBuildY) {
        int minY = Math.max(minBuildY + 1, canopyStartY - 40);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos belowCursor = new BlockPos.MutableBlockPos();

        for (int y = canopyStartY; y >= minY; y--) {
            BlockState st = chunk.getBlockState(cursor.set(worldX, y, worldZ));
            if (com.christmassurvival.block.GarlandLightNodeBlock.isOpen(st)
                    || st.is(BlockTags.LEAVES)
                    || st.is(BlockTags.LOGS)
                    || st.is(Blocks.VINE)
                    || st.is(Blocks.BEE_NEST)
                    || st.is(Blocks.COCOA)) {
                continue;
            }
            if (st.getBlock() instanceof DoublePlantBlock
                    && st.hasProperty(DoublePlantBlock.HALF)
                    && st.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
                continue;
            }

            BlockState stBelow = chunk.getBlockState(belowCursor.set(worldX, y - 1, worldZ));
            if (st.is(Blocks.SNOW) || st.getBlock() instanceof SnowloggedBlock) {
                if (stBelow.is(BlockTags.LEAVES) || stBelow.is(BlockTags.LOGS) || stBelow.is(Blocks.VINE) || stBelow.isAir()) {
                    // Snow resting on a lower branch -> keep descending toward the forest floor!
                    continue;
                }
                return isNaturalForestGround(stBelow) ? cursor.immutable() : null;
            }

            if (SnowloggedBlock.canSnowlog(st)) {
                return isNaturalForestGround(stBelow) ? cursor.immutable() : null;
            }

            if (isNaturalForestGround(st)) {
                return new BlockPos(worldX, y + 1, worldZ);
            }
            // Hit a man-made roof / slab / glass / cave ceiling / foreign block -> stop immediately!
            return null;
        }
        return null;
    }

    public static boolean isNaturalForestGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS)
                || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.STONE)
                || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.SNOW_BLOCK)
                || state.is(Blocks.WATER)
                || isSubmergedAlgae(state)
                || state.is(Blocks.ICE)
                || state.is(Blocks.PACKED_ICE)
                || state.is(Blocks.BLUE_ICE)
                || (ModBlocks.THIN_ICE != null && state.is(ModBlocks.THIN_ICE.get()))
                || state.getBlock() instanceof LakeIceBlock
                || state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD)
                || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.SNOW);
    }

    // ==================== SAFE LOADED-ONLY NEIGHBOR & BIOME HELPERS ====================

    /** Samples precipitation on Minecraft's 4x4 biome quart grid (16 checks instead of 256). Returns null if entire chunk is dry. */
    private static boolean[][] sampleChunkPrecipGrid(ServerLevel level, LevelChunk chunk, int minX, int minZ) {
        boolean[][] grid = new boolean[4][4];
        boolean anyPrecip = false;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int qz = 0; qz < 4; qz++) {
            int lz = qz * 4 + 2;
            for (int qx = 0; qx < 4; qx++) {
                int lx = qx * 4 + 2;
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, lx, lz);
                cursor.set(minX + lx, y, minZ + lz);
                boolean has = level.getBiome(cursor).value().hasPrecipitation();
                grid[qx][qz] = has;
                if (has) anyPrecip = true;
            }
        }
        return anyPrecip ? grid : null;
    }

    /** Safe horizontal shore/ice neighbor count that NEVER forces loading of unloaded neighbor chunks. */
    private static int countLoadedShoreOrIceNeighbors(ServerLevel level, BlockPos pos) {
        ServerChunkCache cache = level.getChunkSource();
        int count = 0;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos adj = pos.relative(dir);
            if ((adj.getX() >> 4) != (pos.getX() >> 4) || (adj.getZ() >> 4) != (pos.getZ() >> 4)) {
                if (cache.getChunkNow(adj.getX() >> 4, adj.getZ() >> 4) == null) continue;
            }
            BlockState st = level.getBlockState(adj);
            if (isAnyIce(st) || st.isFaceSturdy(level, adj, dir.getOpposite())) {
                count++;
            }
        }
        return count;
    }

    /** Retreat front: a loaded neighbour is a solid bank (not ice, which is also sturdy) or open water. */
    private static boolean touchesLoadedShoreOrOpenWater(ServerLevel level, BlockPos pos) {
        ServerChunkCache cache = level.getChunkSource();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos adj = pos.relative(dir);
            if ((adj.getX() >> 4) != (pos.getX() >> 4) || (adj.getZ() >> 4) != (pos.getZ() >> 4)) {
                if (cache.getChunkNow(adj.getX() >> 4, adj.getZ() >> 4) == null) continue;
            }
            BlockState st = level.getBlockState(adj);
            if (st.getFluidState().is(net.minecraft.tags.FluidTags.WATER)
                    || (!isAnyIce(st) && st.isFaceSturdy(level, adj, dir.getOpposite()))) {
                return true;
            }
        }
        return false;
    }

    /** Safe structure-banking check (doors, walls, fences) that NEVER forces loading of unloaded neighbor chunks. */
    private static boolean isBankedAgainstLoadedStructure(ServerLevel level, BlockPos pos) {
        ServerChunkCache cache = level.getChunkSource();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos adj = pos.relative(dir);
            if ((adj.getX() >> 4) != (pos.getX() >> 4) || (adj.getZ() >> 4) != (pos.getZ() >> 4)) {
                if (cache.getChunkNow(adj.getX() >> 4, adj.getZ() >> 4) == null) continue;
            }
            BlockState adjState = level.getBlockState(adj);
            if (adjState.getBlock() instanceof DoorBlock
                    || adjState.getBlock() instanceof FenceBlock
                    || adjState.getBlock() instanceof WallBlock
                    || (adjState.isFaceSturdy(level, adj, dir.getOpposite())
                    && !adjState.is(Blocks.SNOW) && !adjState.is(ModBlocks.SNOWLOGGED_BLOCK.get()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNaturallyWarmBiome(ServerLevel level, BlockPos pos) {
        ChristmasSeason.setQueryingBaseTemperature(true);
        try {
            return !level.getBiome(pos).value().coldEnoughToSnow(pos);
        } finally {
            ChristmasSeason.setQueryingBaseTemperature(false);
        }
    }

    /** Builds a Euclidean-circular chunk offset list sorted from center outward (zero square corners!). */
    private static int[][] getCircularOffsets(int radius) {
        if (radius == cachedRadius) return circularOffsets;
        List<int[]> list = new ArrayList<>();
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= r2) {
                    list.add(new int[]{dx, dz});
                }
            }
        }
        list.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        circularOffsets = list.toArray(new int[0][]);
        cachedRadius = radius;
        discoveryCursor = 0;
        return circularOffsets;
    }
}

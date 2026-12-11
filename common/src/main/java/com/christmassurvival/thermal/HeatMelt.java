package com.christmassurvival.thermal;

import com.christmassurvival.block.ChimneyBlock;
import com.christmassurvival.block.IcicleBlock;
import com.christmassurvival.block.LakeIceBlock;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.block.PechBlockEntity;
import com.christmassurvival.block.PechPart;
import com.christmassurvival.block.ThinIceBlock;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.SnowIcePhysics;
import com.christmassurvival.season.WinterWeatherPhase;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unified temperature-driven melting and snow-prevention system across ALL heat sources (with or without
 * BlockEntities), 2x2x2 masonry stoves ({@link PechBlockEntity}) and bathhouse stoves ({@link com.christmassurvival.block.KamenkaBlockEntity})
 * including their cooling masonry heat, active chimneys ({@link ChimneyBlock}), and heated house/banya walls &amp; roofs
 * ({@link PechRooms}, {@link BanyaManager}). Decorative lights (Christmas trees and wall garlands) remain exempt so
 * trees stay snow-trimmed.
 */
public final class HeatMelt {
    private HeatMelt() {}

    private static final int PERIOD = 40, CHUNKS = 3, MAX_TRIES = 28;
    private static final int NON_BE_REFRESH_TICKS = 80, MAX_CHUNK_SCANS_PER_TICK = 16, MAX_CACHE_ENTRIES = 1024;
    private static final long[] EMPTY_LONGS = new long[0];

    private record ChunkHeatEntry(long[] nonBePacked, long scannedAt, boolean dirty) {
        ChunkHeatEntry asDirty() {
            return new ChunkHeatEntry(nonBePacked, scannedAt, true);
        }
    }

    private record RoomOffset(int dx, int dy, int dz, float dist) {}

    private record BeMeltTarget(BlockPos src, BlockState state, HeatSources.Heat heat, boolean pech, boolean feeder) {}

    private record RoomMeltTarget(BlockPos stove, RoomScan.Result room, float roomC) {}

    private static final Map<ResourceKey<Level>, Map<Long, ChunkHeatEntry>> CHUNK_CACHE = new ConcurrentHashMap<>();
    private static final RoomOffset[] ROOM_OFFSETS = buildRoomOffsets();

    private static RoomOffset[] buildRoomOffsets() {
        List<RoomOffset> list = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -3; dy <= 1; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double vy = dy < 0 ? dy * 0.85 : dy;
                    double dist = Math.sqrt(dx * dx + vy * vy + dz * dz);
                    if (dist <= 3.6) {
                        list.add(new RoomOffset(dx, dy, dz, (float) dist));
                    }
                }
            }
        }
        list.sort(Comparator.comparingDouble(RoomOffset::dist));
        return list.toArray(new RoomOffset[0]);
    }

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

    /**
     * Conductive warmth (°C added over {@code outsideC}) conducted through house walls or roofs from an enclosed warm
     * interior room at {@code roomC} to an exterior cell at weighted distance {@code distanceToInteriorCell}.
     */
    public static float roomConductiveLift(float roomC, float outsideC, double distanceToInteriorCell) {
        return roomConductiveLift(roomC, outsideC, distanceToInteriorCell, 1.0f);
    }

    /** Weather-scaled conductive warmth through enclosed building walls and roofs. */
    public static float roomConductiveLift(float roomC, float outsideC, double distanceToInteriorCell,
                                           float roomWeatherEfficiency) {
        if (roomC <= 2.0f || outsideC >= roomC || distanceToInteriorCell > 3.6 || roomWeatherEfficiency <= 0f) return 0f;
        float k = Math.max(0f, Math.min(1f, (float) (1.0 - (distanceToInteriorCell - 0.5) / 3.2)));
        float warmRoom = Math.min(45f, roomC);
        return (warmRoom - outsideC) * k * roomWeatherEfficiency;
    }

    /** Exterior building envelope retention % during storms (sealed walls shield indoor heat better than open fires). */
    public static float roomWeatherEfficiency(WinterWeatherPhase phase, float phaseProgress, boolean snowActive) {
        float open = HeatSources.openWeatherEfficiency(phase, phaseProgress, snowActive);
        return 1.0f - 0.35f * (1.0f - open);
    }

    /** Marks a chunk dirty so non-BE heat blocks (e.g. newly warmed/cooled chimneys) refresh on next check. */
    public static void markChunkDirty(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) return;
        Map<Long, ChunkHeatEntry> byChunk = CHUNK_CACHE.get(level.dimension());
        if (byChunk == null) return;
        long key = net.minecraft.world.level.ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        byChunk.computeIfPresent(key, (k, entry) -> entry.asDirty());
    }

    /** True when local heat sources or warm building walls/roofs raise surface temp enough to stop snow buildup. */
    public static boolean preventsSnow(ServerLevel level, BlockPos pos) {
        return preventsSnow(level, pos, AirTemperature.outsideC(level, pos));
    }

    /** Overload reusing precomputed {@code outsideC} inside chunk-wide snow loops. */
    public static boolean preventsSnow(ServerLevel level, BlockPos pos, float outsideC) {
        return thermalLiftAt(level, pos, outsideC, null) >= need(outsideC);
    }

    /** True when local heat prevents surface lake/pond water from freezing into thin/lake ice. */
    public static boolean preventsIce(ServerLevel level, BlockPos icePos) {
        float outsideC = AirTemperature.outsideC(level, icePos);
        return thermalLiftAt(level, icePos, outsideC, null) >= need(outsideC);
    }

    /** True when local heat melts snow/ice/icicles at {@code pos}. */
    public static boolean meltsAt(ServerLevel level, BlockPos pos) {
        float outsideC = AirTemperature.outsideC(level, pos);
        return thermalLiftAt(level, pos, outsideC, null) >= need(outsideC);
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % PERIOD != 0) return;
        ServerLevel level = server.overworld();
        if (level == null || level.players().isEmpty()) return;

        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        boolean activeWinterOrSnow = ChristmasSeason.isActive()
                || ChristmasSeason.isServerPrelude()
                || data.getWorldSnowDepth() > 0.01f;

        long now = level.getGameTime();
        RandomSource rng = level.random;
        ServerChunkCache chunkCache = level.getChunkSource();
        int[] scanBudget = new int[]{MAX_CHUNK_SCANS_PER_TICK};

        Set<Long> visitedChunks = new HashSet<>();
        Set<Long> doneBe = new HashSet<>();
        Set<Long> doneNonBe = new HashSet<>();
        Set<Long> doneRooms = new HashSet<>();
        List<BeMeltTarget> beTargets = new ArrayList<>();
        LongArrayList nonBeTargets = new LongArrayList();
        List<RoomMeltTarget> roomTargets = new ArrayList<>();

        // Phase 1 (read-only): gather all active BE sources, non-BE sources, and warm rooms before any setBlock
        for (ServerPlayer player : level.players()) {
            BlockPos playerPos = player.blockPosition();
            if (!activeWinterOrSnow && AirTemperature.outsideC(level, playerPos) >= 2.0f) continue;

            int pcx = playerPos.getX() >> 4, pcz = playerPos.getZ() >> 4;
            for (int cx = pcx - CHUNKS; cx <= pcx + CHUNKS; cx++) {
                for (int cz = pcz - CHUNKS; cz <= pcz + CHUNKS; cz++) {
                    LevelChunk chunk = chunkCache.getChunkNow(cx, cz);
                    if (chunk == null) continue;
                    long chunkKey = chunk.getPos().toLong();
                    if (!visitedChunks.add(chunkKey)) continue;

                    // 1. BlockEntity heat sources (Pech, Kamenka, Campfire, Furnace, Smoker, BlastFurnace, Samovar, tags)
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        BlockPos src = be.getBlockPos();
                        BlockState st = be.getBlockState();
                        HeatSources.Heat heat = HeatSources.heatAt(level, src, st);
                        if (!HeatSources.isMeltSource(heat) || !doneBe.add(src.asLong())) continue;
                        beTargets.add(new BeMeltTarget(src.immutable(), st, heat, be instanceof PechBlockEntity, isGenericChimneyFeeder(st)));
                    }

                    // 2. Non-BlockEntity heat sources (ChimneyBlock, Fire, Lava, Magma, Torch, Lantern, Candle, tags)
                    ChunkHeatEntry entry = getOrScanChunkHeat(level, chunk, now, true, scanBudget);
                    for (long packed : entry.nonBePacked()) {
                        if (doneNonBe.add(packed)) {
                            nonBeTargets.add(packed);
                        }
                    }
                }
            }

            // 3. Heated house / banya buildings (warm walls, eaves, roofs)
            PechRooms.visitWarmRooms(level, playerPos, CHUNKS * 16 + 20, (stove, room, roomC) -> {
                if (doneRooms.add(stove.asLong())) {
                    roomTargets.add(new RoomMeltTarget(stove.immutable(), room, roomC));
                }
            });
            BanyaManager.visitWarmRooms(level, playerPos, CHUNKS * 16 + 20, (stove, room, roomC) -> {
                if (doneRooms.add(stove.asLong())) {
                    roomTargets.add(new RoomMeltTarget(stove.immutable(), room, roomC));
                }
            });
        }

        // Phase 2 (mutations): snuff exposed flames in storms, warm chimneys, and melt snow/ice cleanly
        boolean snowActive = ChristmasSeason.isSnowAndIceActive();
        WinterWeatherPhase phase = snowActive ? ChristmasSeason.getServerPhase() : null;
        float progress = data.getPhaseProgress();
        float roomEff = roomWeatherEfficiency(phase, progress, snowActive);
        Set<Long> meltedThisRound = new HashSet<>();

        for (BeMeltTarget target : beTargets) {
            BlockPos src = target.src();
            if (!level.isLoaded(src)) continue;
            BlockState liveState = level.getBlockState(src);
            if (snowActive && trySnuffOpenFlame(level, src, liveState, phase, progress, rng)) continue;

            if (target.feeder()) {
                ChimneyBlock.warmChimneyAbove(level, src);
            }
            if (target.pech()) {
                if (!liveState.hasProperty(PechBlock.FACING)) continue;
                float eff = HeatSources.weatherEfficiency(phase, progress, snowActive,
                        HeatSources.isPechWeatherExposed(level, src, liveState.getValue(PechBlock.FACING)));
                HeatSources.Heat scaled = HeatSources.scaleHeat(target.heat(), eff);
                if (scaled != null) meltAroundPech(level, src, target.state(), scaled, rng, meltedThisRound);
            } else {
                float eff = HeatSources.weatherEfficiency(phase, progress, snowActive,
                        HeatSources.isWeatherExposed(level, src));
                HeatSources.Heat scaled = HeatSources.scaleHeat(target.heat(), eff);
                if (scaled != null) meltAroundPoint(level, src, scaled, rng, meltedThisRound);
            }
        }
        for (int i = 0; i < nonBeTargets.size(); i++) {
            BlockPos src = BlockPos.of(nonBeTargets.getLong(i));
            if (!level.isLoaded(src)) continue;
            BlockState st = level.getBlockState(src);
            if (snowActive && trySnuffOpenFlame(level, src, st, phase, progress, rng)) continue;

            HeatSources.Heat rawHeat = HeatSources.heatOf(st);
            if (!HeatSources.isMeltSource(rawHeat)) continue;
            float eff = HeatSources.weatherEfficiency(phase, progress, snowActive,
                    HeatSources.isWeatherExposed(level, src));
            HeatSources.Heat scaled = HeatSources.scaleHeat(rawHeat, eff);
            if (scaled == null) continue;
            if (isGenericChimneyFeeder(st)) {
                ChimneyBlock.warmChimneyAbove(level, src);
            }
            meltAroundPoint(level, src, scaled, rng, meltedThisRound);
        }
        for (RoomMeltTarget roomTarget : roomTargets) {
            meltAroundRoom(level, roomTarget.stove(), roomTarget.room(), roomTarget.roomC(), roomEff, rng, meltedThisRound);
        }
    }

    private static boolean trySnuffOpenFlame(ServerLevel level, BlockPos src, BlockState state,
                                             WinterWeatherPhase phase, float progress, RandomSource rng) {
        if (!ChristmasSeasonManager.isExtinguishableOpenFlame(state)) return false;
        float chance = ChristmasSeasonManager.flameSnuffChance(phase, progress, state.getBlock() instanceof CampfireBlock);
        if (chance <= 0f || rng.nextFloat() >= chance) return false;
        return ChristmasSeasonManager.tryExtinguishExposedFlameBlock(level, src, state);
    }

    private static boolean isGenericChimneyFeeder(BlockState st) {
        if (st.hasProperty(BlockStateProperties.LIT) && !st.getValue(BlockStateProperties.LIT)) return false;
        Block b = st.getBlock();
        return b instanceof CampfireBlock || b instanceof AbstractFurnaceBlock || b == Blocks.FIRE || b == Blocks.SOUL_FIRE;
    }

    // ---- Thermal Field Query (shared by active melt & WorldSnowEngine) --------------------------------------

    /**
     * Computes total thermal lift (°C above {@code outsideC}) at {@code pos} from nearby BE sources,
     * cached non-BE sources, and enclosed warm building walls/roofs. Fast-skips cold chunks in ~nanoseconds.
     */
    private static float thermalLiftAt(ServerLevel level, BlockPos pos, float outsideC, float[] outMaxSourceC) {
        int posX = pos.getX(), posY = pos.getY(), posZ = pos.getZ();
        int centerCx = posX >> 4, centerCz = posZ >> 4;
        ServerChunkCache cache = level.getChunkSource();
        long now = level.getGameTime();
        int[] unlimitedBudget = new int[]{MAX_CHUNK_SCANS_PER_TICK};

        HeatSources.Sum sum = new HeatSources.Sum();
        float maxC = 0f;
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        boolean snowActive = level.dimension() == Level.OVERWORLD && ChristmasSeason.isSnowAndIceActive();
        WinterWeatherPhase phase = snowActive ? ChristmasSeason.getServerPhase() : null;
        float progress = 0f;
        if (snowActive && level.getServer() != null) {
            progress = NaughtyListSavedData.get(level.getServer()).getPhaseProgress();
        }
        float roomEff = roomWeatherEfficiency(phase, progress, snowActive);

        // Check 3x3 loaded chunks around pos (covers reach up to 6 blocks across any chunk boundary)
        for (int cx = centerCx - 1; cx <= centerCx + 1; cx++) {
            for (int cz = centerCz - 1; cz <= centerCz + 1; cz++) {
                LevelChunk chunk = cache.getChunkNow(cx, cz);
                if (chunk == null) continue;

                Map<BlockPos, BlockEntity> bes = chunk.getBlockEntities();
                if (!bes.isEmpty()) {
                    for (BlockEntity be : bes.values()) {
                        BlockPos src = be.getBlockPos();
                        int dx = src.getX() - posX;
                        int dy = src.getY() - posY;
                        int dz = src.getZ() - posZ;
                        if (Math.abs(dx) > 7 || Math.abs(dz) > 7 || Math.abs(dy) > 6) continue;

                        BlockState st = be.getBlockState();
                        HeatSources.Heat heat = HeatSources.heatAt(level, src, st);
                        if (!HeatSources.isMeltSource(heat)) continue;

                        double d;
                        if (st.getBlock() instanceof PechBlock) {
                            Direction f = st.getValue(PechBlock.FACING);
                            if (snowActive) {
                                heat = HeatSources.scaleHeat(heat, HeatSources.weatherEfficiency(phase, progress, true,
                                        HeatSources.isPechWeatherExposed(level, src, f)));
                            }
                            d = HeatSources.pechBoxDistance(src.getX(), src.getY(), src.getZ(),
                                    f.getStepX(), f.getStepZ(), posX, posY, posZ, true);
                        } else {
                            if (snowActive) {
                                heat = HeatSources.scaleHeat(heat, HeatSources.weatherEfficiency(phase, progress, true,
                                        HeatSources.isWeatherExposed(level, src)));
                            }
                            double vy = dy < 0 ? dy * 0.75 : dy * 1.25;
                            d = Math.sqrt(dx * dx + vy * vy + dz * dz);
                        }
                        if (heat == null) continue;
                        float c = HeatSources.contribution(heat, d);
                        if (c > 0f) {
                            sum.add(c);
                            if (heat.c() > maxC) maxC = heat.c();
                        }
                    }
                }

                ChunkHeatEntry entry = getOrScanChunkHeat(level, chunk, now, false, unlimitedBudget);
                long[] packedList = entry.nonBePacked();
                if (packedList.length > 0) {
                    for (long packed : packedList) {
                        int sx = BlockPos.getX(packed);
                        int sy = BlockPos.getY(packed);
                        int sz = BlockPos.getZ(packed);
                        int dx = sx - posX;
                        int dy = sy - posY;
                        int dz = sz - posZ;
                        if (Math.abs(dx) > 6 || Math.abs(dz) > 6 || Math.abs(dy) > 5) continue;

                        BlockState st = chunk.getBlockState(probe.set(sx, sy, sz));
                        HeatSources.Heat heat = HeatSources.heatOf(st);
                        if (!HeatSources.isMeltSource(heat)) continue;
                        if (snowActive) {
                            heat = HeatSources.scaleHeat(heat, HeatSources.weatherEfficiency(phase, progress, true,
                                    HeatSources.isWeatherExposed(level, probe)));
                            if (heat == null) continue;
                        }

                        double vy = dy < 0 ? dy * 0.75 : dy * 1.25;
                        float c = HeatSources.contribution(heat, Math.sqrt(dx * dx + vy * vy + dz * dz));
                        if (c > 0f) {
                            sum.add(c);
                            if (heat.c() > maxC) maxC = heat.c();
                        }
                    }
                }
            }
        }

        // Check nearby enclosed heated rooms (Pech houses & Kamenka banyas)
        float[] roomBest = new float[]{0f, 0f};
        PechRooms.visitWarmRooms(level, pos, 24, (stove, room, roomC) ->
                accumulateRoomLift(posX, posY, posZ, room, roomC, outsideC, roomEff, sum, roomBest));
        BanyaManager.visitWarmRooms(level, pos, 24, (stove, room, roomC) ->
                accumulateRoomLift(posX, posY, posZ, room, roomC, outsideC, roomEff, sum, roomBest));
        maxC = Math.max(maxC, roomBest[1]);

        float lift = sum.lift();
        if (lift >= 0.5f && !level.canSeeSky(pos)) {
            lift += 2.5f;
        }
        if (outMaxSourceC != null) outMaxSourceC[0] = maxC;
        return lift;
    }

    private static void accumulateRoomLift(int posX, int posY, int posZ, RoomScan.Result room, float roomC,
                                           float outsideC, float roomEff, HeatSources.Sum sum, float[] roomBest) {
        if (posX < room.minX - 4 || posX > room.maxX + 4
                || posY < room.minY - 2 || posY > room.maxY + 4
                || posZ < room.minZ - 4 || posZ > room.maxZ + 4) {
            return;
        }
        for (RoomOffset off : ROOM_OFFSETS) {
            if (room.contains(posX + off.dx, posY + off.dy, posZ + off.dz)) {
                float lift = roomConductiveLift(roomC, outsideC, off.dist, roomEff);
                if (lift > 0f) {
                    sum.add(lift);
                    float eqMax = Math.max(roomBest[1], Math.max(1f, (Math.min(45f, roomC) - outsideC) * roomEff));
                    if (lift > roomBest[0]) roomBest[0] = lift;
                    roomBest[1] = eqMax;
                }
                return;
            }
        }
    }

    // ---- Per-Chunk Non-BE Palette Cache ----------------------------------------------------------------------

    private static ChunkHeatEntry getOrScanChunkHeat(ServerLevel level, LevelChunk chunk, long now,
                                                     boolean respectBudget, int[] scanBudget) {
        Map<Long, ChunkHeatEntry> byChunk = CHUNK_CACHE.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
        long key = chunk.getPos().toLong();
        ChunkHeatEntry existing = byChunk.get(key);
        boolean expired = existing == null || existing.dirty() || (now - existing.scannedAt() >= NON_BE_REFRESH_TICKS);
        if (!expired) return existing;
        if (respectBudget && existing != null && scanBudget[0] <= 0) return existing;

        if (existing != null) scanBudget[0]--;
        ChunkHeatEntry scanned = scanChunkNonBeHeat(chunk, now);
        if (byChunk.size() > MAX_CACHE_ENTRIES) byChunk.clear();
        byChunk.put(key, scanned);
        return scanned;
    }

    private static ChunkHeatEntry scanChunkNonBeHeat(LevelChunk chunk, long now) {
        LevelChunkSection[] sections = chunk.getSections();
        int minSectionY = chunk.getMinSection();
        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        LongArrayList found = null;

        for (int sIdx = 0; sIdx < sections.length; sIdx++) {
            LevelChunkSection sec = sections[sIdx];
            if (sec == null || sec.hasOnlyAir()) continue;
            if (!sec.maybeHas(HeatSources::isPotentialNonBeMeltBlock)) continue;

            int minY = (minSectionY + sIdx) << 4;
            for (int ly = 0; ly < 16; ly++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int lx = 0; lx < 16; lx++) {
                        BlockState st = sec.getBlockState(lx, ly, lz);
                        if (HeatSources.isPotentialNonBeMeltBlock(st)) {
                            if (found == null) found = new LongArrayList(8);
                            found.add(BlockPos.asLong(baseX + lx, minY + ly, baseZ + lz));
                        }
                    }
                }
            }
        }
        return new ChunkHeatEntry(found == null ? EMPTY_LONGS : found.toLongArray(), now, false);
    }

    // ---- Active Melting Passes -------------------------------------------------------------------------------

    private static void meltAroundPoint(ServerLevel level, BlockPos src, HeatSources.Heat heat,
                                        RandomSource rng, Set<Long> meltedThisRound) {
        float outside = AirTemperature.outsideC(level, src);
        float radius = meltRadius(heat, outside);
        if (radius < 0.35f) return;

        // 1. Direct surface contacts (top of chimney/furnace/magma + 4 cardinal sides)
        tryMeltCandidate(level, src.above(), outside, rng, meltedThisRound);
        if (radius >= 0.9f) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos adj = src.relative(d);
                tryMeltCandidate(level, adj, outside, rng, meltedThisRound);
                tryMeltCandidate(level, adj.above(), outside, rng, meltedThisRound);
            }
        }

        // 2. Temperature-scaled 3D radius around the source (biases upward since heat rises)
        if (radius < 0.75f) return;
        int tries = Math.min(MAX_TRIES, 4 + Math.round(radius * radius * 1.6f));
        int maxUp = Math.max(2, Math.min(5, (int) Math.ceil(radius) + 1));
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            double ang = rng.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(rng.nextDouble()) * (radius + 0.5);
            int dx = (int) Math.round(Math.cos(ang) * r);
            int dz = (int) Math.round(Math.sin(ang) * r);
            int dy = rng.nextInt(maxUp + 3) - 2; // -2 .. +maxUp
            p.set(src.getX() + dx, src.getY() + dy, src.getZ() + dz);
            tryMeltCandidate(level, p.immutable(), outside, rng, meltedThisRound);
        }
    }

    private static void meltAroundPech(ServerLevel level, BlockPos ctrl, BlockState ctrlState,
                                       HeatSources.Heat heat, RandomSource rng, Set<Long> meltedThisRound) {
        float outside = AirTemperature.outsideC(level, ctrl);
        float radius = meltRadius(heat, outside);
        if (radius < 0.35f) return;

        Direction f = ctrlState.getValue(PechBlock.FACING);
        int fx = f.getStepX(), fz = f.getStepZ();
        int[] s = PechPart.sideStep(fx, fz);
        int ox = ctrl.getX() + s[0] - fx, oz = ctrl.getZ() + s[1] - fz;
        int minX = Math.min(ctrl.getX(), ox), maxX = Math.max(ctrl.getX(), ox);
        int minY = ctrl.getY(), maxY = ctrl.getY() + 1;
        int minZ = Math.min(ctrl.getZ(), oz), maxZ = Math.max(ctrl.getZ(), oz);

        // 1. Always check directly on top of all 4 Pech top faces (ledge, flue, backs) and perimeter sides
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                tryMeltCandidate(level, new BlockPos(x, maxY + 1, z), outside, rng, meltedThisRound);
            }
        }
        int pad = Math.min(2, Math.max(1, (int) Math.round(radius)));
        int tries = Math.min(MAX_TRIES, 8 + Math.round(radius * radius * 1.8f));
        int maxUp = Math.max(2, (int) Math.ceil(radius) + 1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries; i++) {
            int px = minX - pad + rng.nextInt((maxX - minX + 1) + pad * 2);
            int pz = minZ - pad + rng.nextInt((maxZ - minZ + 1) + pad * 2);
            int py = minY - 1 + rng.nextInt((maxY - minY + 1) + maxUp + 1);
            p.set(px, py, pz);
            tryMeltCandidate(level, p.immutable(), outside, rng, meltedThisRound);
        }
    }

    private static void meltAroundRoom(ServerLevel level, BlockPos stove, RoomScan.Result room, float roomC,
                                       float roomEff, RandomSource rng, Set<Long> meltedThisRound) {
        float outside = AirTemperature.outsideC(level, stove);
        if (roomConductiveLift(roomC, outside, 1.0, roomEff) < need(outside)) return;

        // 1. Roof & eaves above room ceiling cells
        long[] ceiling = room.ceiling;
        if (ceiling.length > 0) {
            int roofTries = Math.min(36, Math.max(12, ceiling.length / 2));
            for (int i = 0; i < roofTries; i++) {
                long c = ceiling[rng.nextInt(ceiling.length)];
                int cx = RoomScan.x(c), cy = RoomScan.y(c), cz = RoomScan.z(c);
                int dx = rng.nextInt(3) - 1;
                int dz = rng.nextInt(3) - 1;
                int dy = 1 + rng.nextInt(3); // +1..+3 above ceiling air cell
                tryMeltCandidate(level, new BlockPos(cx + dx, cy + dy, cz + dz), outside, rng, meltedThisRound);
            }
        }

        // 2. Exterior walls & banked snowdrifts around room perimeter
        long[] order = room.order;
        if (order.length > 0) {
            int wallTries = Math.min(28, Math.max(10, order.length / 8));
            for (int i = 0; i < wallTries; i++) {
                long c = order[rng.nextInt(order.length)];
                int rx = RoomScan.x(c), ry = RoomScan.y(c), rz = RoomScan.z(c);
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(rng);
                int distOut = 1 + rng.nextInt(2);
                int wx = rx + d.getStepX() * distOut;
                int wz = rz + d.getStepZ() * distOut;
                if (room.contains(wx, ry, wz)) continue;
                int wy = ry + rng.nextInt(2);
                tryMeltCandidate(level, new BlockPos(wx, wy, wz), outside, rng, meltedThisRound);
            }
        }
    }

    private static void tryMeltCandidate(ServerLevel level, BlockPos pos, float outside,
                                         RandomSource rng, Set<Long> meltedThisRound) {
        if (!level.isLoaded(pos)) return;
        BlockPos meltTarget = resolveTopSnowIfStacked(level, pos);
        if (meltedThisRound.contains(meltTarget.asLong())) return;
        if (!isMeltableState(level.getBlockState(meltTarget))) return;

        float[] maxC = new float[1];
        float lift = thermalLiftAt(level, meltTarget, outside, maxC);
        float need = need(outside);
        if (lift < need || lift < 0.5f) return;

        float effectiveMaxC = Math.max(maxC[0], lift);
        if (rng.nextFloat() >= meltChance(lift, need, effectiveMaxC)) return;

        if (meltOne(level, meltTarget)) {
            meltedThisRound.add(meltTarget.asLong());
        }
    }

    /** Walks up onto an upper snow layer if snow is stacked 2 blocks high so drifts always melt top-down. */
    private static BlockPos resolveTopSnowIfStacked(ServerLevel level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        if (SnowIcePhysics.getSnowLayers(here) <= 0 && !here.is(Blocks.SNOW_BLOCK)) return pos;
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        return SnowIcePhysics.getSnowLayers(aboveState) > 0 ? above : pos;
    }

    private static boolean isMeltableState(BlockState st) {
        if (SnowIcePhysics.getSnowLayers(st) > 0) return true;
        Block b = st.getBlock();
        return b == Blocks.SNOW_BLOCK
                || b instanceof LakeIceBlock
                || b instanceof ThinIceBlock
                || b == Blocks.ICE
                || b == Blocks.FROSTED_ICE
                || b instanceof IcicleBlock;
    }

    /** One step of melting: a snow/snowlogged layer less, a snow block to layers, ice to thin ice to water, or an icicle tip shrunk. */
    private static boolean meltOne(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        int snowLayers = SnowIcePhysics.getSnowLayers(st);
        if (snowLayers > 0) {
            boolean restored = SnowIcePhysics.setSnowLayers(level, pos, st, snowLayers - 1);
            if (restored) {
                level.sendBlockUpdated(pos, st, level.getBlockState(pos), Block.UPDATE_ALL);
                drip(level, pos);
            }
            return restored;
        }
        Block b = st.getBlock();
        if (b == Blocks.SNOW_BLOCK) {
            level.setBlock(pos, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 7), Block.UPDATE_ALL);
            drip(level, pos);
            return true;
        } else if (b instanceof LakeIceBlock && ModBlocks.THIN_ICE != null) {
            level.setBlock(pos, ModBlocks.THIN_ICE.get().defaultBlockState(), Block.UPDATE_ALL);
            drip(level, pos);
            return true;
        } else if (b instanceof ThinIceBlock) {
            int cracks = st.getValue(ThinIceBlock.CRACKS);
            level.setBlock(pos, cracks < 2 ? st.setValue(ThinIceBlock.CRACKS, cracks + 1) : water(level, pos), Block.UPDATE_ALL);
            drip(level, pos);
            return true;
        } else if (b == Blocks.ICE || b == Blocks.FROSTED_ICE) {
            level.setBlock(pos, water(level, pos), Block.UPDATE_ALL);
            drip(level, pos);
            return true;
        } else if (b instanceof IcicleBlock) {
            BlockPos tip = pos;
            while (level.getBlockState(tip.below()).getBlock() instanceof IcicleBlock) {
                tip = tip.below();
            }
            BlockState tipState = level.getBlockState(tip);
            int size = tipState.getValue(IcicleBlock.SIZE);
            if (size > 1) {
                level.setBlock(tip, tipState.setValue(IcicleBlock.SIZE, size - 1), Block.UPDATE_ALL);
            } else {
                level.setBlock(tip, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                BlockPos above = tip.above();
                BlockState aboveState = level.getBlockState(above);
                if (aboveState.getBlock() instanceof IcicleBlock && aboveState.getValue(IcicleBlock.COLUMN)) {
                    level.setBlock(above, aboveState.setValue(IcicleBlock.COLUMN, false), Block.UPDATE_ALL);
                }
            }
            drip(level, tip);
            return true;
        }
        return false;
    }

    /** Ice melts to water where it rests on something (as vanilla ice does), into air over a drop. */
    private static BlockState water(ServerLevel level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.blocksMotion() || below.liquid() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    private static void drip(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.3, 0.1, 0.3, 0.0);
    }

    public static void clear() {
        CHUNK_CACHE.clear();
    }
}

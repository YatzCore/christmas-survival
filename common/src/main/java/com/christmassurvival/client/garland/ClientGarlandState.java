package com.christmassurvival.client.garland;

import com.christmassurvival.block.HangingDecorBlockEntity;
import com.christmassurvival.block.WallDecorBlock;
import com.christmassurvival.garland.DecorKind;
import com.christmassurvival.garland.GarlandManager;
import com.christmassurvival.garland.GarlandRopeSim;
import com.christmassurvival.garland.GarlandRules;
import com.christmassurvival.garland.GarlandSpan;
import com.christmassurvival.garland.HangingPendulum;
import com.christmassurvival.garland.StrandKind;
import com.christmassurvival.network.SyncGarlandSpansPayload;
import com.christmassurvival.network.SyncPendingAnchorPayload;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Client-side cache and 20Hz Verlet/pendulum physics driver for draped strands and ceiling-hung decors. */
public final class ClientGarlandState {
    public record Pending(StrandKind kind, BlockPos pos, Vec3 anchor) {}

    public record PickHit(GarlandSpan span, @Nullable GarlandSpan.ClippedDecor ornament, float t, double distance) {}

    private static final Map<UUID, GarlandSpan> SPANS = new HashMap<>();
    private static final Map<UUID, GarlandRopeSim> SIMS = new HashMap<>();
    private static final Map<UUID, HangingPendulum> ORNAMENT_PENDULUMS = new HashMap<>();
    private static final Map<UUID, Float> EXPOSURE_CACHE = new HashMap<>();
    /** Positions of each draped Lights span's light nodes (same sampling as the server places them). */
    private static final Map<UUID, List<BlockPos>> LIGHT_NODES = new HashMap<>();
    private static final Map<UUID, Long> BRUSH_COOLDOWN = new HashMap<>();

    private static final Map<BlockPos, HangingPendulum> BLOCK_PENDULUMS = new HashMap<>();
    private static final Map<BlockPos, Long> BLOCK_LAST_SEEN = new HashMap<>();
    private static final Map<BlockPos, Long> BLOCK_BRUSH_COOLDOWN = new HashMap<>();

    @Nullable
    private static Pending pending;
    @Nullable
    private static Level lastLevel;

    static {
        GarlandManager.clientHasPendingAnchor = ClientGarlandState::hasPendingAnchor;
    }

    private ClientGarlandState() {}

    public static boolean hasPendingAnchor() {
        return pending != null;
    }

    @Nullable
    public static Pending getPending() {
        return pending;
    }

    public static Collection<GarlandSpan> spans() {
        return SPANS.values();
    }

    @Nullable
    public static GarlandRopeSim simFor(GarlandSpan span) {
        return SIMS.get(span.id);
    }

    public static HangingPendulum pendulumForOrnament(GarlandSpan.ClippedDecor d) {
        return ORNAMENT_PENDULUMS.computeIfAbsent(d.id, id -> new HangingPendulum((id.hashCode() & 0xFFFF) * 0.01f));
    }

    public static HangingPendulum registerBlockDecor(BlockPos pos, long gameTime) {
        BlockPos imm = pos.immutable();
        BLOCK_LAST_SEEN.put(imm, gameTime);
        return BLOCK_PENDULUMS.computeIfAbsent(imm, p -> new HangingPendulum((p.asLong() & 0xFFFF) * 0.01f));
    }

    public static void applySync(SyncGarlandSpansPayload payload) {
        switch (payload.mode()) {
            case FULL -> {
                SPANS.clear();
                SIMS.clear();
                ORNAMENT_PENDULUMS.clear();
                EXPOSURE_CACHE.clear();
                LIGHT_NODES.clear();
                BRUSH_COOLDOWN.clear();
                for (GarlandSpan span : payload.spans()) {
                    upsertSpan(span);
                }
            }
            case UPSERT -> {
                for (GarlandSpan span : payload.spans()) {
                    upsertSpan(span);
                }
            }
            case REMOVE -> {
                if (payload.removedId() != null) {
                    GarlandSpan old = SPANS.remove(payload.removedId());
                    SIMS.remove(payload.removedId());
                    EXPOSURE_CACHE.remove(payload.removedId());
                    BRUSH_COOLDOWN.remove(payload.removedId());
                    if (old != null) {
                        for (GarlandSpan.ClippedDecor d : old.ornaments) {
                            ORNAMENT_PENDULUMS.remove(d.id);
                        }
                    }
                }
            }
        }
    }

    private static void upsertSpan(GarlandSpan span) {
        SPANS.put(span.id, span);
        SIMS.computeIfAbsent(span.id, id -> new GarlandRopeSim(span.anchorA, span.anchorB, span.sag,
                (id.hashCode() & 0xFFFF) * 0.017));
        for (GarlandSpan.ClippedDecor d : span.ornaments) {
            pendulumForOrnament(d);
        }
    }

    public static void applyPendingAnchor(SyncPendingAnchorPayload payload) {
        pending = payload.present() ? new Pending(payload.kind(), payload.pos(), payload.anchor()) : null;
    }

    /**
     * Shader packs with coloured light colour a draped Lights span by its invisible light nodes: like Wall Christmas
     * Lights, each node's glow follows the span's controller (or light show), or slowly cycles the palette.
     */
    private static void cycleLightNodes(Level level, GarlandSpan span, long gameTime) {
        if (span.kind != StrandKind.LIGHTS || !com.christmassurvival.client.ShaderCompat.isShaderPackActive()) return;
        if (gameTime % 200 == 0) LIGHT_NODES.keySet().retainAll(SPANS.keySet());
        List<BlockPos> nodes = LIGHT_NODES.computeIfAbsent(span.id,
                id -> GarlandRules.sampleLightNodePositions(span.anchorA, span.anchorB, span.sag));
        com.christmassurvival.lights.LightShowOverride.ActiveShow show =
                com.christmassurvival.lights.LightShowOverride.resolveClient(span.lightGroup, null, gameTime);
        com.christmassurvival.lights.LightGroup group = span.lightGroup != null
                ? com.christmassurvival.client.LightGroupsClient.get(span.lightGroup) : null;
        for (int i = 0; i < nodes.size(); i++) {
            BlockPos pos = nodes.get(i);
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof com.christmassurvival.block.GarlandLightNodeBlock)) continue;
            int chase = span.chaseStartIndex + i;
            com.christmassurvival.block.LightGlow want;
            if (show != null) {
                want = com.christmassurvival.lights.YolkaShowSequence.blockGlow(show.kind(),
                        gameTime - show.startGameTime(), chase, chase * 6);
            } else if (group != null) {
                want = com.christmassurvival.lights.LightShow.blockGlow(group.mode, group.palette(), group.speed,
                        gameTime, chase, chase * 6);
            } else {
                want = com.christmassurvival.block.LightGlow.at(com.christmassurvival.block.LightGlow.phase(pos), gameTime);
            }
            com.christmassurvival.block.LightGlow.set(level, pos, state, com.christmassurvival.block.WallLightsBlock.GLOW, want);
        }
    }

    public static void onClientTick(Minecraft mc) {
        Level level = mc.level;
        if (level == null || level != lastLevel) {
            lastLevel = level;
            if (level == null) {
                SPANS.clear();
                SIMS.clear();
                ORNAMENT_PENDULUMS.clear();
                BLOCK_PENDULUMS.clear();
                BLOCK_LAST_SEEN.clear();
                EXPOSURE_CACHE.clear();
                LIGHT_NODES.clear();
                BRUSH_COOLDOWN.clear();
                BLOCK_BRUSH_COOLDOWN.clear();
                pending = null;
                return;
            }
        }
        if (mc.isPaused() || mc.player == null) return;

        long gameTime = level.getGameTime();
        Vec3 camPos = mc.player.position();
        float windStrength = 0.20f + ChristmasSeason.getClientWindIntensity() * 1.25f + ChristmasSeason.getClientBlizzardIntensity() * 0.45f;
        float windX = ChristmasSeason.getClientWindDirX() * windStrength;
        float windZ = ChristmasSeason.getClientWindDirZ() * windStrength;
        float gust = ChristmasSeason.getClientGustWave();

        for (GarlandSpan span : SPANS.values()) {
            Vec3 mid = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, 0.5f);
            if (mid.distanceToSqr(camPos) > 96.0 * 96.0) continue;
            cycleLightNodes(level, span, gameTime);

            GarlandRopeSim sim = SIMS.computeIfAbsent(span.id, id ->
                    new GarlandRopeSim(span.anchorA, span.anchorB, span.sag, (id.hashCode() & 0xFFFF) * 0.017));

            float exposure = EXPOSURE_CACHE.computeIfAbsent(span.id, id -> sampleExposure(level, mid));
            if (gameTime % 20 == 0) {
                exposure = sampleExposure(level, mid);
                EXPOSURE_CACHE.put(span.id, exposure);
            }

            // Brush impulses from players, mobs, and snowballs passing through the draped strand
            AABB spanBox = new AABB(span.anchorA, span.anchorB).inflate(1.2, 2.8, 1.2);
            List<Entity> movers = level.getEntities((Entity) null, spanBox,
                    e -> !e.isSpectator() && e.getDeltaMovement().lengthSqr() > 0.002);
            if (!movers.isEmpty()) {
                int segs = sim.segments();
                for (Entity e : movers) {
                    AABB eb = e.getBoundingBox().inflate(0.18);
                    Vec3 vel = e.getDeltaMovement();
                    for (int i = 1; i < segs; i++) {
                        double vx = sim.x(i, 1.0f);
                        double vy = sim.y(i, 1.0f);
                        double vz = sim.z(i, 1.0f);
                        if (eb.contains(vx, vy, vz)) {
                            sim.injectImpulse(i, vel.x * 0.55, vel.y * 0.25 - 0.02, vel.z * 0.55);
                            if (i > 1) sim.injectImpulse(i - 1, vel.x * 0.25, 0, vel.z * 0.25);
                            if (i + 1 < segs) sim.injectImpulse(i + 1, vel.x * 0.25, 0, vel.z * 0.25);
                            playBrushSound(level, span, vx, vy, vz, gameTime);
                        }
                    }
                }
            }

            sim.step(span.anchorA, span.anchorB, windX, windZ, gust, exposure,
                    (x, y, z) -> {
                        BlockPos bp = BlockPos.containing(x, y - 0.08, z);
                        BlockState st = level.getBlockState(bp);
                        return st.isCollisionShapeFullBlock(level, bp) ? bp.getY() + 1.06 : Double.NEGATIVE_INFINITY;
                    });

            for (GarlandSpan.ClippedDecor d : span.ornaments) {
                HangingPendulum pend = pendulumForOrnament(d);
                Vec3 attach = sim.sample(d.t, 1.0f);
                if (!movers.isEmpty()) {
                    Vec3 center = attach.add(0, -0.35, 0);
                    for (Entity e : movers) {
                        if (e.getBoundingBox().inflate(0.22).contains(center)) {
                            Vec3 v = e.getDeltaMovement();
                            pend.kick((float) (v.z * 0.9), (float) (-v.x * 0.9));
                        }
                    }
                }
                pend.step(windX, windZ, exposure, (float) attach.x, (float) attach.z, d.kind.windFactor(), 0.90f);
            }
        }

        // Step ceiling/overhang-hung block decors
        Iterator<Map.Entry<BlockPos, Long>> it = BLOCK_LAST_SEEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Long> entry = it.next();
            BlockPos pos = entry.getKey();
            if (gameTime - entry.getValue() > 40 || !(level.getBlockEntity(pos) instanceof HangingDecorBlockEntity)) {
                it.remove();
                BLOCK_PENDULUMS.remove(pos);
                BLOCK_BRUSH_COOLDOWN.remove(pos);
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.hasProperty(WallDecorBlock.HANGING) || !state.getValue(WallDecorBlock.HANGING)) continue;
            HangingPendulum pend = BLOCK_PENDULUMS.get(pos);
            if (pend == null) continue;

            float exposure = level.getBrightness(LightLayer.SKY, pos) / 15.0f * (level.canSeeSky(pos.above()) ? 1.0f : 0.45f);
            AABB box = new AABB(pos).inflate(0.15);
            for (Entity e : level.getEntities((Entity) null, box, ent -> !ent.isSpectator() && ent.getDeltaMovement().lengthSqr() > 0.002)) {
                Vec3 v = e.getDeltaMovement();
                pend.kick((float) (v.z * 1.1), (float) (-v.x * 1.1));
                long lastSound = BLOCK_BRUSH_COOLDOWN.getOrDefault(pos, 0L);
                if (gameTime - lastSound > 12) {
                    BLOCK_BRUSH_COOLDOWN.put(pos, gameTime);
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.25f, 1.7f, false);
                }
            }
            pend.step(windX, windZ, exposure, 0f, 0f, 1.0f, 0.82f);
        }
    }

    private static float sampleExposure(Level level, Vec3 mid) {
        BlockPos p = BlockPos.containing(mid);
        float sky = level.getBrightness(LightLayer.SKY, p) / 15.0f;
        return level.canSeeSky(p) ? sky : sky * 0.40f;
    }

    private static void playBrushSound(Level level, GarlandSpan span, double x, double y, double z, long gameTime) {
        long last = BRUSH_COOLDOWN.getOrDefault(span.id, 0L);
        if (gameTime - last < 12) return;
        BRUSH_COOLDOWN.put(span.id, gameTime);
        level.playLocalSound(x, y, z, span.kind == StrandKind.LIGHTS ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.GRASS_STEP,
                SoundSource.BLOCKS, 0.28f, span.kind == StrandKind.LIGHTS ? 1.75f : 1.2f, false);
    }

    /** Raycasts against live simulated clipped ornaments and draped rope segments within player reach. */
    @Nullable
    public static PickHit pickTarget(Player player, float partialTick, double maxDist) {
        Vec3 origin = player.getEyePosition(partialTick);
        Vec3 dir = player.getViewVector(partialTick).normalize();
        PickHit best = null;
        double bestDist = maxDist;

        for (GarlandSpan span : SPANS.values()) {
            GarlandRopeSim sim = SIMS.get(span.id);
            for (GarlandSpan.ClippedDecor d : span.ornaments) {
                Vec3 attach = sim != null ? sim.sample(d.t, partialTick)
                        : GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, d.t);
                Vec3 center = attach.add(0.0, -(d.kind.cordLength() + 0.22), 0.0);
                double hitD = GarlandRules.raySphereDistance(origin, dir, bestDist, center, 0.26);
                if (hitD >= 0.0 && hitD < bestDist) {
                    bestDist = hitD;
                    best = new PickHit(span, d, d.t, hitD);
                }
            }

            if (sim != null) {
                int segs = sim.segments();
                for (int i = 0; i < segs; i++) {
                    Vec3 a = new Vec3(sim.x(i, partialTick), sim.y(i, partialTick), sim.z(i, partialTick));
                    Vec3 b = new Vec3(sim.x(i + 1, partialTick), sim.y(i + 1, partialTick), sim.z(i + 1, partialTick));
                    GarlandRules.RayHit hit = GarlandRules.raySegmentDistance(origin, dir, bestDist, a, b, 0.16);
                    if (hit != null && hit.rayDist() < bestDist) {
                        bestDist = hit.rayDist();
                        float t = (float) ((i + hit.segT()) / segs);
                        best = new PickHit(span, null, t, hit.rayDist());
                    }
                }
            } else {
                int segs = 12;
                for (int i = 0; i < segs; i++) {
                    Vec3 a = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, i / (float) segs);
                    Vec3 b = GarlandRules.sampleCatenary(span.anchorA, span.anchorB, span.sag, (i + 1) / (float) segs);
                    GarlandRules.RayHit hit = GarlandRules.raySegmentDistance(origin, dir, bestDist, a, b, 0.16);
                    if (hit != null && hit.rayDist() < bestDist) {
                        bestDist = hit.rayDist();
                        float t = (float) ((i + hit.segT()) / segs);
                        best = new PickHit(span, null, t, hit.rayDist());
                    }
                }
            }
        }
        return best;
    }
}

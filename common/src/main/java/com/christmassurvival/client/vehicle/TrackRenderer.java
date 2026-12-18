package com.christmassurvival.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.SnowIcePhysics;
import com.christmassurvival.vehicle.SledEntity;
import com.christmassurvival.vehicle.SleighEntity;
import com.christmassurvival.vehicle.Surface;
import com.christmassurvival.vehicle.VehicleTuning;
import com.christmassurvival.wearable.IceSkates;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Client-side persistent snow & ice track recorder and translucent world renderer for Ice Skates, Sleds, and Horse
 * Sleighs. Uses {@link RenderType#entityTranslucent} with world lightmap so tracks look natural in Vanilla, Sodium,
 * and Iris shader packs, drawing cleanly on top of translucent ice in the {@code AFTER_TRANSLUCENT} stage.
 */
public final class TrackRenderer {
    private static final ResourceLocation TRACK_TEXTURE = ChristmasSurvival.id("textures/entity/sled/track.png");
    private static final double RENDER_RADIUS_SQR = 96.0 * 96.0;
    private static final double SURFACE_LIFT = 0.018;
    private static final double SUPPORT_TOLERANCE = 0.08;

    private static final TrackTrail TRAIL = new TrackTrail();
    private static final BlockPos.MutableBlockPos SUPPORT_PROBE = new BlockPos.MutableBlockPos();
    private static ClientLevel lastLevel;

    private TrackRenderer() {}

    /** Called once per client tick (Fabric END_CLIENT_TICK / NeoForge ClientTickEvent.Post). */
    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            if (lastLevel != null) {
                TRAIL.clear();
                lastLevel = null;
            }
            return;
        }
        if (level != lastLevel) {
            TRAIL.clear();
            lastLevel = level;
        }
        if (mc.isPaused()) return;

        float rain = level.getRainLevel(1.0f);
        float snowRate = ChristmasSeason.getClientSnowRate();
        float blizzard = ChristmasSeason.getClientBlizzardIntensity();
        long tick = level.getGameTime();
        TRAIL.tick(rain, snowRate, blizzard, tick);
        if (TRAIL.size() > 0) {
            TRAIL.pruneUnsupported(seg -> isSegmentSupported(level, seg, SUPPORT_PROBE));
        }

        // Also record tracks for any other visible players wearing Ice Skates or Wooden Skis (multiplayer support).
        for (Player p : level.players()) {
            if (p == mc.player || p.isPassenger() || p.isSpectator()) continue;
            if (p.onGround() && com.christmassurvival.wearable.WoodenSkis.isWearing(p) && com.christmassurvival.wearable.WoodenSkis.isOnSnow(level, p)) {
                double moved = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
                if (moved > 0.03) {
                    recordSkis(level, p.getId(), p.getX(), p.getY(), p.getZ(), p.getYRot(), moved, false, tick);
                } else {
                    breakSkis(p.getId());
                }
            } else {
                breakSkis(p.getId());
            }
            if (!p.onGround() || !IceSkates.isWearing(p)) {
                breakSkates(p.getId());
                continue;
            }
            double moved = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
            if (moved > 0.04) {
                boolean onIce = IceSkates.isOnIce(level, p);
                boolean onSnow = !onIce && IceSkates.isOnSnow(level, p);
                if (onIce || onSnow) {
                    recordSkates(level, p.getId(), p.getX(), p.getY(), p.getZ(), p.getYRot(),
                            moved, onIce, false, false, tick);
                } else {
                    breakSkates(p.getId());
                }
            }
        }
    }

    /** Records twin runner tracks for a Sled or Horse Sleigh. */
    public static void recordVehicle(SledEntity sled, double speed, double absSlipDeg) {
        Level level = sled.level();
        if (!(level instanceof ClientLevel)) return;
        long keyLeft = ((long) sled.getId() << 2) | 0L;
        long keyRight = ((long) sled.getId() << 2) | 1L;

        Surface surf = sled.effectSurface();
        boolean isSnow = surf == Surface.SNOW || surf == Surface.POWDER;
        boolean isIce = surf == Surface.ICE || surf == Surface.BLUE_ICE;
        if (!sled.effectGrounded() || speed < 0.02 || (!isSnow && !isIce)) {
            TRAIL.breakTrack(keyLeft);
            TRAIL.breakTrack(keyRight);
            return;
        }

        TrackTrail.SurfaceKind surfaceKind = isIce ? TrackTrail.SurfaceKind.ICE : TrackTrail.SurfaceKind.SNOW;
        boolean isSleigh = sled instanceof SleighEntity;
        TrackTrail.Style style = isSleigh ? TrackTrail.Style.SLEIGH_RUNNER : TrackTrail.Style.SLED_RUNNER;

        VehicleTuning tuning = sled.tuning();
        double halfLength = tuning.length() * 0.42;
        double halfWidth = tuning.width() * 0.48;
        double yawRad = Math.toRadians(sled.getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);

        // Subtle carved runner groove, gently widening when drifting sideways
        float driftFactor = (float) Math.min(1.0, Math.max(0.0, (absSlipDeg - 10.0) / 35.0));
        float baseHalfWidth = isSleigh ? 0.045f : 0.032f;
        float trackHalfWidth = baseHalfWidth + driftFactor * (isSleigh ? 0.028f : 0.030f);
        float intensity = 1.0f + driftFactor * 0.22f;

        double lx = sled.getX() - fx * halfLength - rx * halfWidth;
        double lz = sled.getZ() - fz * halfLength - rz * halfWidth;
        double rxPos = sled.getX() - fx * halfLength + rx * halfWidth;
        double rzPos = sled.getZ() - fz * halfLength + rz * halfWidth;

        long tick = level.getGameTime();
        recordPoint(level, keyLeft, lx, sled.getY(), lz, trackHalfWidth, surfaceKind, style, intensity, tick);
        recordPoint(level, keyRight, rxPos, sled.getY(), rzPos, trackHalfWidth, surfaceKind, style, intensity, tick);
    }

    /** Records crisp etched twin skate-blade lines for a player wearing Ice Skates. */
    public static void recordSkates(Level level, int entityId, double x, double y, double z, float yawDeg,
                                    double speed, boolean onIce, boolean hockeyStop, boolean powerCarve, long gameTick) {
        long keyLeft = ((long) entityId << 2) | 2L;
        long keyRight = ((long) entityId << 2) | 3L;
        if (speed < 0.03) {
            return;
        }
        TrackTrail.SurfaceKind surfaceKind = onIce ? TrackTrail.SurfaceKind.ICE : TrackTrail.SurfaceKind.SNOW;
        double yawRad = Math.toRadians(yawDeg);
        double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);

        // Subtle alternating stride separation (wider & sharper during Hockey Stops / Power-Carves)
        double strideSway = 0.035 * Math.sin(gameTick * 0.55) * Math.min(1.0, speed / 0.45);
        double bladeSep = 0.13 + Math.abs(strideSway);
        float halfWidth = hockeyStop ? 0.034f : (powerCarve ? 0.024f : 0.014f);
        float intensity = hockeyStop ? 1.25f : (powerCarve ? 1.15f : 1.0f);

        double lx = x - rx * bladeSep;
        double lz = z - rz * bladeSep;
        double rxPos = x + rx * bladeSep;
        double rzPos = z + rz * bladeSep;

        recordPoint(level, keyLeft, lx, y, lz, halfWidth, surfaceKind, TrackTrail.Style.SKATE_BLADE, intensity, gameTick);
        recordPoint(level, keyRight, rxPos, y, rzPos, halfWidth, surfaceKind, TrackTrail.Style.SKATE_BLADE, intensity, gameTick);
    }

    private static void recordPoint(Level level, long key, double x, double baseY, double z,
                                    float halfWidth, TrackTrail.SurfaceKind surfaceKind,
                                    TrackTrail.Style style, float intensity, long tick) {
        double y = surfaceY(level, x, baseY, z);
        if (Double.isNaN(y)) {
            TRAIL.breakTrack(key);
            return;
        }
        boolean exposed = level.canSeeSky(BlockPos.containing(x, y + 0.25, z));
        TRAIL.record(key, x, y + SURFACE_LIFT, z, halfWidth, surfaceKind, style, exposed, intensity, tick);
    }

    public static void breakSkates(int entityId) {
        TRAIL.breakTrack(((long) entityId << 2) | 2L);
        TRAIL.breakTrack(((long) entityId << 2) | 3L);
    }

    /** Records crisp parallel twin ski grooves for a player wearing Wooden Skis. */
    public static void recordSkis(Level level, int entityId, double x, double y, double z, float yawDeg,
                                  double speed, boolean carvingOrBrake, long gameTick) {
        long keyLeft = ((long) entityId << 3) | 4L;
        long keyRight = ((long) entityId << 3) | 5L;
        if (speed < 0.03) return;
        double yawRad = Math.toRadians(yawDeg);
        double rx = -Math.cos(yawRad), rz = -Math.sin(yawRad);
        double sep = 0.145;
        float halfWidth = carvingOrBrake ? 0.040f : 0.028f;
        float intensity = carvingOrBrake ? 1.22f : 1.0f;

        recordPoint(level, keyLeft, x - rx * sep, y, z - rz * sep, halfWidth,
                TrackTrail.SurfaceKind.SNOW, TrackTrail.Style.SKI_TRACK, intensity, gameTick);
        recordPoint(level, keyRight, x + rx * sep, y, z + rz * sep, halfWidth,
                TrackTrail.SurfaceKind.SNOW, TrackTrail.Style.SKI_TRACK, intensity, gameTick);
    }

    public static void breakSkis(int entityId) {
        TRAIL.breakTrack(((long) entityId << 3) | 4L);
        TRAIL.breakTrack(((long) entityId << 3) | 5L);
    }

    /** Renders all visible persistent snow & ice tracks in the {@code AFTER_TRANSLUCENT} stage. */
    public static void render(PoseStack poseStack, Camera camera) {
        if (TRAIL.size() == 0) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        Vec3 cam = camera.getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TRACK_TEXTURE));

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);
        PoseStack.Pose pose = poseStack.last();
        BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();

        for (TrackTrail.Segment seg : TRAIL.segments()) {
            double midX = (seg.x0 + seg.x1) * 0.5;
            double midY = (seg.y0 + seg.y1) * 0.5;
            double midZ = (seg.z0 + seg.z1) * 0.5;
            double ddx = midX - cam.x, ddy = midY - cam.y, ddz = midZ - cam.z;
            if (ddx * ddx + ddy * ddy + ddz * ddz > RENDER_RADIUS_SQR) continue;

            float fade = seg.alphaMultiplier();
            if (fade <= 0.01f) continue;

            int r, g, b;
            float baseAlpha;
            if (seg.surface == TrackTrail.SurfaceKind.ICE) {
                // Delicate bright frosted-white etched skate/runner scratch on ice
                r = 245;
                g = 252;
                b = 255;
                baseAlpha = seg.style == TrackTrail.Style.SKATE_BLADE ? 0.58f : 0.44f;
            } else {
                // Soft pale icy-blue recessed indent in snow (never dark or black)
                r = 212;
                g = 228;
                b = 246;
                baseAlpha = seg.style == TrackTrail.Style.SLEIGH_RUNNER ? 0.38f
                        : (seg.style == TrackTrail.Style.SLED_RUNNER ? 0.32f : 0.26f);
            }

            int alpha = Math.max(0, Math.min(255, Math.round(255f * Math.min(0.72f, baseAlpha * seg.intensity) * fade)));
            if (alpha <= 2) continue;
            int color = FastColor.ARGB32.color(alpha, r, g, b);

            // Sample light in the open air above the snow/ice surface so snow-layer blocks never return dark light=0
            lightPos.set((int) Math.floor(midX), (int) Math.floor(midY + 0.55), (int) Math.floor(midZ));
            int light = LevelRenderer.getLightColor(level, lightPos);
            if (light == 0) {
                lightPos.setY(lightPos.getY() + 1);
                light = LevelRenderer.getLightColor(level, lightPos);
            }

            float x0L = (float) (seg.x0 - seg.rx0), z0L = (float) (seg.z0 - seg.rz0);
            float x0R = (float) (seg.x0 + seg.rx0), z0R = (float) (seg.z0 + seg.rz0);
            float x1L = (float) (seg.x1 - seg.rx1), z1L = (float) (seg.z1 - seg.rz1);
            float x1R = (float) (seg.x1 + seg.rx1), z1R = (float) (seg.z1 + seg.rz1);
            float y0 = (float) seg.y0;
            float y1 = (float) seg.y1;

            // Upward-facing (+Y geometric normal) quad so sunlight and Iris shaders illuminate it brightly
            vc.addVertex(pose, x0L, y0, z0L).setColor(color).setUv(0f, 0f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0f, 1f, 0f);
            vc.addVertex(pose, x0R, y0, z0R).setColor(color).setUv(1f, 0f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0f, 1f, 0f);
            vc.addVertex(pose, x1R, y1, z1R).setColor(color).setUv(1f, 1f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0f, 1f, 0f);
            vc.addVertex(pose, x1L, y1, z1L).setColor(color).setUv(0f, 1f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0f, 1f, 0f);
        }

        poseStack.popPose();
        buffers.endBatch(RenderType.entityTranslucent(TRACK_TEXTURE));
    }

    /** Finds the visual top Y of the snow/ice surface directly under (x, baseY, z), or NaN when unsupported. */
    private static double surfaceY(Level level, double x, double baseY, double z) {
        return findSurfaceTopY(level, x, baseY, z, baseY - 0.75, baseY + 0.6, SUPPORT_PROBE);
    }

    private static boolean isSegmentSupported(ClientLevel level, TrackTrail.Segment seg, BlockPos.MutableBlockPos cursor) {
        double y0 = seg.y0 - SURFACE_LIFT;
        double y1 = seg.y1 - SURFACE_LIFT;
        if (!isPointSupported(level, seg.x0, y0, seg.z0, SUPPORT_TOLERANCE, SUPPORT_TOLERANCE, cursor)) {
            return false;
        }
        if (!isPointSupported(level, seg.x1, y1, seg.z1, SUPPORT_TOLERANCE, SUPPORT_TOLERANCE, cursor)) {
            return false;
        }
        double midX = (seg.x0 + seg.x1) * 0.5;
        double midZ = (seg.z0 + seg.z1) * 0.5;
        double minMid = Math.min(y0, y1) - 0.25;
        double maxMid = Math.max(y0, y1) + 0.15;
        return hasLoadedSurfaceInRange(level, midX, Math.max(y0, y1), midZ, minMid, maxMid, cursor);
    }

    private static boolean isPointSupported(ClientLevel level, double x, double trackSurfaceY, double z,
                                            double downTol, double upTol, BlockPos.MutableBlockPos cursor) {
        return hasLoadedSurfaceInRange(level, x, trackSurfaceY, z,
                trackSurfaceY - downTol, trackSurfaceY + upTol, cursor);
    }

    private static boolean hasLoadedSurfaceInRange(ClientLevel level, double x, double refY, double z,
                                                   double minY, double maxY, BlockPos.MutableBlockPos cursor) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (!level.hasChunk(bx >> 4, bz >> 4)) {
            return true;
        }
        return !Double.isNaN(findSurfaceTopY(level, x, refY, z, minY, maxY, cursor));
    }

    private static double findSurfaceTopY(Level level, double x, double refY, double z,
                                          double minY, double maxY, BlockPos.MutableBlockPos cursor) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int startY = (int) Math.floor(refY + 0.15);
        for (int dy = 0; dy >= -1; dy--) {
            cursor.set(bx, startY + dy, bz);
            double top = blockSurfaceTop(level, cursor);
            if (!Double.isNaN(top) && top >= minY && top <= maxY) {
                return top;
            }
        }
        return Double.NaN;
    }

    private static double blockSurfaceTop(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        int snowLayers = SnowIcePhysics.getSnowLayers(state);
        if (snowLayers > 0) {
            return pos.getY() + snowLayers * 0.125;
        }
        if (state.is(Blocks.POWDER_SNOW)) {
            return pos.getY() + 1.0;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (!shape.isEmpty()) {
            return pos.getY() + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }
}

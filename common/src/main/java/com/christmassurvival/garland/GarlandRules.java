package com.christmassurvival.garland;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Pure geometry, placement, cost, light-node, and raycast rules for draped garlands and hanging decor. */
public final class GarlandRules {
    public static final double MIN_SPAN_LENGTH = 0.5;
    public static final double MAX_SPAN_LENGTH = 24.0;
    public static final double MAX_ANCHOR_WALK_DISTANCE = 28.0;
    public static final float MIN_ORNAMENT_SPACING = 0.35f;

    private GarlandRules() {}

    public static boolean isValidSpan(Vec3 a, Vec3 b) {
        double dist = a.distanceTo(b);
        return dist >= MIN_SPAN_LENGTH && dist <= MAX_SPAN_LENGTH;
    }

    /** Survival cost matches wall placement 1:1 (1 item per block of span distance, minimum 1). */
    public static int itemCostForDistance(double dist) {
        return Math.max(1, (int) Math.round(dist));
    }

    public static float autoSagFor(Vec3 a, Vec3 b) {
        double dist = a.distanceTo(b);
        double sag = 0.28 + dist * 0.11;
        return (float) Math.max(0.30, Math.min(2.35, sag));
    }

    public static Vec3 sampleCatenary(Vec3 a, Vec3 b, float sag, float t) {
        double ct = Math.max(0.0, Math.min(1.0, t));
        double x = a.x + (b.x - a.x) * ct;
        double y = a.y + (b.y - a.y) * ct - Math.sin(ct * Math.PI) * sag;
        double z = a.z + (b.z - a.z) * ct;
        return new Vec3(x, y, z);
    }

    public static boolean canAnchorBlock(LevelReader level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getBlock() instanceof com.christmassurvival.block.GarlandLightNodeBlock) return false;
        if (state.isFaceSturdy(level, pos, face)) return true;
        return isPostOrFoliage(state) || !state.getCollisionShape(level, pos).isEmpty();
    }

    public static boolean canHangFromAbove(LevelReader level, BlockPos abovePos) {
        BlockState state = level.getBlockState(abovePos);
        if (state.isAir() || state.getBlock() instanceof com.christmassurvival.block.GarlandLightNodeBlock) return false;
        if (state.isFaceSturdy(level, abovePos, Direction.DOWN)) return true;
        if (net.minecraft.world.level.block.Block.canSupportCenter(level, abovePos, Direction.DOWN)) return true;
        return isPostOrFoliage(state);
    }

    private static boolean isPostOrFoliage(BlockState state) {
        return state.is(BlockTags.LEAVES) || isPostBlock(state);
    }

    public static boolean isPostBlock(BlockState state) {
        return state.is(BlockTags.FENCES)
                || state.is(BlockTags.WALLS)
                || state.getBlock() instanceof FenceBlock
                || state.getBlock() instanceof WallBlock
                || state.getBlock() instanceof ChainBlock
                || state.getBlock() instanceof IronBarsBlock
                || state.is(Blocks.CHAIN)
                || state.is(Blocks.IRON_BARS);
    }

    /** Snaps anchor points cleanly to fence/post centers, tucked foliage, ceiling undersides, or flush wall faces. */
    public static Vec3 computeAnchorPoint(BlockPos pos, BlockState state, Direction face, float layerYOffset) {
        double cx = pos.getX() + 0.5;
        double cz = pos.getZ() + 0.5;
        if (isPostBlock(state)) {
            return new Vec3(cx, pos.getY() + 0.80 + layerYOffset, cz);
        }
        if (state.is(BlockTags.LEAVES)) {
            if (face == Direction.DOWN) {
                return new Vec3(cx, pos.getY() + 0.04 - layerYOffset * 0.4, cz);
            }
            if (face == Direction.UP) {
                return new Vec3(cx, pos.getY() + 0.96 + layerYOffset * 0.4, cz);
            }
            return new Vec3(
                    cx + face.getStepX() * 0.46,
                    pos.getY() + 0.78 + layerYOffset,
                    cz + face.getStepZ() * 0.46
            );
        }
        if (face == Direction.DOWN) {
            return new Vec3(cx, pos.getY() - 0.04 - layerYOffset * 0.5, cz);
        }
        if (face == Direction.UP) {
            return new Vec3(cx, pos.getY() + 1.03 + layerYOffset * 0.4, cz);
        }
        return new Vec3(
                cx + face.getStepX() * 0.50,
                pos.getY() + 0.78 + layerYOffset,
                cz + face.getStepZ() * 0.50
        );
    }

    /** Infers the clicked block face (or null for post-centered anchors) from a stored anchor position. */
    @Nullable
    public static Direction inferAnchorFace(BlockPos pos, Vec3 anchor) {
        double dx = anchor.x - (pos.getX() + 0.5);
        double dy = anchor.y - (pos.getY() + 0.5);
        double dz = anchor.z - (pos.getZ() + 0.5);
        double ax = Math.abs(dx);
        double ay = Math.abs(dy);
        double az = Math.abs(dz);
        if (Math.max(ax, Math.max(ay, az)) < 0.38) {
            return null;
        }
        if (ax >= ay && ax >= az) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        if (az >= ax && az >= ay) {
            return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
        }
        return dy >= 0 ? Direction.UP : Direction.DOWN;
    }

    /** Picks evenly spaced candidate BlockPos points (~every 4 blocks) along a draped light curve. */
    public static List<BlockPos> sampleLightNodePositions(Vec3 a, Vec3 b, float sag) {
        double dist = a.distanceTo(b);
        int count = Math.max(1, (int) Math.floor(dist / 4.0) + 1);
        Set<BlockPos> set = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) {
            float t = count == 1 ? 0.5f : (0.15f + 0.70f * (i / (float) (count - 1)));
            Vec3 p = sampleCatenary(a, b, sag, t);
            set.add(BlockPos.containing(p.x, p.y, p.z));
        }
        return new ArrayList<>(set);
    }

    public record RayHit(double rayDist, double segT, double perpDist) {}

    /** Closest distance between a ray [0..maxRayDist] and a finite segment [segA..segB]. */
    @Nullable
    public static RayHit raySegmentDistance(Vec3 rayOrigin, Vec3 rayDir, double maxRayDist,
                                            Vec3 segA, Vec3 segB, double maxRadius) {
        Vec3 u = rayDir;
        Vec3 v = segB.subtract(segA);
        Vec3 w = rayOrigin.subtract(segA);
        double a = u.dot(u);
        double b = u.dot(v);
        double c = v.dot(v);
        double d = u.dot(w);
        double e = v.dot(w);
        double denom = a * c - b * b;

        double sc;
        double tc;
        if (denom < 1e-8) {
            sc = 0.0;
            tc = c > 1e-8 ? Math.max(0.0, Math.min(1.0, e / c)) : 0.0;
        } else {
            sc = (b * e - c * d) / denom;
            tc = (a * e - b * d) / denom;
            if (sc < 0.0) {
                sc = 0.0;
                tc = c > 1e-8 ? Math.max(0.0, Math.min(1.0, e / c)) : 0.0;
            } else if (sc > maxRayDist) {
                sc = maxRayDist;
                tc = c > 1e-8 ? Math.max(0.0, Math.min(1.0, (e + b * sc) / c)) : 0.0;
            }
            if (tc < 0.0) {
                tc = 0.0;
                sc = Math.max(0.0, Math.min(maxRayDist, -d / a));
            } else if (tc > 1.0) {
                tc = 1.0;
                sc = Math.max(0.0, Math.min(maxRayDist, (b - d) / a));
            }
        }
        Vec3 pRay = rayOrigin.add(u.scale(sc));
        Vec3 pSeg = segA.add(v.scale(tc));
        double perp = pRay.distanceTo(pSeg);
        if (perp > maxRadius) return null;
        return new RayHit(sc, tc, perp);
    }

    /** Distance along ray to sphere center if intersected within maxRayDist, else -1. */
    public static double raySphereDistance(Vec3 rayOrigin, Vec3 rayDir, double maxRayDist, Vec3 center, double radius) {
        Vec3 m = rayOrigin.subtract(center);
        double b = m.dot(rayDir);
        double c = m.dot(m) - radius * radius;
        if (c > 0.0 && b > 0.0) return -1.0;
        double discr = b * b - c;
        if (discr < 0.0) return -1.0;
        double t = -b - Math.sqrt(discr);
        if (t < 0.0) t = 0.0;
        return t <= maxRayDist ? t : -1.0;
    }
}

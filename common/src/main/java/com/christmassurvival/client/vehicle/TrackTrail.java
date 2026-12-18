package com.christmassurvival.client.vehicle;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Pure data model & lifecycle manager for persistent snow and ice tracks left by Ice Skates, Sleds, and Horse
 * Sleighs. Segments last one full Minecraft day (24,000 ticks) in clear weather and fade dramatically faster
 * when exposed to snowfall or blizzards. Pure Java, fully unit-testable.
 */
public final class TrackTrail {
    /** 1 full Minecraft game day = 24,000 ticks (20 real-world minutes) in clear weather. */
    public static final float FULL_GAME_DAY_TICKS = 24_000f;
    public static final int MAX_SEGMENTS = 6_000;
    public static final double MIN_SEGMENT_LENGTH = 0.25;
    public static final double MAX_BRIDGE_DISTANCE = 2.5;
    private static final long MAX_ANCHOR_GAP_TICKS = 6L;

    public enum SurfaceKind {
        SNOW,
        ICE
    }

    public enum Style {
        SLED_RUNNER,
        SLEIGH_RUNNER,
        SKATE_BLADE,
        SKI_TRACK
    }

    public static final class Segment {
        public final double x0, y0, z0, x1, y1, z1;
        public final float rx0, rz0, rx1, rz1;
        public final SurfaceKind surface;
        public final Style style;
        public final boolean exposedToSky;
        public final float intensity;
        public final float maxAge;
        public float age;

        Segment(double x0, double y0, double z0, double x1, double y1, double z1,
                float rx0, float rz0, float rx1, float rz1,
                SurfaceKind surface, Style style, boolean exposedToSky, float intensity, float maxAge) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.rx0 = rx0;
            this.rz0 = rz0;
            this.rx1 = rx1;
            this.rz1 = rz1;
            this.surface = surface;
            this.style = style;
            this.exposedToSky = exposedToSky;
            this.intensity = intensity;
            this.maxAge = maxAge;
        }

        public float alphaMultiplier() {
            return fadeAlpha(age, maxAge);
        }
    }

    private static final class Anchor {
        double x, y, z;
        float rx, rz;
        boolean hasPrevWidth;
        SurfaceKind surface;
        long tick;

        Anchor(double x, double y, double z, SurfaceKind surface, long tick) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.surface = surface;
            this.tick = tick;
        }
    }

    private final Deque<Segment> segments = new ArrayDeque<>();
    private final Map<Long, Anchor> anchors = new HashMap<>();

    /**
     * Decay rate (age-units per tick) for a track segment.
     * Clear weather or sheltered tracks decay at 1.0/tick (lasting 1 full Minecraft day = 24,000 ticks).
     * Exposed tracks fade up to ~5x faster in steady snowfall and up to ~14x faster in heavy blizzards.
     */
    public static float decayRate(float rainLevel, float snowRate, float blizzardIntensity, boolean exposedToSky) {
        if (!exposedToSky) return 1.0f;
        float rain = clamp01(rainLevel);
        float snow = clamp01(snowRate);
        float blizzard = clamp01(blizzardIntensity);
        float effectiveSnow = Math.max(rain, Math.max(snow, blizzard));
        if (effectiveSnow < 0.05f && blizzard < 0.05f) return 1.0f;
        return 1.0f + effectiveSnow * 4.0f + blizzard * 9.0f;
    }

    /** Smooth opacity multiplier [0..1]: crisp for the first 72% of life, quadratic fade-out over the last 28%. */
    public static float fadeAlpha(float age, float maxAge) {
        if (maxAge <= 0f || age >= maxAge) return 0f;
        float frac = Math.max(0f, age / maxAge);
        if (frac <= 0.72f) return 1.0f;
        float remaining = (1.0f - frac) / 0.28f;
        return remaining * remaining;
    }

    /**
     * Appends a track point for a named runner/blade key ({@code trackKey}). Consecutive points form miter-joined
     * continuous ribbons; gaps in time, airborne jumps, or surface changes break cleanly into a new ribbon.
     */
    public void record(long trackKey, double x, double y, double z, float halfWidth,
                       SurfaceKind surface, Style style, boolean exposedToSky, float intensity, long gameTick) {
        Anchor a = anchors.get(trackKey);
        if (a == null || gameTick - a.tick > MAX_ANCHOR_GAP_TICKS || gameTick < a.tick || a.surface != surface) {
            anchors.put(trackKey, new Anchor(x, y, z, surface, gameTick));
            return;
        }
        double dx = x - a.x;
        double dy = y - a.y;
        double dz = z - a.z;
        double horiz = Math.hypot(dx, dz);
        if (horiz < MIN_SEGMENT_LENGTH) {
            return;
        }
        if (horiz > MAX_BRIDGE_DISTANCE || Math.abs(dy) > 1.35) {
            anchors.put(trackKey, new Anchor(x, y, z, surface, gameTick));
            return;
        }

        // Perpendicular horizontal vector scaled by halfWidth for ribbon edges
        float nx = (float) (-dz / horiz) * halfWidth;
        float nz = (float) (dx / horiz) * halfWidth;
        float rx0 = a.hasPrevWidth ? a.rx : nx;
        float rz0 = a.hasPrevWidth ? a.rz : nz;

        // Avoid twisted ribbons on sudden 180-degree reversals
        if (rx0 * nx + rz0 * nz < 0f) {
            rx0 = nx;
            rz0 = nz;
        }

        segments.addLast(new Segment(
                a.x, a.y, a.z, x, y, z,
                rx0, rz0, nx, nz,
                surface, style, exposedToSky, intensity, FULL_GAME_DAY_TICKS
        ));
        while (segments.size() > MAX_SEGMENTS) {
            segments.removeFirst();
        }

        a.x = x;
        a.y = y;
        a.z = z;
        a.rx = nx;
        a.rz = nz;
        a.hasPrevWidth = true;
        a.tick = gameTick;
    }

    /** Breaks an active ribbon (e.g., when a sled jumps or leaves snow/ice). */
    public void breakTrack(long trackKey) {
        anchors.remove(trackKey);
    }

    /** Advances aging for all active track segments based on current snowfall & blizzard intensity and prunes expired ones. */
    public void tick(float rainLevel, float snowRate, float blizzardIntensity, long gameTick) {
        float openDecay = decayRate(rainLevel, snowRate, blizzardIntensity, true);
        Iterator<Segment> it = segments.iterator();
        while (it.hasNext()) {
            Segment seg = it.next();
            seg.age += seg.exposedToSky ? openDecay : 1.0f;
            if (seg.age >= seg.maxAge) {
                it.remove();
            }
        }
        if (gameTick % 100 == 0 && !anchors.isEmpty()) {
            anchors.values().removeIf(a -> gameTick - a.tick > MAX_ANCHOR_GAP_TICKS * 4 || gameTick < a.tick);
        }
    }

    /** Removes track segments whose supporting snow or ice surface no longer exists (e.g. broken or thawed blocks). */
    public int pruneUnsupported(Predicate<Segment> isSupported) {
        int removed = 0;
        Iterator<Segment> it = segments.iterator();
        while (it.hasNext()) {
            if (!isSupported.test(it.next())) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    public Iterable<Segment> segments() {
        return segments;
    }

    public int size() {
        return segments.size();
    }

    public void clear() {
        segments.clear();
        anchors.clear();
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}

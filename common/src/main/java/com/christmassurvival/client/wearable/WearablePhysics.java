package com.christmassurvival.client.wearable;

import com.christmassurvival.season.ChristmasSeason;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-entity springs for swinging wearable parts. Driven by the wearer's movement in its own frame,
 * body turning, and the blizzard wind. Stepped once per entity tick, interpolated per frame.
 */
public final class WearablePhysics {
    private static final Int2ObjectMap<State> STATES = new Int2ObjectOpenHashMap<>();
    private static Level lastLevel;
    private static long lastPrune;

    private WearablePhysics() {}

    private static final class State {
        int lastTick = Integer.MIN_VALUE;
        float lastYaw;
        long lastSeen;
        float forward, side, vertical, windForward, windSide, yawDelta, pendingTicks = 1f;
        final Map<String, Springs> chains = new HashMap<>();
    }

    /** Pitch and roll chains of one swinging part, and the entity tick they were last stepped for. */
    private static final class Springs {
        final WearableSpring.Chain[] axes;
        int steppedTick = Integer.MIN_VALUE;

        Springs(int segments) {
            axes = new WearableSpring.Chain[]{new WearableSpring.Chain(segments, 1.3f), new WearableSpring.Chain(segments, 0.9f)};
        }
    }

    public static void apply(LivingEntity entity, WearableModel model, float partialTick) {
        apply(entity, model.spec.id(), model.springs(), partialTick);
    }

    public static void apply(LivingEntity entity, String modelId, java.util.List<WearableModel.Spring> modelSprings, float partialTick) {
        if (modelSprings.isEmpty()) return;
        State st = state(entity);
        int index = 0;
        for (WearableModel.Spring spring : modelSprings) {
            String key = modelId + "#" + index++;
            int n = spring.segments().length;
            Springs springs = st.chains.computeIfAbsent(key, k -> new Springs(n));
            WearableSpring.Chain[] axes = springs.axes;
            if (springs.steppedTick != st.lastTick) {
                springs.steppedTick = st.lastTick;
                step(spring.role(), st, axes);
            }
            ModelPart[] segs = spring.segments();
            for (int i = 0; i < segs.length; i++) {
                segs[i].xRot += axes[0].segment(i).angle(partialTick);
                segs[i].zRot += axes[1].segment(i).angle(partialTick);
            }
        }
    }

    /** Call once per rendered entity before {@link #apply}: advances its inputs when a new tick arrived. */
    public static void beginEntity(LivingEntity entity) {
        State st = state(entity);
        if (st.lastTick == entity.tickCount) return;
        float ticks = st.lastTick == Integer.MIN_VALUE ? 1f : Mth.clamp(entity.tickCount - st.lastTick, 1, 20);
        float yaw = entity.yBodyRot;
        st.yawDelta = st.lastTick == Integer.MIN_VALUE ? 0f : Mth.wrapDegrees(yaw - st.lastYaw) * Mth.DEG_TO_RAD / ticks;
        st.lastYaw = yaw;
        float rad = yaw * Mth.DEG_TO_RAD;
        float fx = -Mth.sin(rad), fz = Mth.cos(rad);          // facing direction in world space
        Vec3 v = entity.getDeltaMovement();
        st.forward = (float) (v.x * fx + v.z * fz);
        st.side = (float) (v.x * fz - v.z * fx);
        st.vertical = (float) v.y;
        float wind = ChristmasSeason.getClientWindIntensity() * ChristmasSeason.getClientOutdoorExposure();
        float wx = ChristmasSeason.getClientWindDirX() * wind, wz = ChristmasSeason.getClientWindDirZ() * wind;
        st.windForward = wx * fx + wz * fz;
        st.windSide = wx * fz - wz * fx;
        st.pendingTicks = ticks;
        st.lastTick = entity.tickCount;
    }

    private static void step(String role, State st, WearableSpring.Chain[] axes) {
        float ticks = st.pendingTicks;
        boolean upward = role.equals("tip") || role.equals("ear");
        float sign = upward ? -1f : 1f;
        float gain = switch (role) {
            case "cape" -> 2.4f;
            case "tail" -> 2.8f;
            case "sack" -> 1.0f;
            case "ear" -> 1.6f;
            default -> 1.8f;
        };
        float windGain = role.equals("tail") || role.equals("cape") ? 0.9f : 0.35f;
        float pitchTarget = sign * (gain * st.forward - windGain * st.windForward);
        float rollTarget = sign * (gain * st.side - windGain * st.windSide);
        if (role.equals("cape") || role.equals("tail")) pitchTarget = Math.max(pitchTarget, -0.05f);
        float lift = -st.vertical * 0.6f * sign;
        // gusty flutter for wind-blown parts
        float flutter = (role.equals("tail") || role.equals("cape"))
                ? (float) Math.sin(st.lastTick * 0.9f) * 0.04f * Math.abs(st.windForward + st.windSide) : 0f;
        axes[0].step(pitchTarget, lift + flutter, ticks);
        axes[1].step(rollTarget, -st.yawDelta * 0.35f * sign, ticks);
    }

    private static State state(LivingEntity entity) {
        Level level = entity.level();
        long now = level.getGameTime();
        if (level != lastLevel) {
            STATES.clear();
            lastLevel = level;
        }
        if (now - lastPrune > 100) {
            lastPrune = now;
            STATES.int2ObjectEntrySet().removeIf(e -> now - e.getValue().lastSeen > 100);
        }
        State st = STATES.computeIfAbsent(entity.getId(), id -> new State());
        st.lastSeen = now;
        return st;
    }

    public static void clear() {
        STATES.clear();
        lastLevel = null;
    }
}

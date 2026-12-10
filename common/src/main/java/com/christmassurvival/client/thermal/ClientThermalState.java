package com.christmassurvival.client.thermal;

import com.christmassurvival.network.SyncFrozenMobPayload;
import com.christmassurvival.network.SyncThermalStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side thermal state for the local player and nearby mobs.
 */
public final class ClientThermalState {
    private static float targetFrost;
    /** Which way frost went at the last sync that changed it: 1 freezing, -1 thawing, 0 none. */
    private static int frostDirection;

    public static int frostDirection() {
        return frostDirection;
    }
    private static float targetHearthGlow;
    private static float targetSoaked;

    private static float smoothFrost;
    private static float smoothHearthGlow;
    private static float smoothSoaked;

    private static final Map<Integer, MobVisual> MOB_VISUALS = new ConcurrentHashMap<>();

    public record MobVisual(float frost, boolean crystallized) {}

    private ClientThermalState() {}

    public static void applyPlayerSync(SyncThermalStatePayload payload) {
        if (payload.frost() <= 0f) frostDirection = 0;
        else if (payload.frost() > targetFrost + 0.01f) frostDirection = 1;
        else if (payload.frost() < targetFrost - 0.01f) frostDirection = -1;
        targetFrost = payload.frost();
        targetHearthGlow = payload.hearthGlow();
        targetSoaked = payload.soaked();
    }

    public static void applyMobSync(SyncFrozenMobPayload payload) {
        if (!payload.crystallized() && payload.frost() < 20f) {
            MOB_VISUALS.remove(payload.entityId());
        } else {
            MOB_VISUALS.put(payload.entityId(), new MobVisual(payload.frost(), payload.crystallized()));
        }
    }

    public static void onClientTick() {
        smoothFrost += (targetFrost - smoothFrost) * 0.25f;
        smoothHearthGlow += (targetHearthGlow - smoothHearthGlow) * 0.25f;
        smoothSoaked += (targetSoaked - smoothSoaked) * 0.25f;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            MOB_VISUALS.clear();
            return;
        }
        if (mc.level.getGameTime() % 20L == 0L) {
            Iterator<Integer> it = MOB_VISUALS.keySet().iterator();
            while (it.hasNext()) {
                int id = it.next();
                Entity e = mc.level.getEntity(id);
                if (e == null || !e.isAlive()) {
                    it.remove();
                }
            }
        }
    }

    public static float frost() {
        return smoothFrost;
    }

    public static float hearthGlow() {
        return smoothHearthGlow;
    }

    public static float soaked() {
        return smoothSoaked;
    }

    public static Map<Integer, MobVisual> mobVisuals() {
        return MOB_VISUALS;
    }

    public static void clear() {
        targetFrost = 0f;
        targetHearthGlow = 0f;
        targetSoaked = 0f;
        smoothFrost = 0f;
        smoothHearthGlow = 0f;
        smoothSoaked = 0f;
        MOB_VISUALS.clear();
    }
}

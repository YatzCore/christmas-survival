package com.christmassurvival.block;

import net.minecraft.server.level.ServerPlayer;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Bridges LivingEntityMixin.stopSleeping (before sleepingPos clears) to DeliveryManager.onPlayerWakeUp. */
public final class PechSleepTracker {
    private static final Set<UUID> WOKE_ON_LIT_PECH = ConcurrentHashMap.newKeySet();

    private PechSleepTracker() {}

    public static void markLitPechWake(ServerPlayer player) {
        if (player != null) {
            WOKE_ON_LIT_PECH.add(player.getUUID());
        }
    }

    public static boolean consumeLitPechWake(ServerPlayer player) {
        return player != null && WOKE_ON_LIT_PECH.remove(player.getUUID());
    }

    public static void clear() {
        WOKE_ON_LIT_PECH.clear();
    }
}

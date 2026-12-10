package com.christmassurvival.food;

import com.christmassurvival.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks recently eaten pryaniki so drinking Samovar Tea grants a cozy tea-and-spice bonus. */
public final class SamovarTeaBonus {
    public static final long BONUS_WINDOW_TICKS = 200L; // 10 seconds
    private static final Map<UUID, Long> LAST_PRYANIK_TICK = new ConcurrentHashMap<>();

    private SamovarTeaBonus() {}

    public static void recordPryanikEaten(ServerPlayer player, long gameTime) {
        if (player != null) {
            LAST_PRYANIK_TICK.put(player.getUUID(), gameTime);
        }
    }

    public static boolean hasPryanikBonus(ServerPlayer player, long gameTime) {
        if (player == null) return false;
        if (ModItems.PRYANIKI != null && player.getOffhandItem().is(ModItems.PRYANIKI.get())) {
            return true;
        }
        Long last = LAST_PRYANIK_TICK.get(player.getUUID());
        return last != null && (gameTime - last) <= BONUS_WINDOW_TICKS;
    }

    public static void onLeave(ServerPlayer player) {
        if (player != null) LAST_PRYANIK_TICK.remove(player.getUUID());
    }

    public static void clear() {
        LAST_PRYANIK_TICK.clear();
    }
}

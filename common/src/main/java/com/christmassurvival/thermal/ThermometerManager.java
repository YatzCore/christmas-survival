package com.christmassurvival.thermal;

import com.christmassurvival.network.SyncAirTempPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every player's pocket thermometer, once a second: it creeps toward the air around them (see
 * {@link AirTemperature#lag}) while it is anywhere on them, and the reading goes to the client while it is worn or
 * held. A trip through a portal or a long teleport sets it straight to the new air.
 */
public final class ThermometerManager {
    private ThermometerManager() {}

    private static final class Pocket {
        float c = Float.NaN;
        ResourceKey<Level> dim;
        BlockPos pos;
    }

    private static final Map<UUID, Pocket> POCKETS = new ConcurrentHashMap<>();
    /** Moved farther than this in a second: a teleport, not a walk. */
    private static final int JUMP_BLOCKS = 48;

    public static boolean carries(ServerPlayer player) {
        if (ModWearables.THERMOMETER == null) return false;
        var item = ModWearables.THERMOMETER.get();
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item) || WearableQuery.wears(player, item);
    }

    private static boolean hasOne(ServerPlayer player) {
        var item = ModWearables.THERMOMETER.get();
        return carries(player) || player.getInventory().contains(s -> s.is(item));
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0 || ModWearables.THERMOMETER == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || !hasOne(player)) {
                    POCKETS.remove(player.getUUID());
                    continue;
                }
                Pocket p = POCKETS.computeIfAbsent(player.getUUID(), k -> new Pocket());
                BlockPos head = player.blockPosition().above();
                AirTemperature.Reading air = AirTemperature.at(level, head);
                boolean jumped = p.dim != level.dimension() || p.pos == null || p.pos.distManhattan(head) > JUMP_BLOCKS;
                p.c = jumped ? air.c() : AirTemperature.lag(p.c, air.c(), 1f);
                p.dim = level.dimension();
                p.pos = head;
                if (carries(player)) {
                    Services.PLATFORM.sendToPlayer(player, new SyncAirTempPayload(p.c, air.c(), air.source().ordinal()));
                }
            }
        }
    }

    public static void onLeave(ServerPlayer player) {
        POCKETS.remove(player.getUUID());
    }

    public static void clear() {
        POCKETS.clear();
    }
}

package com.christmassurvival.lights;

import com.christmassurvival.network.SyncLightGroupsPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Sends garland controller groups to clients (public form only). */
public final class LightNetwork {
    private LightNetwork() {}

    public static void broadcast(MinecraftServer server, LightGroup group) {
        SyncLightGroupsPayload payload = new SyncLightGroupsPayload(List.of(group.save(false)), false);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Services.PLATFORM.sendToPlayer(p, payload);
        }
    }

    public static void send(ServerPlayer player, LightGroup group) {
        Services.PLATFORM.sendToPlayer(player, new SyncLightGroupsPayload(List.of(group.save(false)), false));
    }

    public static void syncAll(ServerPlayer player) {
        List<CompoundTag> all = new ArrayList<>();
        for (LightGroup g : LightGroupsSavedData.get(player.server).all()) all.add(g.save(false));
        Services.PLATFORM.sendToPlayer(player, new SyncLightGroupsPayload(all, true));
    }
}

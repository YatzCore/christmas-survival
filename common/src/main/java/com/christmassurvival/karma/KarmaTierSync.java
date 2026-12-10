package com.christmassurvival.karma;

import com.christmassurvival.network.SyncKarmaTiersPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps every client's copy of online players' karma tiers current (wearable halo/smudge, hat trim, badge icon). */
public final class KarmaTierSync {
    private static final Map<UUID, KarmaTier> LAST_SENT = new ConcurrentHashMap<>();

    private KarmaTierSync() {}

    /** On login: the joiner gets everyone's tier; everyone else learns the joiner's. */
    public static void onJoin(ServerPlayer joiner) {
        Map<UUID, Byte> all = new HashMap<>();
        for (ServerPlayer p : joiner.server.getPlayerList().getPlayers()) {
            KarmaTier tier = KarmaManager.getRecord(p).getTier();
            LAST_SENT.put(p.getUUID(), tier);
            all.put(p.getUUID(), (byte) tier.ordinal());
        }
        Services.PLATFORM.sendToPlayer(joiner, new SyncKarmaTiersPayload(all, true));
        KarmaTier own = LAST_SENT.get(joiner.getUUID());
        if (own != null) broadcast(joiner, own);
    }

    public static void onLeave(ServerPlayer player) {
        LAST_SENT.remove(player.getUUID());
    }

    /** Call after any score change; broadcasts only if the player's tier actually changed. */
    public static void onScoreChanged(ServerPlayer player) {
        KarmaTier tier = KarmaManager.getRecord(player).getTier();
        if (LAST_SENT.put(player.getUUID(), tier) != tier) broadcast(player, tier);
    }

    private static void broadcast(ServerPlayer player, KarmaTier tier) {
        Services.PLATFORM.sendToAll(player.server,
                new SyncKarmaTiersPayload(Map.of(player.getUUID(), (byte) tier.ordinal()), false));
    }

    public static void clear() {
        LAST_SENT.clear();
    }
}

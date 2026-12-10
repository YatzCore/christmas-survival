package com.christmassurvival.client;

import com.christmassurvival.karma.KarmaTier;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Every player's karma tier as last synced by the server (for wearable visuals and the badge icon). */
public final class KarmaTiersClient {
    private static final Map<UUID, KarmaTier> TIERS = new ConcurrentHashMap<>();

    private KarmaTiersClient() {}

    public static KarmaTier get(@Nullable UUID player) {
        if (player == null) return KarmaTier.NEUTRAL;
        return TIERS.getOrDefault(player, KarmaTier.NEUTRAL);
    }

    public static void apply(Map<UUID, KarmaTier> tiers, boolean full) {
        if (full) TIERS.clear();
        TIERS.putAll(tiers);
    }

    public static void clear() {
        TIERS.clear();
    }
}

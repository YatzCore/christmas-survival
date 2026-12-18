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
        if (own != null) {
            broadcast(joiner, own);
            awardTierAdvancements(joiner, own);
        }
        if (com.christmassurvival.config.ModConfig.get().giveAlmanacOnFirstJoin
                && com.christmassurvival.registry.ModItems.WINTER_ALMANAC != null) {
            NaughtyListSavedData saved = NaughtyListSavedData.get(joiner.server);
            PlayerKarmaRecord rec = saved.getOrCreate(joiner.getUUID());
            if (!rec.hasReceivedAlmanac()) {
                rec.setHasReceivedAlmanac(true);
                saved.setDirty();
                net.minecraft.world.item.ItemStack book = new net.minecraft.world.item.ItemStack(com.christmassurvival.registry.ModItems.WINTER_ALMANAC.get());
                if (!joiner.getInventory().add(book)) {
                    joiner.drop(book, false);
                }
            }
        }
    }

    public static void onLeave(ServerPlayer player) {
        LAST_SENT.remove(player.getUUID());
    }

    /** Call after any score change; broadcasts only if the player's tier actually changed. */
    public static void onScoreChanged(ServerPlayer player) {
        KarmaTier tier = KarmaManager.getRecord(player).getTier();
        if (LAST_SENT.put(player.getUUID(), tier) != tier) broadcast(player, tier);
        awardTierAdvancements(player, tier);
    }

    private static void awardTierAdvancements(ServerPlayer player, KarmaTier tier) {
        if (tier == KarmaTier.NICE || tier == KarmaTier.SAINT) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.TIER_NICE);
        }
        if (tier == KarmaTier.SAINT) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.TIER_SAINT);
        }
        if (tier == KarmaTier.NAUGHTY || tier == KarmaTier.WAR_CRIMINAL) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.TIER_NAUGHTY);
        }
        if (tier == KarmaTier.WAR_CRIMINAL) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.TIER_WAR_CRIMINAL);
        }
    }

    private static void broadcast(ServerPlayer player, KarmaTier tier) {
        Services.PLATFORM.sendToAll(player.server,
                new SyncKarmaTiersPayload(Map.of(player.getUUID(), (byte) tier.ordinal()), false));
    }

    public static void clear() {
        LAST_SENT.clear();
    }
}

package com.christmassurvival.chat;

import net.minecraft.server.level.ServerPlayer;

/**
 * Server-thread entry point for player chat triggers.
 * Wired from Fabric {@code ServerMessageEvents.CHAT_MESSAGE} and NeoForge {@code ServerChatEvent}.
 */
public final class ChatHooks {
    private ChatHooks() {}

    public static void onChat(ServerPlayer player, String raw) {
        if (player == null || raw == null || player.isSpectator()) return;
        // Phase 1 YolkaShow and Phase 6 MorozVisitManager hook in here
        com.christmassurvival.lights.YolkaShow.onPlayerChat(player, raw);
        com.christmassurvival.season.MorozVisitManager.onPlayerChat(player, raw);
    }
}

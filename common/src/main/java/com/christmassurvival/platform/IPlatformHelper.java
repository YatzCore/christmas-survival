package com.christmassurvival.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;

import java.nio.file.Path;

public interface IPlatformHelper {
    String getPlatformName();

    boolean isClient();

    Path getConfigDir();

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    void sendToServer(CustomPacketPayload payload);

    CreativeModeTab.Builder createCreativeTabBuilder();

    boolean isModLoaded(String modId);

    void sendToAll(MinecraftServer server, CustomPacketPayload payload);
}

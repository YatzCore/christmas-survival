package com.christmassurvival.client.config;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Opens the settings screen from a key (default O) or the client command {@code /christmasconfig}. */
public final class ConfigScreenOpener {
    private ConfigScreenOpener() {}

    public static final KeyMapping OPEN_CONFIG = new KeyMapping("key.christmassurvival.open_config",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.christmassurvival");

    /** Set by the command; the chat screen closes as the command runs, so the screen opens on the next tick. */
    private static volatile boolean pending;

    public static void requestOpen() {
        pending = true;
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (mc.player.tickCount % 40 == 0) com.christmassurvival.client.shader.ShaderPackLights.logAssignedIds();
            String pack = com.christmassurvival.client.shader.ShaderPackLights.takePendingMessage();
            if (pack != null) {
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "message.christmassurvival.shader_lights_on", pack).withStyle(net.minecraft.ChatFormatting.GOLD), false);
            }
        }
        if (pending) {
            pending = false;
            mc.setScreen(new ModConfigScreen(mc.screen));
            return;
        }
        while (OPEN_CONFIG.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new ModConfigScreen(null));
        }
    }
}

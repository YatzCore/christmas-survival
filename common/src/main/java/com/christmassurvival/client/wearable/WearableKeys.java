package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.platform.InputConstants;
import com.christmassurvival.network.OpenSackPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.WearableQuery;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Wearable key bindings (registered by each loader); polled once per client tick. */
public final class WearableKeys {
    private WearableKeys() {}

    public static final KeyMapping OPEN_SACK = new KeyMapping("key.christmassurvival.open_sack",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.christmassurvival");

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN_SACK.consumeClick()) {
            if (mc.player != null && mc.screen == null && !mc.player.isSpectator()
                    && WearableQuery.wears(mc.player, ModWearables.SANTAS_SACK)) {
                Services.PLATFORM.sendToServer(OpenSackPayload.INSTANCE);
            }
        }
    }
}

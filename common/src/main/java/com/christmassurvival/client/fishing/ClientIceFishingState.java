package com.christmassurvival.client.fishing;

import com.christmassurvival.network.IceFishingReelPayload;
import com.christmassurvival.network.SyncIceFishingPayload;
import com.christmassurvival.platform.Services;
import net.minecraft.client.Minecraft;

/**
 * Client-side state for active winter ice fishing and Trophy Tug-of-War input polling.
 */
public final class ClientIceFishingState {
    private static SyncIceFishingPayload current = SyncIceFishingPayload.NONE;
    private static boolean lastSentReeling = false;
    private static boolean syncedTugState = false;

    private ClientIceFishingState() {}

    public static SyncIceFishingPayload get() {
        return current;
    }

    public static void update(SyncIceFishingPayload payload) {
        current = payload != null ? payload : SyncIceFishingPayload.NONE;
        if (current.phase() == SyncIceFishingPayload.PHASE_RETRIEVED) RodAnimations.retrieve();
        if (!current.active() || current.phase() != SyncIceFishingPayload.PHASE_TUG) {
            lastSentReeling = false;
            syncedTugState = false;
        }
    }

    public static void clear() {
        RodAnimations.clear();
        current = SyncIceFishingPayload.NONE;
        lastSentReeling = false;
        syncedTugState = false;
    }

    public static void onClientTick() {
        pollReel();
        RodAnimations.tick(current, lastSentReeling);
    }

    private static void pollReel() {
        if (!current.active() || current.phase() != SyncIceFishingPayload.PHASE_TUG) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            if (lastSentReeling) {
                lastSentReeling = false;
                Services.PLATFORM.sendToServer(new IceFishingReelPayload(false));
            }
            return;
        }
        boolean down = mc.options.keyUse.isDown();
        if (!syncedTugState || down != lastSentReeling) {
            syncedTugState = true;
            lastSentReeling = down;
            Services.PLATFORM.sendToServer(new IceFishingReelPayload(down));
        }
    }
}

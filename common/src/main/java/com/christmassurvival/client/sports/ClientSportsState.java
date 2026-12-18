package com.christmassurvival.client.sports;

import com.christmassurvival.network.SyncSportsMatchPayload;
import net.minecraft.network.chat.Component;

/** Client-side live mirror of the Frozen Lake Pond Hockey & Curling match scoreboard. */
public final class ClientSportsState {
    private static SyncSportsMatchPayload latest = new SyncSportsMatchPayload(
            0, 0, 0, 1, 0, false, 0, "", 0xFFFFD868, 0, "", "", -1);

    private ClientSportsState() {}

    public static void apply(SyncSportsMatchPayload payload) {
        latest = payload;
    }

    public static SyncSportsMatchPayload get() {
        return latest;
    }

    public static void reset() {
        latest = new SyncSportsMatchPayload(0, 0, 0, 1, 0, false, 0, "", 0xFFFFD868, 0, "", "", -1);
    }

    public static boolean hasActiveMatchOrScore() {
        return latest.running() || latest.redScore() > 0 || latest.blueScore() > 0
                || latest.faceoffTicks() > 0 || latest.bannerTicks() > 0;
    }

    public static String formatClock(int ticks) {
        if (ticks <= 0) return Component.translatable("hud.christmassurvival.sports.free").getString();
        int totalSec = (ticks + 19) / 20;
        int min = totalSec / 60;
        int sec = totalSec % 60;
        return String.format("%02d:%02d", min, sec);
    }

    public static Component formatClockComponent(int ticks) {
        if (ticks <= 0) return Component.translatable("hud.christmassurvival.sports.free");
        int totalSec = (ticks + 19) / 20;
        return Component.literal(String.format("%02d:%02d", totalSec / 60, totalSec % 60));
    }
}

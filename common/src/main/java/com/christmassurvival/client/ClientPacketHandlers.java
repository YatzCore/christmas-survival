package com.christmassurvival.client;

import com.christmassurvival.network.SniperGlintPayload;
import com.christmassurvival.network.SyncLedgerPayload;
import com.christmassurvival.network.SyncSeasonStatePayload;
import com.christmassurvival.network.SyncTreeGuiPayload;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void handleSniperGlint(SniperGlintPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            SniperGlintRenderer.trigger(payload.x(), payload.y(), payload.z(), payload.intense());
            if (mc.player != null) {
                mc.player.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), payload.intense() ? 0.55f : 0.25f, 1.85f);
                mc.player.playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, payload.intense() ? 0.45f : 0.20f, 1.95f);
            }
        });
    }

    public static void handleSyncLedger(SyncLedgerPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new SantasLedgerScreen(payload)));
    }

    public static void handleSyncTreeGui(SyncTreeGuiPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new ChristmasTreeScreen(payload)));
    }

    public static void handleSyncSeasonState(SyncSeasonStatePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> ChristmasSeason.applyClientSync(payload));
    }

    public static void handleSyncLightGroups(com.christmassurvival.network.SyncLightGroupsPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            LightGroupsClient.apply(payload);
            if (mc.screen instanceof GarlandControllerScreen screen) screen.onServerSync();
        });
    }

    public static void handleOpenLightController(com.christmassurvival.network.OpenLightControllerPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new GarlandControllerScreen(payload.group())));
    }

    public static void handleLightPasswordPrompt(com.christmassurvival.network.LightPasswordPromptPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(new LightPasswordScreen(payload.target(), payload.groupName(), payload.spanId())));
    }

    public static void handleSyncGarlandSpans(com.christmassurvival.network.SyncGarlandSpansPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.garland.ClientGarlandState.applySync(payload));
    }

    public static void handleSyncPendingAnchor(com.christmassurvival.network.SyncPendingAnchorPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.garland.ClientGarlandState.applyPendingAnchor(payload));
    }

    public static void handleSyncKarmaTiers(com.christmassurvival.network.SyncKarmaTiersPayload payload) {
        Minecraft.getInstance().execute(() -> KarmaTiersClient.apply(payload.decoded(), payload.full()));
    }

    public static void handleSyncBanya(com.christmassurvival.network.SyncBanyaPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.thermal.ClientBanyaState.apply(payload));
    }

    public static void handleSyncThermalState(com.christmassurvival.network.SyncThermalStatePayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.thermal.ClientThermalState.applyPlayerSync(payload));
    }

    public static void handleSyncAirTemp(com.christmassurvival.network.SyncAirTempPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.thermal.ThermometerHud.apply(payload));
    }

    public static void handleSyncFrozenMob(com.christmassurvival.network.SyncFrozenMobPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.thermal.ClientThermalState.applyMobSync(payload));
    }

    public static void handleYolkaShow(com.christmassurvival.network.YolkaShowPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.lights.LightShowOverride.applyClient(payload));
    }

    public static void handleSyncIceFishing(com.christmassurvival.network.SyncIceFishingPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.fishing.ClientIceFishingState.update(payload));
    }

    public static void handleSyncMusicShow(com.christmassurvival.network.SyncMusicShowPayload payload) {
        Minecraft.getInstance().execute(() -> {
            com.christmassurvival.lights.LightShowOverride.applyClientMusic(payload);
            if (payload.active()) {
                GramophoneSoundInstance.play(payload.sourcePos(), com.christmassurvival.music.MusicTrack.byOrdinal(payload.trackOrdinal()));
            } else {
                GramophoneSoundInstance.stopAt(payload.sourcePos());
            }
        });
    }

    public static void handleSyncAdventCalendar(com.christmassurvival.network.SyncAdventCalendarPayload payload) {
        Minecraft.getInstance().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof AdventCalendarScreen acs) {
                acs.applyUpdate(payload);
            } else {
                mc.setScreen(new AdventCalendarScreen(payload));
            }
        });
    }

    public static void handleSyncCelebration(com.christmassurvival.network.SyncCelebrationPayload payload) {
        Minecraft.getInstance().execute(() -> ChristmasSeason.triggerClientAuroraBoost(payload.auroraBoostTicks()));
    }

    public static void handleSyncSportsMatch(com.christmassurvival.network.SyncSportsMatchPayload payload) {
        Minecraft.getInstance().execute(() -> com.christmassurvival.client.sports.ClientSportsState.apply(payload));
    }
}

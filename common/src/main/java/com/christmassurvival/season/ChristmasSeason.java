package com.christmassurvival.season;

import com.christmassurvival.config.ModConfig;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.network.SyncSeasonStatePayload;
import com.christmassurvival.platform.Services;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.time.LocalDate;
import java.time.Month;

/**
 * Central Christmas Season state coordinator shared by server logic and client renderers.
 * Provides smooth, realistic meteorological client transitions (fog, wind, snow rate,
 * shifting wind direction, and 3D acoustic exposure) so weather and sound evolve organically.
 */
public final class ChristmasSeason {
    private static final ThreadLocal<Boolean> QUERYING_BASE_TEMP = ThreadLocal.withInitial(() -> Boolean.FALSE);

    // Client-synced mirror (updated via SyncSeasonStatePayload on join, phase changes & periodic progress sync)
    private static volatile boolean clientActive = true;
    private static volatile boolean clientSnowAndIce = true;
    private static volatile boolean clientAuroraAndSleigh = true;
    private static volatile WinterWeatherPhase clientPhase = WinterWeatherPhase.LIGHT_SNOW;
    private static volatile float clientPhaseProgress = 0.0f;
    private static volatile float clientWorldSnowDepth = 0.0f;
    private static volatile boolean clientForceSleigh = false;
    private static volatile SeasonMode clientMode = SeasonMode.ALWAYS_ON;

    // Smoothly interpolated client meteorological & acoustic channels (0..1)
    private static float clientFogIntensity = 0.0f;
    private static float clientWindIntensity = 0.0f;
    private static float clientSnowRate = 0.0f;
    private static float clientCalmIntensity = 0.0f;
    private static float clientOutdoorExposure = 0.0f;
    private static float clientDirectSkyOpenness = 0.0f;
    private static float clientIndoorMuffleReach = 0.0f;
    private static float clientGustWave = 0.0f;
    private static float clientWindDirX = 0.85f;
    private static float clientWindDirZ = 0.52f;
    private static float clientWindSpeed = 0.0f;
    private static long clientTickCounter = 0L;

    // Server-side transient state (persisted phase lives in NaughtyListSavedData)
    private static volatile WinterWeatherPhase serverPhase = WinterWeatherPhase.LIGHT_SNOW;
    private static volatile int serverForceSleighTicks = 0;

    private ChristmasSeason() {}

    /**
     * Computes the live shifting wind azimuth angle (radians) for a given world time & wind intensity:
     * - Light Snow: gentle steady breeze slowly wandering over minutes.
     * - Heavy Snow: noticeably shifting wind front (+/- 30 deg swings).
     * - Blizzard: violent shifting storm front with wide +/- 65 deg swings + gust cross-shear!
     */
    public static double computeWindAngle(long gameTime, float windIntensity) {
        double t = gameTime;
        // Slow weather-front baseline rotation
        double base = t * 0.00028 + 0.65;
        // Medium shifting front swings (stronger in Heavy Snow & Blizzard)
        double frontSwing = Math.sin(t * 0.0038) * (0.20 + windIntensity * 0.85)
                + Math.cos(t * 0.0089 + 1.4) * (windIntensity * windIntensity * 0.55);
        // Rapid turbulent gust shear during fierce blizzards
        double gustShear = windIntensity > 0.45f
                ? Math.sin(t * 0.029 + 0.7) * ((windIntensity - 0.45f) / 0.55f) * 0.48
                : 0.0;
        return base + frontSwing + gustShear;
    }

    /** Mode-differentiated target horizontal wind speed (blocks/tick for snow particles). */
    public static float computeWindParticleSpeed(float windIntensity, float gustWave) {
        if (windIntensity <= 0.02f) return 0.012f;
        // Distinct speed tiers:
        // Calm (~0.015) -> Light Snow (~0.055) -> Heavy Snow (~0.20-0.30) -> Blizzard (~0.52-0.90!)
        float gustFactor = 1.0f + gustWave * (0.20f + windIntensity * 0.38f);
        float baseSpeed = 0.025f + windIntensity * 0.24f + (windIntensity * windIntensity) * 0.46f;
        return Math.max(0.01f, baseSpeed * gustFactor);
    }

    /**
     * Pure physical horizontal wind push (blocks/tick) applied to a player outdoors during Blizzards:
     * - Zero in Clear / Light Snow / normal Heavy Snow, zero indoors.
     * - Surges organically with gust waves; airborne jumps catch 1.6x more wind; crouching braces (-72%);
     *   standing on slippery ice amplifies wind sliding (1.35x).
     */
    public static float computePlayerWindPush(float windIntensity, float skyOpenness, float gustWave,
                                              boolean onGround, boolean sneaking, boolean onIce) {
        if (windIntensity <= 0.50f || skyOpenness <= 0.14f) return 0.0f;
        float storm = (windIntensity - 0.50f) / 0.50f;
        float stormCurve = storm * (0.45f + 0.55f * storm);
        float shelter = Math.min(1.0f, (skyOpenness - 0.14f) / 0.86f);
        float gustMult = 0.68f + 0.62f * ((gustWave + 1.0f) * 0.5f);

        float push = 0.025f * stormCurve * shelter * gustMult;
        if (!onGround) push *= 1.60f;
        if (sneaking) push *= 0.28f;
        if (onIce && onGround) push *= 1.35f;
        return push;
    }

    /** Slowly shifting deterministic unit wind direction X shared by particles, gusts & server physics. */
    public static float windDirX(long gameTime) {
        return windDirX(gameTime, 0.85f);
    }

    public static float windDirX(long gameTime, float windIntensity) {
        return (float) Math.cos(computeWindAngle(gameTime, windIntensity));
    }

    /** Slowly shifting deterministic unit wind direction Z shared by particles, gusts & server physics. */
    public static float windDirZ(long gameTime) {
        return windDirZ(gameTime, 0.85f);
    }

    public static float windDirZ(long gameTime, float windIntensity) {
        return (float) Math.sin(computeWindAngle(gameTime, windIntensity));
    }

    public static boolean isQueryingBaseTemperature() {
        return Boolean.TRUE.equals(QUERYING_BASE_TEMP.get());
    }

    public static void setQueryingBaseTemperature(boolean querying) {
        QUERYING_BASE_TEMP.set(querying ? Boolean.TRUE : Boolean.FALSE);
    }

    public static SeasonMode getMode() {
        return SeasonMode.byId(ModConfig.get().seasonMode);
    }

    public static boolean isActive() {
        return getMode().isActiveNow();
    }

    public static boolean isClientActive() {
        return clientActive;
    }

    public static boolean isSnowAndIceActive() {
        return isActive() && ModConfig.get().seasonalSnowAndIce && serverPrelude >= 1f && !serverSpringThawed;
    }

    /**
     * Late autumn before the first snow of a new world: 0 when it starts, rising to 1 when winter arrives (and 1 ever
     * after). Snow, ice and winter cold wait for it; the air cools day by day meanwhile.
     */
    private static volatile float serverPrelude = 1f;
    private static volatile boolean serverHardMode = false;
    private static volatile boolean serverSpringThawed = false;
    private static int clientAuroraBoostTicks = 0;

    public static boolean isSpringThawed() {
        return serverSpringThawed;
    }

    public static void setServerSpringThawed(boolean thawed) {
        serverSpringThawed = thawed;
    }

    public static void triggerClientAuroraBoost(int ticks) {
        clientAuroraBoostTicks = Math.max(clientAuroraBoostTicks, ticks);
    }

    public static float getClientAuroraBoost() {
        return clientAuroraBoostTicks > 0 ? Math.min(1.0f, clientAuroraBoostTicks / 100.0f) : 0.0f;
    }

    public static void tickClientCelebration() {
        if (clientAuroraBoostTicks > 0) clientAuroraBoostTicks--;
    }

    /** Hard winter survival is on in the world the server runs (kept in step with its saved data every tick). */
    public static boolean isHardMode() {
        return serverHardMode;
    }

    public static void setHardMode(boolean on) {
        serverHardMode = on;
    }

    public static float getServerPrelude() {
        return serverPrelude;
    }

    public static void setServerPrelude(float progress) {
        serverPrelude = Math.max(0f, Math.min(1f, progress));
    }

    public static boolean isServerPrelude() {
        return serverPrelude < 1f && isActive() && ModConfig.get().seasonalSnowAndIce;
    }

    public static boolean isClientSnowAndIceActive() {
        return clientActive && clientSnowAndIce;
    }

    public static boolean isAuroraAndSleighActive() {
        return clientActive && clientAuroraAndSleigh;
    }

    public static boolean isPerksActive() {
        return isActive() && ModConfig.get().seasonalPerksEnabled;
    }

    public static WinterWeatherPhase getServerPhase() {
        return serverPhase;
    }

    public static void setServerPhase(WinterWeatherPhase phase) {
        serverPhase = phase != null ? phase : WinterWeatherPhase.LIGHT_SNOW;
    }

    public static WinterWeatherPhase getClientPhase() {
        return clientPhase;
    }

    public static float getClientPhaseProgress() {
        return clientPhaseProgress;
    }

    public static float getClientWorldSnowDepth() {
        return clientWorldSnowDepth;
    }

    /** Coarse leaf-frost bucket [0..3] for debounced forest-wide color refreshes. */
    public static int computeLeafFrostBucket(float depth) {
        if (depth < 0.14f) return 0;
        if (depth < 0.45f) return 1;
        if (depth < 0.90f) return 2;
        return 3;
    }

    public static SeasonMode getClientMode() {
        return clientMode;
    }

    public static boolean isBlizzardServer() {
        return isActive() && serverPhase == WinterWeatherPhase.BLIZZARD;
    }

    public static boolean isCalmServer() {
        return isActive() && serverPhase == WinterWeatherPhase.AFTER_BLIZZARD_CALM;
    }

    public static float getClientFogIntensity() {
        return clientFogIntensity;
    }

    public static float getClientWindIntensity() {
        return clientWindIntensity;
    }

    public static float getClientSnowRate() {
        return clientSnowRate;
    }

    /** Smooth 3D acoustic outdoor exposure [0..1] (reacts to open doors, broken walls, eaves & open fields). */
    public static float getClientOutdoorExposure() {
        return clientOutdoorExposure;
    }

    /** Smooth direct overhead sky openness [0..1] (used for outdoor fog & sky-open checks). */
    public static float getClientDirectSkyOpenness() {
        return clientDirectSkyOpenness;
    }

    /** Smooth indoor muffled storm transmission [0..1] (0 in deep caves, ~0.85 in wood cabins). */
    public static float getClientIndoorMuffleReach() {
        return clientIndoorMuffleReach;
    }

    public static float getClientWindDirX() {
        return clientWindDirX;
    }

    public static float getClientWindDirZ() {
        return clientWindDirZ;
    }

    /** Live mode-differentiated wind speed (blocks/tick) including gust surges. */
    public static float getClientWindSpeed() {
        return clientWindSpeed;
    }

    /** Organic [-1 .. +1] wind gust wave for breathing fog, snow streaks & wind swells. */
    public static float getClientGustWave() {
        return clientGustWave;
    }

    /** Normalized [0..1] heavy-blizzard intensity derived from smooth meteorological fog/wind. */
    public static float getClientBlizzardIntensity() {
        return Math.max(0.0f, Math.min(1.0f, (clientFogIntensity - 0.30f) / 0.66f));
    }

    public static float getClientCalmIntensity() {
        return clientCalmIntensity;
    }

    /**
     * Ticks smooth, realistic meteorological & acoustic inertia on the client:
     * - Weather builds and eases gradually (never snaps off like a potion effect).
     * - 3D acoustic exposure eases realistically (~2.2-2.8s rising when stepping outside, ~1.8s falling
     *   when closing a door), so sound never jumps abruptly to 100% the instant you walk out!
     */
    public static void tickClientSmoothing(long levelGameTime, float targetAcousticExposure,
                                           float targetDirectSky, float targetIndoorReach) {
        clientTickCounter++;
        tickClientCelebration();
        float targetFog = clientActive ? clientPhase.targetFog(clientPhaseProgress) : 0.0f;
        float targetWind = clientActive ? clientPhase.targetWind(clientPhaseProgress) : 0.0f;
        float targetSnow = clientActive ? clientPhase.targetSnowRate(clientPhaseProgress) : 0.0f;
        float targetCalm = (clientActive && clientPhase == WinterWeatherPhase.AFTER_BLIZZARD_CALM) ? 1.0f : 0.0f;

        clientFogIntensity = moveSmooth(clientFogIntensity, targetFog, 0.011f, 0.0055f);
        clientWindIntensity = moveSmooth(clientWindIntensity, targetWind, 0.014f, 0.0075f);
        clientSnowRate = moveSmooth(clientSnowRate, targetSnow, 0.018f, 0.0090f);
        clientCalmIntensity = moveSmooth(clientCalmIntensity, targetCalm, 0.015f, 0.015f);

        // Realistic gradual acoustic easing: never snaps from 0% -> 100% the instant you open a door or step out!
        clientOutdoorExposure = moveSmooth(clientOutdoorExposure, clamp01(targetAcousticExposure), 0.025f, 0.034f);
        clientDirectSkyOpenness = moveSmooth(clientDirectSkyOpenness, clamp01(targetDirectSky), 0.030f, 0.036f);
        clientIndoorMuffleReach = moveSmooth(clientIndoorMuffleReach, clamp01(targetIndoorReach), 0.028f, 0.028f);

        // Dynamic multi-vector storm direction & gust swells
        double t = clientTickCounter;
        clientGustWave = (float) (Math.sin(t * 0.024) * 0.58 + Math.sin(t * 0.061 + 1.3) * 0.42);
        clientWindDirX = windDirX(levelGameTime, clientWindIntensity);
        clientWindDirZ = windDirZ(levelGameTime, clientWindIntensity);
        clientWindSpeed = computeWindParticleSpeed(clientWindIntensity, clientGustWave);
    }

    private static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    private static float moveSmooth(float current, float target, float riseRate, float fallRate) {
        float rate = target >= current ? riseRate : fallRate;
        float next = current + (target - current) * rate;
        if (Math.abs(target - next) < 0.0015f) return target;
        return next;
    }

    public static void applyClientSync(SyncSeasonStatePayload payload) {
        clientActive = payload.active();
        clientSnowAndIce = payload.snowAndIce();
        clientAuroraAndSleigh = payload.auroraAndSleigh();
        clientPhase = WinterWeatherPhase.byId(payload.phaseId());
        clientPhaseProgress = Math.max(0.0f, Math.min(1.0f, payload.phaseProgress()));
        clientWorldSnowDepth = Math.max(0.0f, payload.worldSnowDepth());
        clientForceSleigh = payload.forceSleigh();
        clientMode = SeasonMode.byId(payload.modeId());
    }

    public static int getServerForceSleighTicks() {
        return serverForceSleighTicks;
    }

    public static void setServerForceSleighTicks(int ticks) {
        serverForceSleighTicks = Math.max(0, ticks);
    }

    public static boolean isSleighNight(Level level) {
        if (!isAuroraAndSleighActive()) return false;
        if (clientForceSleigh) return true;
        if (!com.christmassurvival.client.SleighGeometry.isWithinNightPass(level.getDayTime())) return false;
        long day = Math.max(0L, level.getDayTime() / 24000L);
        int interval = Math.max(1, ModConfig.get().deliveryIntervalDays);
        return isScheduledSleighDay(day, interval, EasternCalendar.today(null));
    }

    /** Progress [0..1] of Santa's active flyover pass, or -1 if no flyover is currently active. */
    public static float activeSleighProgress(Level level, float partialTick) {
        if (!isSleighNight(level)) return -1f;
        if (clientForceSleigh) {
            return ((level.getGameTime() % com.christmassurvival.client.SleighGeometry.PASS_TICKS) + partialTick)
                    / (float) com.christmassurvival.client.SleighGeometry.PASS_TICKS;
        }
        return com.christmassurvival.client.SleighGeometry.nightPassProgress(level.getDayTime(), partialTick);
    }

    public static boolean isScheduledSleighDay(long day, int deliveryIntervalDays, LocalDate realDate) {
        if (day <= 0) return false;
        // On real-world Christmas Eve / Christmas Day (Dec 24–25), every other night (never back-to-back)
        if (realDate.getMonth() == Month.DECEMBER && (realDate.getDayOfMonth() == 24 || realDate.getDayOfMonth() == 25)) {
            return day % 2 == 0;
        }
        // Rare Easter egg: exactly 1 deterministic surprise night per window of at least 6 in-game days
        int window = Math.max(6, deliveryIntervalDays * 2);
        long block = day / window;
        long offset = Math.floorMod(block * 2654435761L + 17L, window);
        if (offset == 0) offset = 1; // prevent back-to-back nights across block boundaries
        return (day % window) == offset;
    }

    public static int villagerPriceDeltaForTier(KarmaTier tier) {
        return switch (tier) {
            case SAINT -> -6;
            case NICE -> -3;
            case NEUTRAL -> 0;
            case NAUGHTY -> 2;
            case WAR_CRIMINAL -> 5;
        };
    }

    public static SyncSeasonStatePayload createSyncPayload(MinecraftServer server) {
        NaughtyListSavedData data = NaughtyListSavedData.get(server);
        SeasonMode mode = getMode();
        boolean active = mode.isActiveNow();
        // Late autumn before the first snow has no winter weather yet (clear skies, no snowfall on the clients)
        boolean winterWeather = active && serverPrelude >= 1f;
        WinterWeatherPhase phase = winterWeather ? data.getWinterPhase() : WinterWeatherPhase.CLEAR;
        float progress = winterWeather ? data.getPhaseProgress() : 0.0f;
        serverPhase = phase;
        return new SyncSeasonStatePayload(
                active,
                ModConfig.get().seasonalSnowAndIce && serverPrelude >= 1f,
                ModConfig.get().seasonalAuroraAndSleigh,
                phase.getId(),
                progress,
                data.getWorldSnowDepth(),
                serverForceSleighTicks > 0,
                mode.getId()
        );
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (player.getServer() == null) return;
        Services.PLATFORM.sendToPlayer(player, createSyncPayload(player.getServer()));
    }

    public static void syncToAll(MinecraftServer server) {
        SyncSeasonStatePayload payload = createSyncPayload(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Services.PLATFORM.sendToPlayer(player, payload);
        }
    }
}

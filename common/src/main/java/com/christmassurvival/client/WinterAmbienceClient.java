package com.christmassurvival.client;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side winter ambience with real 3D wind & environmental acoustics:
 * - Samples 3D architectural acoustics ({@link EnvironmentAcoustics}) every 3 ticks so sound & doorway
 *   blow-in snow react realistically to closed rooms, open doors, broken wall blocks, eaves, and open fields.
 * - Spawns upwind-biased multi-layer snowfall (high sky streaks, mid-air diagonal blizzard sheets,
 *   low ground-skimming drift plumes, and open-doorway blow-in flakes) driven by {@link com.christmassurvival.mixin.SnowflakeParticleMixin}.
 * - Drives {@link WinterSoundEngine} for smooth, realistic outdoor/doorway/indoor audio crossfading.
 */
public final class WinterAmbienceClient {
    private static int chimeCooldown = 1200;
    private static int acousticsCooldown = 0;
    private static EnvironmentAcoustics.AcousticSample lastAcoustics = EnvironmentAcoustics.AcousticSample.SILENT;
    private static int lastVisualFrostKey = -1;
    private static long lastAllChangedMs = 0L;

    private WinterAmbienceClient() {}

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;

        if (level == null || player == null) {
            WinterSoundEngine.stopAll();
            lastAcoustics = EnvironmentAcoustics.AcousticSample.SILENT;
            lastVisualFrostKey = -1;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        com.christmassurvival.client.wearable.WearableClientEffects.onClientTick();

        // Refresh chunk tinting smoothly (debounced >= 6s) when world snow frost crosses a bucket or season toggles
        int visualFrostKey = ChristmasSeason.isClientSnowAndIceActive()
                ? (1 + ChristmasSeason.computeLeafFrostBucket(ChristmasSeason.getClientWorldSnowDepth()))
                : 0;
        if (lastVisualFrostKey == -1) {
            lastVisualFrostKey = visualFrostKey;
        } else if (visualFrostKey != lastVisualFrostKey) {
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastAllChangedMs >= 6000L) {
                lastVisualFrostKey = visualFrostKey;
                lastAllChangedMs = nowMs;
                mc.levelRenderer.allChanged();
            }
        }

        boolean validOverworld = ChristmasSeason.isClientActive() && level.dimension() == Level.OVERWORLD;
        BlockPos pPos = player.blockPosition();
        boolean precipBiome = validOverworld && level.getBiome(pPos).value().hasPrecipitation();

        if (!precipBiome) {
            lastAcoustics = EnvironmentAcoustics.AcousticSample.SILENT;
            acousticsCooldown = 0;
        } else if (--acousticsCooldown <= 0) {
            acousticsCooldown = 3; // ~6.6 scans/sec (< 0.03ms each)
            lastAcoustics = EnvironmentAcoustics.sample(level, player.getX(), player.getEyeY(), player.getZ());
        }

        ChristmasSeason.tickClientSmoothing(
                level.getGameTime(),
                lastAcoustics.outdoorExposure(),
                lastAcoustics.directSkyOpenness(),
                lastAcoustics.indoorMuffleReach()
        );

        // Continuous environment-aware 3-channel winter soundscape
        WinterSoundEngine.tick(mc, level, player, precipBiome, lastAcoustics);

        // Sleigh bells and "Ho ho ho" while Santa flies over
        SleighSoundClient.tick(level, player);

        if (!precipBiome) return;

        // Physical blizzard wind force affecting the player outdoors (shelter-aware, crouching braces, ice slides!)
        applyPlayerWindForce(level, player);

        RandomSource rand = level.random;
        WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
        float snowRate = ChristmasSeason.getClientSnowRate();
        float wind = ChristmasSeason.getClientWindIntensity();
        float skyOpen = ChristmasSeason.getClientDirectSkyOpenness();
        float acousticExposure = ChristmasSeason.getClientOutdoorExposure();
        float wx = ChristmasSeason.getClientWindDirX();
        float wz = ChristmasSeason.getClientWindDirZ();
        float gust = 1.0f + ChristmasSeason.getClientGustWave() * 0.40f;

        // 1. Outdoor multi-layer wind-driven snowfall (upwind-biased so diagonal sheets whip cleanly past windows too!)
        if (snowRate > 0.02f) {
            // Smooth density scaling: Calm (~2-3), Light Snow (~12), Heavy Snow (~28), Peak Blizzard (~56)
            // Keep outdoor snowfall strong even while looking out from inside a house; per-particle sky checks keep indoors clear.
            float visWeight = Math.min(1.0f, Math.max(0.70f, Math.max(skyOpen * 1.25f, acousticExposure * 0.90f)));
            float exactCount = (snowRate * 36.0f + snowRate * wind * 26.0f) * visWeight;
            int count = (int) exactCount;
            if (rand.nextFloat() < (exactCount - count)) count++;

            double spread = 30.0 + wind * 8.0;
            // Shift spawn dome UPWIND so fast wind carries snowflakes right across the player's camera!
            double windSpeed = ChristmasSeason.getClientWindSpeed();
            double upwindOffset = Math.min(20.0, windSpeed * 24.0);

            for (int i = 0; i < count; i++) {
                double px = player.getX() - wx * upwindOffset + (rand.nextDouble() - 0.5) * spread;
                double py = player.getY() + 1.2 + rand.nextDouble() * (10.5 - wind * 2.5);
                double pz = player.getZ() - wz * upwindOffset + (rand.nextDouble() - 0.5) * spread;
                if (player.distanceToSqr(px, py, pz) < 5.5) continue;

                // Only spawn sky-layer snow in open sky-exposed air so it never materializes inside closed roofs
                BlockPos cell = BlockPos.containing(px, py, pz);
                if (!level.canSeeSky(cell) || !level.getBlockState(cell).isAir()) continue;

                level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz,
                        wx * windSpeed, -(0.025 + wind * 0.065), wz * windSpeed);
            }

            // Layer 2: Low ground-skimming wind-swept snow-drift plumes racing over hills & roofs!
            if (wind > 0.36f) {
                int driftCount = wind > 0.72f ? 10 : 3;
                for (int i = 0; i < driftCount; i++) {
                    if (rand.nextFloat() > wind * 0.85f) continue;
                    double px = player.getX() - wx * (6.0 + windSpeed * 12.0) + (rand.nextDouble() - 0.5) * 26.0;
                    double py = player.getY() + 0.15 + rand.nextDouble() * 2.4;
                    double pz = player.getZ() - wz * (6.0 + windSpeed * 12.0) + (rand.nextDouble() - 0.5) * 26.0;
                    if (player.distanceToSqr(px, py, pz) < 12.0) continue;
                    BlockPos driftCell = BlockPos.containing(px, py + 0.5, pz);
                    if (!level.canSeeSky(driftCell) || !level.getBlockState(driftCell).isAir()) continue;
                    level.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz,
                            wx * windSpeed * 1.35, 0.025, wz * windSpeed * 1.35);
                }
            }
        }

        // Layer 3: Open-doorway / broken-wall blow-in snow when sheltered indoors next to an opening!
        BlockPos opening = lastAcoustics.nearestOpeningPos();
        if (skyOpen < 0.25f && opening != null && wind > 0.28f && snowRate > 0.25f) {
            int doorFlakes = wind > 0.70f ? 4 : 1;
            for (int i = 0; i < doorFlakes; i++) {
                if (rand.nextFloat() > wind * 0.75f) continue;
                double ox = opening.getX() + 0.15 + rand.nextDouble() * 0.70;
                double oy = opening.getY() + 0.10 + rand.nextDouble() * 1.20;
                double oz = opening.getZ() + 0.15 + rand.nextDouble() * 0.70;
                level.addParticle(ParticleTypes.SNOWFLAKE, ox, oy, oz,
                        wx * wind * 0.35, -0.02, wz * wind * 0.35);
            }
        }

        // 2. Peaceful After-Blizzard Calm sparkling diamond dust catching sunlight/moonlight
        if (phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM && skyOpen > 0.35f && rand.nextFloat() < 0.12f) {
            double px = player.getX() + (rand.nextDouble() - 0.5) * 26.0;
            double py = player.getY() + 1.5 + rand.nextDouble() * 6.5;
            double pz = player.getZ() + (rand.nextDouble() - 0.5) * 26.0;
            if (player.distanceToSqr(px, py, pz) >= 9.0) {
                level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, -0.012, 0.0);
            }
        }

        // 3. Delicate distant frost chimes at twilight/night or during serene After-Blizzard Calm
        if (wind < 0.30f && skyOpen > 0.45f) {
            long timeOfDay = level.getDayTime() % 24000L;
            boolean twilightOrNight = timeOfDay >= 12000L && timeOfDay <= 23500L;
            boolean calmWindow = phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM || twilightOrNight;
            if (calmWindow && --chimeCooldown <= 0) {
                chimeCooldown = (phase == WinterWeatherPhase.AFTER_BLIZZARD_CALM ? 1100 : 1800) + rand.nextInt(1200);
                double angle = rand.nextDouble() * Math.PI * 2.0;
                double cx = player.getX() + Math.cos(angle) * 10.0;
                double cy = player.getY() + 4.0;
                double cz = player.getZ() + Math.sin(angle) * 10.0;
                level.playLocalSound(cx, cy, cz, ModSounds.WINTER_CALM_CHIME.get(),
                        SoundSource.AMBIENT, 0.32f, 0.94f + rand.nextFloat() * 0.12f, false);
            }
        }
    }

    /**
     * Applies smooth, shelter-aware physical blizzard wind force to the local player:
     * - Pushing directly on LocalPlayer keeps movement 100% buttery-smooth with zero rubber-banding.
     * - Walking into the wind feels like trudging against a gale; walking with it boosts you;
     *   jumping gets swept sideways; sneaking braces your boots; stepping indoors/behind walls shelters you!
     */
    private static void applyPlayerWindForce(ClientLevel level, LocalPlayer player) {
        if (player.isSpectator() || player.getAbilities().flying || player.isInWater() || player.isPassenger()) {
            return;
        }
        float wind = ChristmasSeason.getClientWindIntensity();
        float skyOpen = ChristmasSeason.getClientDirectSkyOpenness();
        if (wind <= 0.50f || skyOpen <= 0.14f) return;

        BlockState below = level.getBlockState(player.blockPosition().below());
        boolean onIce = below.is(BlockTags.ICE) || below.is(ModBlocks.THIN_ICE.get());

        float push = ChristmasSeason.computePlayerWindPush(
                wind, skyOpen, ChristmasSeason.getClientGustWave(),
                player.onGround(), player.isShiftKeyDown(), onIce
        );
        if (push <= 0.0005f) return;

        // Slightly dampen if wearing heavy armor (boots/chestplate anchor you a bit)
        int armorPieces = 0;
        for (var stack : player.getArmorSlots()) {
            if (!stack.isEmpty()) armorPieces++;
        }
        push *= (1.0f - armorPieces * 0.055f);

        double wx = ChristmasSeason.getClientWindDirX();
        double wz = ChristmasSeason.getClientWindDirZ();
        Vec3 vel = player.getDeltaMovement();
        // Cap downwind wind-assisted velocity so gusts feel weighty & dramatic without flinging the player off cliffs
        double nextX = vel.x + wx * push;
        double nextZ = vel.z + wz * push;
        double horizSpeed = Math.hypot(nextX, nextZ);
        double maxSpeed = player.onGround() ? 0.36 : 0.48;
        if (horizSpeed > maxSpeed) {
            double scale = maxSpeed / horizSpeed;
            nextX *= scale;
            nextZ *= scale;
        }
        player.setDeltaMovement(nextX, vel.y, nextZ);
    }
}

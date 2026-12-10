package com.christmassurvival.client;

import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Continuous, environment-aware 3-channel winter weather soundscape mixer:
 * - Reacts dynamically to 3D architecture via {@link EnvironmentAcoustics}:
 *   - Sealed house indoors: quiet, cozy muffled storm rumble (max ~0.28) — silent in deep caves.
 *   - Opening a door, breaking a wall block, or standing by an open window: outdoor howling wind
 *     smoothly swells in from the direction of the actual opening!
 *   - Stepping outside a doorway: partially sheltered by the house wall (~0.55-0.68), smoothly
 *     rising to 100% full arctic gale only as you walk out into open wind over ~2.5 seconds.
 */
public final class WinterSoundEngine {
    private static WinterAmbientLoop breezeLoop;
    private static WinterAmbientLoop blizzardOutdoorLoop;
    private static WinterAmbientLoop blizzardIndoorLoop;
    private static int spatialGustCooldown = 90;

    private WinterSoundEngine() {}

    public static void tick(Minecraft mc, ClientLevel level, LocalPlayer player,
                            boolean precipBiome, EnvironmentAcoustics.AcousticSample acoustics) {
        SoundManager sm = mc.getSoundManager();
        boolean valid = ChristmasSeason.isClientActive() && level.dimension() == Level.OVERWORLD && precipBiome;

        if (!valid) {
            updateLoop(sm, breezeLoop, 0.0f, 1.0f);
            updateLoop(sm, blizzardOutdoorLoop, 0.0f, 1.0f);
            updateLoop(sm, blizzardIndoorLoop, 0.0f, 1.0f);
            return;
        }

        float wind = ChristmasSeason.getClientWindIntensity();
        float snowRate = ChristmasSeason.getClientSnowRate();
        float acousticExposure = ChristmasSeason.getClientOutdoorExposure();
        float directSky = ChristmasSeason.getClientDirectSkyOpenness();
        float indoorReach = ChristmasSeason.getClientIndoorMuffleReach();
        float gustWave = ChristmasSeason.getClientGustWave();
        float gustMod = 1.0f + gustWave * 0.14f;

        // Perceptual loudness curve so stepping outside ramps smoothly rather than slamming to 100%
        float outdoorGain = (float) Math.pow(Mth.clamp(acousticExposure, 0.0f, 1.0f), 1.18);
        float indoorWeight = Mth.clamp(1.0f - acousticExposure * 0.92f, 0.0f, 1.0f) * indoorReach;

        // Smooth crossfade weights between gentle winter breeze and full howling blizzard
        float stormBlend = Mth.clamp((wind - 0.24f) / 0.52f, 0.0f, 1.0f);
        float stormCurve = stormBlend * stormBlend * (3.0f - 2.0f * stormBlend);

        // 1. Outdoor Winter Breeze: delicate silky air during Light/Heavy Snow, yields to Blizzard Howl
        float breezeBase = snowRate > 0.10f ? Mth.clamp(snowRate * 0.58f, 0.0f, 0.42f) : 0.0f;
        float targetBreezeVol = breezeBase * outdoorGain * (1.0f - stormCurve * 0.72f);
        float targetBreezePitch = 0.96f + wind * 0.10f + gustWave * 0.025f;

        // 2. Outdoor Howling Blizzard: 0.0 when sealed inside, swells organically as doors open / blocks break / you walk out
        float targetOutdoorStormVol = Mth.clamp(stormCurve * 0.86f * outdoorGain * gustMod, 0.0f, 0.92f);
        float targetOutdoorStormPitch = 0.90f + wind * 0.14f + gustWave * 0.045f;

        // 3. Cozy Quiet Muffled Indoor Cabin Wind: gentle & quiet indoors (~0.26 max), drops to 0 in caves
        float indoorStormStrength = Mth.clamp((wind - 0.22f) / 0.62f, 0.0f, 1.0f);
        float targetIndoorStormVol = Mth.clamp(indoorStormStrength * 0.28f * indoorWeight * (1.0f + gustWave * 0.09f), 0.0f, 0.34f);
        float targetIndoorStormPitch = 0.88f + wind * 0.08f;

        breezeLoop = ensureAndUpdateLoop(sm, breezeLoop, ModSounds.WINTER_BREEZE_LOOP.get(),
                targetBreezeVol, targetBreezePitch);
        blizzardOutdoorLoop = ensureAndUpdateLoop(sm, blizzardOutdoorLoop, ModSounds.BLIZZARD_HOWL_LOOP.get(),
                targetOutdoorStormVol, targetOutdoorStormPitch);
        blizzardIndoorLoop = ensureAndUpdateLoop(sm, blizzardIndoorLoop, ModSounds.BLIZZARD_INDOOR_LOOP.get(),
                targetIndoorStormVol, targetIndoorStormPitch);

        // 4. Spatial 3D sweeping wind gusts:
        //    - Indoors with an open door / broken block -> plays RIGHT AT the opening so you hear wind rushing in!
        //    - Sealed indoors -> very quiet distant muted gust outside (0 if deep underground)
        //    - Outdoors -> sweeps from upwind across the player!
        if (wind > 0.34f && (outdoorGain > 0.05f || indoorReach > 0.20f)) {
            if (--spatialGustCooldown <= 0) {
                RandomSource rand = level.random;
                int baseInterval = Math.max(95, (int) (260 - wind * 155));
                spatialGustCooldown = baseInterval + rand.nextInt(95);

                double gx, gy, gz;
                BlockPos opening = acoustics.nearestOpeningPos();
                if (directSky < 0.30f && opening != null) {
                    // Gust rushes in from the exact open doorway or broken wall!
                    gx = opening.getX() + 0.5;
                    gy = opening.getY() + 0.6;
                    gz = opening.getZ() + 0.5;
                } else {
                    // Upwind-biased spatial gust sweeping past the player
                    double wx = ChristmasSeason.getClientWindDirX();
                    double wz = ChristmasSeason.getClientWindDirZ();
                    double side = (rand.nextDouble() - 0.5) * 10.0;
                    double dist = 7.0 + rand.nextDouble() * 5.0;
                    gx = player.getX() - wx * dist - wz * side;
                    gy = player.getY() + 1.5 + rand.nextDouble() * 3.0;
                    gz = player.getZ() - wz * dist + wx * side;
                }

                float spatialVol;
                float spatialPitch;
                if (outdoorGain > 0.12f) {
                    spatialVol = Mth.clamp((0.14f + 0.54f * stormCurve) * (0.20f + 0.80f * outdoorGain), 0.05f, 0.72f);
                    spatialPitch = 0.86f + outdoorGain * 0.12f + rand.nextFloat() * 0.16f;
                } else {
                    // Sealed cabin: faint distant exterior gust
                    spatialVol = Mth.clamp(0.14f * stormCurve * indoorReach, 0.0f, 0.16f);
                    spatialPitch = 0.72f + rand.nextFloat() * 0.10f;
                }

                spatialVol *= com.christmassurvival.client.wearable.WearableClientEffects.ambienceVolume();
                if (spatialVol > 0.03f) {
                    level.playLocalSound(gx, gy, gz, ModSounds.BLIZZARD_GUST.get(),
                            SoundSource.WEATHER, spatialVol, spatialPitch, false);
                }
            }
        }
    }

    public static void stopAll() {
        if (breezeLoop != null) {
            breezeLoop.forceStop();
            breezeLoop = null;
        }
        if (blizzardOutdoorLoop != null) {
            blizzardOutdoorLoop.forceStop();
            blizzardOutdoorLoop = null;
        }
        if (blizzardIndoorLoop != null) {
            blizzardIndoorLoop.forceStop();
            blizzardIndoorLoop = null;
        }
    }

    private static WinterAmbientLoop ensureAndUpdateLoop(SoundManager sm, WinterAmbientLoop current,
                                                         SoundEvent event, float targetVol, float targetPitch) {
        if (current != null && !current.isStopped() && sm.isActive(current)) {
            current.setTarget(targetVol, targetPitch);
            return current;
        }
        if (targetVol > 0.015f) {
            WinterAmbientLoop fresh = new WinterAmbientLoop(event, targetVol, targetPitch);
            sm.play(fresh);
            return fresh;
        }
        return null;
    }

    private static void updateLoop(SoundManager sm, WinterAmbientLoop loop, float targetVol, float targetPitch) {
        if (loop != null && !loop.isStopped() && sm.isActive(loop)) {
            loop.setTarget(targetVol, targetPitch);
        }
    }

    /** Smoothly crossfading stereo-capable ambient sound loop with gentle acoustic inertia. */
    private static final class WinterAmbientLoop extends AbstractTickableSoundInstance {
        private float targetVolume;
        private float targetPitch;
        private int quietTicks = 0;

        WinterAmbientLoop(SoundEvent event, float initialTargetVol, float initialPitch) {
            super(event, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.x = 0.0;
            this.y = 0.0;
            this.z = 0.0;
            this.volume = 0.004f;
            this.pitch = initialPitch;
            this.targetVolume = initialTargetVol * com.christmassurvival.client.wearable.WearableClientEffects.ambienceVolume();
            this.targetPitch = initialPitch;
        }

        void setTarget(float volume, float pitch) {
            // Fluffy Earmuffs muffle the storm
            this.targetVolume = Mth.clamp(volume * com.christmassurvival.client.wearable.WearableClientEffects.ambienceVolume(), 0.0f, 1.0f);
            this.targetPitch = Mth.clamp(pitch, 0.5f, 1.5f);
        }

        void forceStop() {
            this.stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) {
                this.stop();
                return;
            }
            // Gradual acoustic fade (~1.8-2.5s) so volume glides smoothly instead of jumping
            float rate = this.targetVolume >= this.volume ? 0.036f : 0.044f;
            this.volume += (this.targetVolume - this.volume) * rate;
            this.pitch += (this.targetPitch - this.pitch) * 0.035f;

            if (this.targetVolume <= 0.005f && this.volume <= 0.006f) {
                if (++quietTicks > 14) {
                    this.volume = 0.0f;
                    this.stop();
                }
            } else {
                quietTicks = 0;
            }
        }
    }
}

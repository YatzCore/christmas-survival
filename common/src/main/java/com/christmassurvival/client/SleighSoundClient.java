package com.christmassurvival.client;

import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * Sleigh bells and Santa's "Ho ho ho" while the 3D sleigh crosses the night sky. The sounds pan with the sleigh's
 * 3D direction, swell when overhead, and Santa laughs exactly once per nightly flyover.
 */
public final class SleighSoundClient {
    private static final double SOUND_DISTANCE = 6.0;

    private static long lastBellTick = Long.MIN_VALUE;
    private static int bellGap = 50;
    private static long lastLaughDay = Long.MIN_VALUE;

    private SleighSoundClient() {}

    public static void tick(ClientLevel level, LocalPlayer player) {
        if (level.dimension() != Level.OVERWORLD) return;
        float progress = ChristmasSeason.activeSleighProgress(level, 0f);
        if (progress < 0f) return;

        float fade = SleighGeometry.passFadeAtProgress(progress);
        if (fade < 0.2f) return;

        long gameTime = level.getGameTime();
        float weather = (1.0f - 0.55f * ChristmasSeason.getClientBlizzardIntensity()) * (1.0f - 0.5f * level.getRainLevel(1.0f));
        float exposure = 0.25f + 0.75f * ChristmasSeason.getClientDirectSkyOpenness();
        float overhead = (float) Math.sin(progress * Math.PI);
        float base = fade * weather * exposure;

        float[] dir = SleighGeometry.directionAtProgress(progress);
        double sx = player.getX() + dir[0] * SOUND_DISTANCE;
        double sy = player.getEyeY() + dir[1] * SOUND_DISTANCE;
        double sz = player.getZ() + dir[2] * SOUND_DISTANCE;

        if (gameTime - lastBellTick >= bellGap || gameTime < lastBellTick) {
            lastBellTick = gameTime;
            bellGap = 46 + level.random.nextInt(12);
            float volume = base * (0.22f + 0.48f * overhead);
            if (volume > 0.03f) {
                level.playLocalSound(sx, sy, sz, ModSounds.SLEIGH_BELLS.get(), SoundSource.AMBIENT,
                        volume, 0.94f + level.random.nextFloat() * 0.12f, false);
            }
        }

        long day = Math.floorDiv(level.getDayTime(), 24_000L);
        if (day != lastLaughDay && progress > 0.45f && progress < 0.55f) {
            lastLaughDay = day;
            float volume = base * 0.9f;
            if (volume > 0.03f) {
                level.playLocalSound(sx, sy, sz, ModSounds.SANTA_HO_HO_HO.get(), SoundSource.AMBIENT,
                        volume, 0.96f + level.random.nextFloat() * 0.08f, false);
            }
        }
    }
}

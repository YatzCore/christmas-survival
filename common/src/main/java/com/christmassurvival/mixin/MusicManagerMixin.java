package com.christmassurvival.mixin;

import com.christmassurvival.client.GramophoneSoundInstance;
import com.christmassurvival.registry.ModSounds;
import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1) Prevents vanilla background Minecraft music from playing on top of active Gramophone rolls or Jukebox records.
 * 2) Occasionally (~30% of Overworld tracks during active winter) plays the custom mod theme as background music.
 */
@Mixin(MusicManager.class)
public abstract class MusicManagerMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Nullable private SoundInstance currentMusic;
    @Shadow public abstract void stopPlaying();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$suppressMusicDuringRecords(CallbackInfo ci) {
        if (GramophoneSoundInstance.isRecordOrGramophonePlaying(this.minecraft)) {
            if (this.currentMusic != null) {
                this.stopPlaying();
            }
            ci.cancel();
        }
    }

    @Inject(method = "startPlaying", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$preventStartDuringRecords(Music music, CallbackInfo ci) {
        if (GramophoneSoundInstance.isRecordOrGramophonePlaying(this.minecraft)) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "startPlaying", at = @At("HEAD"), argsOnly = true)
    private Music christmassurvival$maybePlayModBackgroundTheme(Music music) {
        if (music == null || music.replaceCurrentMusic()) return music;
        if (!ChristmasSeason.isClientActive() || ModSounds.MUSIC_CHRISTMAS_SURVIVAL_THEME == null) return music;
        if (this.minecraft.level == null || this.minecraft.level.dimension() != Level.OVERWORLD) return music;
        if (this.minecraft.level.random.nextFloat() < 0.30f) {
            return new Music(
                    Holder.direct(ModSounds.MUSIC_CHRISTMAS_SURVIVAL_THEME.get()),
                    music.getMinDelay(),
                    music.getMaxDelay(),
                    false
            );
        }
        return music;
    }
}

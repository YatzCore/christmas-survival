package com.christmassurvival.registry;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.music.MusicTrack;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class ModSounds {
    public static Supplier<SoundEvent> WINTER_BREEZE_LOOP;
    public static Supplier<SoundEvent> BLIZZARD_HOWL_LOOP;
    public static Supplier<SoundEvent> BLIZZARD_INDOOR_LOOP;
    public static Supplier<SoundEvent> BLIZZARD_GUST;
    public static Supplier<SoundEvent> WINTER_CALM_CHIME;
    public static Supplier<SoundEvent> SLEIGH_BELLS;
    public static Supplier<SoundEvent> SANTA_HO_HO_HO;
    public static Supplier<SoundEvent> MUSIC_SLEIGH_WALTZ;
    public static Supplier<SoundEvent> MUSIC_WINTER_BELL_CAROL;
    public static Supplier<SoundEvent> MUSIC_SNOWSTORM_LULLABY;
    public static Supplier<SoundEvent> MUSIC_HEARTH_POLKA;
    public static Supplier<SoundEvent> MUSIC_MIDNIGHT_CHIMES;
    public static Supplier<SoundEvent> MUSIC_TOY_SOLDIER_MARCH;
    public static Supplier<SoundEvent> MUSIC_CHRISTMAS_SURVIVAL_THEME;
    public static Supplier<SoundEvent> MUSIC_DISC_CHRISTMAS_SURVIVAL;

    private ModSounds() {}

    @Nullable
    public static SoundEvent forTrack(MusicTrack track) {
        if (track == null) return null;
        Supplier<SoundEvent> s = switch (track) {
            case SLEIGH_WALTZ -> MUSIC_SLEIGH_WALTZ;
            case WINTER_BELL_CAROL -> MUSIC_WINTER_BELL_CAROL;
            case SNOWSTORM_LULLABY -> MUSIC_SNOWSTORM_LULLABY;
            case HEARTH_POLKA -> MUSIC_HEARTH_POLKA;
            case MIDNIGHT_CHIMES -> MUSIC_MIDNIGHT_CHIMES;
            case TOY_SOLDIER_MARCH -> MUSIC_TOY_SOLDIER_MARCH;
        };
        return s != null ? s.get() : null;
    }

    public static SoundEvent create(String path) {
        return SoundEvent.createVariableRangeEvent(ChristmasSurvival.id(path));
    }
}

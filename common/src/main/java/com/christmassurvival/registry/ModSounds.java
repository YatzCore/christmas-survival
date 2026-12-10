package com.christmassurvival.registry;

import com.christmassurvival.ChristmasSurvival;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

public final class ModSounds {
    public static Supplier<SoundEvent> WINTER_BREEZE_LOOP;
    public static Supplier<SoundEvent> BLIZZARD_HOWL_LOOP;
    public static Supplier<SoundEvent> BLIZZARD_INDOOR_LOOP;
    public static Supplier<SoundEvent> BLIZZARD_GUST;
    public static Supplier<SoundEvent> WINTER_CALM_CHIME;
    public static Supplier<SoundEvent> SLEIGH_BELLS;
    public static Supplier<SoundEvent> SANTA_HO_HO_HO;

    private ModSounds() {}

    public static SoundEvent create(String path) {
        return SoundEvent.createVariableRangeEvent(ChristmasSurvival.id(path));
    }
}

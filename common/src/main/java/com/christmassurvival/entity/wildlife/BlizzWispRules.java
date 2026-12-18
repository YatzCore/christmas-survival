package com.christmassurvival.entity.wildlife;

import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.season.ChristmasSeasonManager;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Pure spawning, dawn/calm dissipation, snuff target selection, and elemental vulnerability rules for Blizzard-night Blizz-Wisps.
 */
public final class BlizzWispRules {
    public static final int SNUFF_COOLDOWN_TICKS = 60;
    public static final int FROST_PER_STRIKE = 14;
    public static final float FIRE_DAMAGE_MULTIPLIER = 1.75f;

    private BlizzWispRules() {}

    public static boolean canSpawnAt(WinterWeatherPhase phase, boolean isNight, boolean skyExposed, boolean blizzardsEnabled) {
        return blizzardsEnabled && phase == WinterWeatherPhase.BLIZZARD && isNight && skyExposed;
    }

    public static boolean shouldDissolve(WinterWeatherPhase phase, boolean isDay) {
        if (isDay) return true;
        return phase != WinterWeatherPhase.BLIZZARD && phase != WinterWeatherPhase.BLIZZARD_EASING;
    }

    /**
     * Outdoor flames & lanterns a Blizz-Wisp steals/snuffs: open fires, torches, candles, lit campfires,
     * and vanilla lanterns. Stormproof Frostlight Ice Lanterns are explicitly immune.
     */
    public static boolean isSnuffableLight(BlockState state) {
        if (state == null) return false;
        if ((ModBlocks.ICE_LANTERN != null && state.is(ModBlocks.ICE_LANTERN.get()))
                || (ModBlocks.CARVED_ICE_LANTERN != null && state.is(ModBlocks.CARVED_ICE_LANTERN.get()))) {
            return false;
        }
        return ChristmasSeasonManager.isExtinguishableOpenFlame(state)
                || state.is(Blocks.LANTERN)
                || state.is(Blocks.SOUL_LANTERN);
    }

    public static float fireDamageMultiplier() {
        return FIRE_DAMAGE_MULTIPLIER;
    }
}

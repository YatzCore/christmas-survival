package com.christmassurvival.entity.wildlife;

import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlizzWispRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void snuffsTorchesCampfiresAndVanillaLanterns() {
        assertTrue(BlizzWispRules.isSnuffableLight(Blocks.TORCH.defaultBlockState()));
        assertTrue(BlizzWispRules.isSnuffableLight(Blocks.WALL_TORCH.defaultBlockState()));
        assertTrue(BlizzWispRules.isSnuffableLight(Blocks.LANTERN.defaultBlockState()));
        assertTrue(BlizzWispRules.isSnuffableLight(Blocks.SOUL_LANTERN.defaultBlockState()));
        assertTrue(BlizzWispRules.isSnuffableLight(Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true)));
        assertFalse(BlizzWispRules.isSnuffableLight(Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)));
        assertFalse(BlizzWispRules.isSnuffableLight(Blocks.STONE.defaultBlockState()));
    }
    @Test
    void spawnsOnlyAtNightUnderExposedBlizzardSky() {
        assertTrue(BlizzWispRules.canSpawnAt(WinterWeatherPhase.BLIZZARD, true, true, true));
        assertFalse(BlizzWispRules.canSpawnAt(WinterWeatherPhase.BLIZZARD, false, true, true));
        assertFalse(BlizzWispRules.canSpawnAt(WinterWeatherPhase.BLIZZARD, true, false, true));
        assertFalse(BlizzWispRules.canSpawnAt(WinterWeatherPhase.HEAVY_SNOW, true, true, true));
        assertFalse(BlizzWispRules.canSpawnAt(WinterWeatherPhase.BLIZZARD, true, true, false));
    }

    @Test
    void dissolvesWhenDawnOrCalmArrives() {
        assertFalse(BlizzWispRules.shouldDissolve(WinterWeatherPhase.BLIZZARD, false));
        assertFalse(BlizzWispRules.shouldDissolve(WinterWeatherPhase.BLIZZARD_EASING, false));
        assertTrue(BlizzWispRules.shouldDissolve(WinterWeatherPhase.BLIZZARD, true));
        assertTrue(BlizzWispRules.shouldDissolve(WinterWeatherPhase.AFTER_BLIZZARD_CALM, false));
        assertTrue(BlizzWispRules.shouldDissolve(WinterWeatherPhase.CLEAR, false));
    }

    @Test
    void fireDealsBonusDamageToWisps() {
        assertTrue(BlizzWispRules.fireDamageMultiplier() > 1.0f);
    }
}

package com.christmassurvival.entity.wildlife;

import com.christmassurvival.vehicle.HorseTeam;
import com.christmassurvival.vehicle.SledControls;
import com.christmassurvival.vehicle.Surface;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReindeerRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void glowLichenCarrotsAndApplesTameReindeer() {
        assertTrue(ReindeerRules.isReindeerFood(new ItemStack(Items.GLOW_LICHEN)));
        assertTrue(ReindeerRules.isReindeerFood(new ItemStack(Items.CARROT)));
        assertTrue(ReindeerRules.isReindeerFood(new ItemStack(Items.APPLE)));
        assertFalse(ReindeerRules.isReindeerFood(new ItemStack(Items.BEEF)));

        assertTrue(ReindeerRules.tameChance(new ItemStack(Items.GLOW_LICHEN)) > ReindeerRules.tameChance(new ItemStack(Items.CARROT)));
        assertEquals(1.0f, ReindeerRules.tameChance(new ItemStack(Items.GOLDEN_APPLE)));
        assertEquals(0.0f, ReindeerRules.tameChance(new ItemStack(Items.STONE)));
    }

    @Test
    void antlersShedOnlyForAntleredAdultsInWinterAndAuroraPrancesAtNight() {
        assertTrue(ReindeerRules.canShedAntler(true, true, true));
        assertFalse(ReindeerRules.canShedAntler(false, true, true));
        assertFalse(ReindeerRules.canShedAntler(true, false, true));
        assertFalse(ReindeerRules.canShedAntler(true, true, false));

        assertTrue(ReindeerRules.shouldPranceUnderAurora(true, true, true, true));
        assertFalse(ReindeerRules.shouldPranceUnderAurora(false, true, true, true));
        assertFalse(ReindeerRules.shouldPranceUnderAurora(true, false, true, true));
        assertFalse(ReindeerRules.shouldPranceUnderAurora(true, true, false, true));
        assertFalse(ReindeerRules.shouldPranceUnderAurora(true, true, true, false));
    }

    @Test
    void reindeerTeamOutpullsHorsesInDeepSnow() {
        assertEquals(1.0, ReindeerRules.deepSnowTeamMultiplier(0.0, true, 6), 1e-9);
        assertEquals(ReindeerRules.DEEP_SNOW_TEAM_BONUS, ReindeerRules.deepSnowTeamMultiplier(1.0, true, 6), 1e-9);
        assertEquals(1.0, ReindeerRules.deepSnowTeamMultiplier(1.0, false, 6), 1e-9);

        SledControls fwd = new SledControls(true, false, false, false);
        double horsePull = HorseTeam.pull(0.35, 0.75, Surface.SNOW, 0.0, 2, fwd, false, 0.0, 6);
        double reindeerPull = HorseTeam.pull(0.35, 0.75, Surface.SNOW, 0.0, 2, fwd, false, 1.0, 6);
        assertTrue(reindeerPull > horsePull, "reindeer should pull faster in 6-layer deep snow");

        assertTrue(ReindeerRules.uphillTorqueMultiplier(1.0) > ReindeerRules.uphillTorqueMultiplier(0.0));
        assertTrue(ReindeerRules.stepMomentumKeep(1.0, 0.75) > ReindeerRules.stepMomentumKeep(0.0, 0.75));
    }
}

package com.christmassurvival.client;

import com.christmassurvival.client.SnowyGrassColor.GrassKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SnowyGrassColorTest {
    @Test
    void disabledOrDryOrIndoorGrassKeepsVanillaColor() {
        assertEquals(0.0f, SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, false, 1.5f, 1, 2, 15, 0, false, 0.5f));
        assertEquals(0.0f, SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 1.5f, 0, 0, 15, 0, true, 0.5f));
        assertEquals(0.0f, SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 1.5f, 0, 0, 2, 0, false, 0.5f));
        assertEquals(0.0f, SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 0.02f, 0, 0, 15, 0, false, 0.5f));
    }

    @Test
    void torchesMeltGrassFrostSmoothly() {
        float cold = SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 1.2f, 1, 2, 15, 0, false, 0.5f);
        float warm10 = SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 1.2f, 1, 2, 15, 10, false, 0.5f);
        float warm12 = SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 1.2f, 1, 2, 15, 12, false, 0.5f);

        assertTrue(cold > 0.5f);
        assertTrue(warm10 > 0.0f && warm10 < cold);
        assertEquals(0.0f, warm12);
    }

    @Test
    void snowloggedBladesFrostStrongerThanExposedTurf() {
        float snowloggedBlade = SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLADE, true, 1.2f, 1, 2, 15, 0, false, 0.5f);
        float bareTurf = SnowyGrassColor.computeGrassFrostAmount(
                GrassKind.GRASS_BLOCK, true, 1.2f, 0, 2, 15, 0, false, 0.5f);

        assertTrue(snowloggedBlade > bareTurf);
        assertTrue(bareTurf > 0.0f && bareTurf <= 0.42f);
        assertTrue(snowloggedBlade <= 0.78f);
    }

    @Test
    void blendWinterGrassShiftsGreenTowardCoolFrostedTone() {
        int basePlainsGreen = 0x91BD59;
        assertEquals(basePlainsGreen, SnowyGrassColor.blendWinterGrass(basePlainsGreen, 0.0f, GrassKind.GRASS_BLADE));

        int frosted = SnowyGrassColor.blendWinterGrass(basePlainsGreen, 0.65f, GrassKind.GRASS_BLADE);
        int fr = (frosted >> 16) & 0xFF;
        int fg = (frosted >> 8) & 0xFF;
        int fb = frosted & 0xFF;
        // More blue & red (cooler, paler frost) than the saturated lime base
        assertTrue(fb > (basePlainsGreen & 0xFF) + 60);
        assertTrue(fr > ((basePlainsGreen >> 16) & 0xFF));
        assertTrue(fg >= fr && fg >= fb - 15);
    }
}

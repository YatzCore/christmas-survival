package com.christmassurvival.thermal;

import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GreenhouseAndCellarRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void greenhouseRequiresSealedGlassRoofAndWarmth() {
        assertTrue(GreenhouseRules.isGreenhouseValid(RoomScan.Seal.SEALED, 4, 16, 12f));
        assertFalse(GreenhouseRules.isGreenhouseValid(RoomScan.Seal.LEAKING, 8, 16, 15f));
        assertFalse(GreenhouseRules.isGreenhouseValid(RoomScan.Seal.SEALED, 1, 16, 15f));
        assertFalse(GreenhouseRules.isGreenhouseValid(RoomScan.Seal.SEALED, 8, 16, 5f));

        assertTrue(GreenhouseRules.shouldSkipOutdoorGrowth(true, false, false, -8f, 0.1f));
        assertFalse(GreenhouseRules.shouldSkipOutdoorGrowth(true, false, true, -8f, 0.1f));
    }

    @Test
    void iceCellarValidatesUndergroundSealIceAndNoHeat() {
        assertEquals(IceCellarRules.Status.READY,
                IceCellarRules.evaluate(RoomScan.Seal.SEALED, 40, false, 8, 2f, false));
        assertEquals(IceCellarRules.Status.EXPOSED_TO_SKY,
                IceCellarRules.evaluate(RoomScan.Seal.SEALED, 40, true, 8, 2f, false));
        assertEquals(IceCellarRules.Status.NEEDS_ICE,
                IceCellarRules.evaluate(RoomScan.Seal.SEALED, 40, false, 3, 2f, false));
        assertEquals(IceCellarRules.Status.TOO_WARM,
                IceCellarRules.evaluate(RoomScan.Seal.SEALED, 40, false, 8, 12f, true));
        assertEquals(IceCellarRules.Status.NOT_SEALED,
                IceCellarRules.evaluate(RoomScan.Seal.LEAKING, 40, false, 8, 2f, false));
        assertNull(IceCellarRules.matchRecipe(new ItemStack(Items.STONE)));
    }

    @Test
    void multiblockFreezerShellCounts26OffsetsAndMapsEveryRoleAcrossAllFacings() {
        assertTrue(IceCellarRules.isShellIce(Blocks.ICE.defaultBlockState()));
        assertTrue(IceCellarRules.isShellIce(Blocks.PACKED_ICE.defaultBlockState()));
        assertTrue(IceCellarRules.isShellIce(Blocks.BLUE_ICE.defaultBlockState()));
        assertFalse(IceCellarRules.isShellIce(Blocks.SNOW_BLOCK.defaultBlockState()));

        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int count = 0;
            Set<IceCellarRules.VaultRole> seen = EnumSet.noneOf(IceCellarRules.VaultRole.class);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (!IceCellarRules.isShellOffset(dx, dy, dz)) continue;
                        count++;
                        seen.add(IceCellarRules.roleForWorldOffset(dx, dy, dz, facing));
                    }
                }
            }
            assertEquals(IceCellarRules.SHELL_BLOCKS, count);
            assertEquals(EnumSet.allOf(IceCellarRules.VaultRole.class), seen,
                    "All 12 freezer visual roles must map cleanly for facing " + facing);
        }
        // Specific orientation sanity check: NORTH facing puts TL at East-Top-North (+1, +1, -1)
        assertEquals(IceCellarRules.VaultRole.FRONT_TL, IceCellarRules.roleForWorldOffset(1, 1, -1, Direction.NORTH));
        assertEquals(IceCellarRules.VaultRole.FRONT_BR, IceCellarRules.roleForWorldOffset(-1, -1, -1, Direction.NORTH));
        assertEquals(IceCellarRules.VaultRole.ROOF_CAP, IceCellarRules.roleForWorldOffset(0, 1, 0, Direction.EAST));
    }

    @Test
    void conservatoryHeaterAcceptsFuelWaterAndMaintainsSealedSpringWarmth() {
        assertTrue(GreenhouseHeaterRules.fuelTicksFor(new ItemStack(Items.COAL)) >= 7200);
        assertTrue(GreenhouseHeaterRules.fuelTicksFor(new ItemStack(Items.OAK_LOG)) >= 3600);
        assertEquals(0, GreenhouseHeaterRules.fuelTicksFor(new ItemStack(Items.COBBLESTONE)));

        assertEquals(12000, GreenhouseHeaterRules.waterTicksFor(new ItemStack(Items.WATER_BUCKET)));
        assertEquals(1500, GreenhouseHeaterRules.waterTicksFor(new ItemStack(Items.SNOWBALL)));
        assertEquals(0, GreenhouseHeaterRules.waterTicksFor(new ItemStack(Items.OAK_LOG)));

        assertEquals(GreenhouseHeaterRules.TARGET_GREENHOUSE_C,
                GreenhouseHeaterRules.roomTargetC(-18f, RoomScan.Seal.SEALED, true, false), 0.01f);
        assertEquals(GreenhouseHeaterRules.TARGET_GREENHOUSE_C + GreenhouseHeaterRules.HUMID_BONUS_C,
                GreenhouseHeaterRules.roomTargetC(-18f, RoomScan.Seal.SEALED, true, true), 0.01f);
        assertEquals(-18f, GreenhouseHeaterRules.roomTargetC(-18f, RoomScan.Seal.SEALED, false, true), 0.01f);
    }
}

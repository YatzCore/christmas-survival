package com.christmassurvival.vehicle;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SleighRulesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void onlyTamedOwnedHorsesDonkeysAndMules() {
        for (EntityType<?> t : new EntityType<?>[]{EntityType.HORSE, EntityType.DONKEY, EntityType.MULE}) {
            assertTrue(SleighRules.canHitch(t, true, true), t.toString());
            assertFalse(SleighRules.canHitch(t, false, true), "untamed " + t);
            assertFalse(SleighRules.canHitch(t, true, false), "not owned " + t);
        }
        for (EntityType<?> t : new EntityType<?>[]{EntityType.LLAMA, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE, EntityType.WOLF}) {
            assertFalse(SleighRules.canHitch(t, true, true), t.toString());
        }
    }

    @Test
    void sleighTuningIsTheSpecs() {
        assertEquals(1.375f, VehicleTuning.SLEIGH.stepUpWithTeam());
        assertEquals(1.3, VehicleTuning.SLEIGH.gripScale());
        assertEquals(1.4, VehicleTuning.SLEIGH.width());
        assertFalse(VehicleTuning.SLEIGH.canCrashEject());
        assertFalse(VehicleTuning.SLEIGH.driftCapable());
    }
}

package com.christmassurvival.vehicle;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Foals and ridden animals don't go in the shafts. */
class SleighHitchFoalAndRiddenTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void anAdultUnriddenTamedOwnedAnimalHitches() {
        for (EntityType<?> t : new EntityType<?>[]{EntityType.HORSE, EntityType.DONKEY, EntityType.MULE}) {
            assertTrue(SleighRules.canHitch(t, true, true, false, false), t.toString());
        }
    }

    @Test
    void aFoalCannotBeHitched() {
        for (EntityType<?> t : new EntityType<?>[]{EntityType.HORSE, EntityType.DONKEY, EntityType.MULE}) {
            assertFalse(SleighRules.canHitch(t, true, true, true, false), "foal " + t);
        }
    }

    @Test
    void aRiddenAnimalCannotBeHitched() {
        for (EntityType<?> t : new EntityType<?>[]{EntityType.HORSE, EntityType.DONKEY, EntityType.MULE}) {
            assertFalse(SleighRules.canHitch(t, true, true, false, true), "ridden " + t);
        }
    }

    @Test
    void theOldRulesStillApply() {
        assertFalse(SleighRules.canHitch(EntityType.HORSE, false, true, false, false), "untamed");
        assertFalse(SleighRules.canHitch(EntityType.HORSE, true, false, false, false), "not owned");
        assertFalse(SleighRules.canHitch(EntityType.LLAMA, true, true, false, false), "llama");
    }
}

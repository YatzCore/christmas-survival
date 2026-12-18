package com.christmassurvival.vehicle;

import com.christmassurvival.registry.ModEntities;
import net.minecraft.world.entity.EntityType;

/** Which animals may pull a horse sleigh. Pure rules. */
public final class SleighRules {
    private SleighRules() {}

    /** A horse, donkey, mule, or tamed reindeer that is tamed and owned by the player hitching it. */
    public static boolean canHitch(EntityType<?> type, boolean tamed, boolean ownedByPlayer) {
        boolean validSpecies = type == EntityType.HORSE || type == EntityType.DONKEY || type == EntityType.MULE
                || (ModEntities.REINDEER != null && type == ModEntities.REINDEER.get());
        return validSpecies && tamed && ownedByPlayer;
    }

    /** As above, and only a grown animal nobody is riding (no foals, no ridden horses in the shafts). */
    public static boolean canHitch(EntityType<?> type, boolean tamed, boolean ownedByPlayer, boolean baby, boolean hasPassengers) {
        return !baby && !hasPassengers && canHitch(type, tamed, ownedByPlayer);
    }
}

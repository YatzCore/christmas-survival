package com.christmassurvival.vehicle;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import org.jetbrains.annotations.Nullable;

/**
 * Who is hitched to a sled. The wolf's own lead (held by the sled, saved with the wolf by vanilla) is the source of
 * truth, checked against the sled's dog list, so nothing extra has to be rebuilt when worlds load.
 */
public final class SledHitch {
    private SledHitch() {}

    @Nullable
    public static SledEntity sledOf(Entity entity) {
        if (entity instanceof Leashable leashable && leashable.getLeashHolder() instanceof SledEntity sled
                && sled.hasDog(entity.getUUID())) {
            return sled;
        }
        return null;
    }

    public static boolean isHitched(Entity entity) {
        return sledOf(entity) != null;
    }

    /** Hitched dogs shrug off what their own sled does to them: walls, crowding, falls, crashes. */
    public static boolean ignoresDamage(Entity entity, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.FALL)
                || source.is(DamageTypes.FLY_INTO_WALL)) && isHitched(entity);
    }

    public enum HitchedClick { UNHITCH, BLOCK, NORMAL }

    /** A click on an animal: not on a sled's lead, normal; empty hand, unhitch into the hand; anything else, nothing. */
    public static HitchedClick hitchedAnimalInteraction(boolean leashedToVehicle, boolean emptyHand) {
        if (!leashedToVehicle) return HitchedClick.NORMAL;
        return emptyHand ? HitchedClick.UNHITCH : HitchedClick.BLOCK;
    }

    /**
     * As above, for the hand that clicked and whether the player rides the vehicle the animal is hitched to. Only
     * the main hand acts: the client retries a failed main-hand click with the (usually empty) off hand, which
     * must not unhitch. A rider of that vehicle never unhitches (dismount first).
     */
    public static HitchedClick hitchedAnimalInteraction(boolean leashedToVehicle, boolean emptyHand, boolean mainHand,
                                                        boolean riderOfThatVehicle) {
        if (!leashedToVehicle) return HitchedClick.NORMAL;
        if (!mainHand || riderOfThatVehicle) return HitchedClick.BLOCK;
        return emptyHand ? HitchedClick.UNHITCH : HitchedClick.BLOCK;
    }

    /** Any other hurt unhitches the dog. */
    public static void afterHurt(Entity entity) {
        SledEntity sled = sledOf(entity);
        if (sled != null) sled.unhitch(entity);
    }

    /** Set while a sled places its dogs on this client, so its own placement is not mistaken for a server update. */
    private static boolean placing;

    /**
     * Whether a position or head update for a hitched dog should be dropped: on the client that places the dogs
     * itself (the driver's), the server's view is older and from its own copy of the line, and the two would fight
     * every tick (the dog flickers back and forth). The sled's own placement always goes through.
     */
    public static boolean ignoresServerMove(boolean clientSide, boolean placedHere, boolean ownPlacement) {
        return clientSide && placedHere && !ownPlacement;
    }

    public static boolean ignoresServerMove(Entity entity) {
        if (!entity.level().isClientSide || !(entity instanceof Leashable leashable)
                || !(leashable.getLeashHolder() instanceof SledEntity sled)) {
            return false;
        }
        return ignoresServerMove(true, sled.placesDogHere(entity), placing);
    }

    /** Runs the sled's own client-side placement of a dog. */
    static void placeLocally(Runnable placement) {
        placing = true;
        try {
            placement.run();
        } finally {
            placing = false;
        }
    }
}

package com.christmassurvival.entity.wildlife;

import com.christmassurvival.entity.EvilSnowmanEntity;
import com.christmassurvival.entity.KrampusEntity;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * Pure wind-up charge, patrol mode, perimeter ring math, uniform dye mapping, and target selection rules for Wind-Up Nutcrackers.
 */
public final class NutcrackerRules {
    public enum Mode {
        GUARD_POST(0),
        TREE_PATROL(1);

        public final int id;

        Mode(int id) {
            this.id = id;
        }

        public static Mode byId(int id) {
            return id == 1 ? TREE_PATROL : GUARD_POST;
        }
    }

    public static final int MAX_WIND_TICKS = 24000;
    public static final int WIND_PER_TURN = 8000;
    public static final int PATROL_STEPS = 8;

    private NutcrackerRules() {}

    /**
     * Patrol ring radius safely outside a Christmas Tree's boughs so the Nutcracker visibly circles
     * the tree instead of disappearing inside the canopy.
     */
    public static double patrolRadiusFor(@Nullable TreeStage stage) {
        if (stage == null) return 2.8;
        return switch (stage) {
            case POTTED -> 1.8;
            case SMALL -> 2.4;
            case MEDIUM -> 2.9;
            case BIG -> 3.5;
            case HUGE -> 4.2;
        };
    }

    /** Octagonal/polygonal perimeter offset at step {@code stepIndex} around {@code totalSteps}. */
    public static int[] perimeterOffset(int stepIndex, int totalSteps, double radius) {
        int steps = Math.max(4, totalSteps);
        double angle = (Math.PI * 2.0 * (Math.floorMod(stepIndex, steps))) / steps;
        return new int[]{
                (int) Math.round(Math.cos(angle) * radius),
                (int) Math.round(Math.sin(angle) * radius)
        };
    }

    public static int windUp(int currentTicks, int addTicks) {
        return Math.min(MAX_WIND_TICKS, Math.max(0, currentTicks) + Math.max(0, addTicks));
    }

    public static boolean isWound(int windTicks) {
        return windTicks > 0;
    }

    public static Mode nextMode(Mode current) {
        return current == Mode.GUARD_POST ? Mode.TREE_PATROL : Mode.GUARD_POST;
    }

    /** Auto-aggro threats: Evil Snowmen, Krampus, and nighttime monsters (excluding Creepers so trees don't blow up). */
    public static boolean isAutoTarget(LivingEntity target) {
        if (target == null || !target.isAlive()) return false;
        if (target instanceof EvilSnowmanEntity || target instanceof KrampusEntity) return true;
        return target instanceof Enemy && !(target instanceof Creeper);
    }

    /** Bonus damage against winter threats (Evil Snowmen, Krampus, Blizz-Wisps). */
    public static float bonusDamageVs(LivingEntity target, float baseDamage) {
        if (target instanceof EvilSnowmanEntity || target instanceof KrampusEntity || target instanceof BlizzWispEntity) {
            return baseDamage + 3.0f;
        }
        return baseDamage;
    }

    /** Maps standard Minecraft dyes to the 6 crisp Nutcracker uniform palettes (0..5). */
    public static int uniformFromDye(DyeColor color) {
        return switch (color) {
            case BLUE, LIGHT_BLUE, CYAN -> 1;
            case GREEN, LIME -> 2;
            case PURPLE, MAGENTA, PINK -> 3;
            case WHITE, LIGHT_GRAY -> 4;
            case BLACK, GRAY -> 5;
            default -> 0; // Red, Orange, Yellow, Brown -> classic Royal Red
        };
    }
}

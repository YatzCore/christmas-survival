package com.christmassurvival.thermal;

import com.christmassurvival.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pure thermal, fuel, and humidity rules for the Copper & Cast-Iron Conservatory Heater
 * ({@code greenhouse_heater}): a low-chore, smokeless slow-combustion greenhouse stove.
 */
public final class GreenhouseHeaterRules {
    public static final int MAX_FUEL_TICKS = 48000;   // 40 minutes unattended reserve
    public static final int MAX_WATER_TICKS = 24000;  // 20 minutes copper humidifier basin
    public static final float TARGET_GREENHOUSE_C = 18.0f;
    public static final float HUMID_BONUS_C = 1.0f;
    public static final int HUMIDIFY_RADIUS = 4;

    private GreenhouseHeaterRules() {}

    /** Burn ticks added by one item of heating fuel, or 0 if not accepted as fuel. */
    public static int fuelTicksFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        if (FirewoodRules.isSeasonedFirewood(stack)) return 6000;
        if (FirewoodRules.isSplitFirewood(stack)) return 4000;
        if (ModItems.CURSED_COAL != null && stack.is(ModItems.CURSED_COAL.get())) return 9600;
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) return 7200;
        if (stack.is(Items.COAL_BLOCK)) return MAX_FUEL_TICKS;
        if (stack.is(Items.BLAZE_ROD)) return 12000;
        if (stack.is(Items.BLAZE_POWDER)) return 4800;
        if (FirewoodRules.isChoppableLog(stack)) return 3600;
        if (stack.is(ItemTags.PLANKS) || (stack.getItem() instanceof BlockItem
                && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("_planks"))) {
            return 1800;
        }
        if (stack.is(Items.STICK)) return 600;
        return 0;
    }

    /** Humidifier basin ticks added by water buckets, snow, or ice, or 0 if not water/snow/ice. */
    public static int waterTicksFor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        if (stack.is(Items.WATER_BUCKET)) return 12000;
        if (stack.is(Items.ICE) || stack.is(Items.PACKED_ICE) || stack.is(Items.BLUE_ICE) || stack.is(Items.SNOW_BLOCK)) {
            return 3000;
        }
        if (stack.is(Items.SNOWBALL)) return 1500;
        return 0;
    }

    /** Gentle target room temperature (°C) maintained across a sealed greenhouse while lit. */
    public static float roomTargetC(float outsideC, RoomScan.Seal seal, boolean lit, boolean humid) {
        if (!lit) return outsideC;
        float desired = TARGET_GREENHOUSE_C + (humid ? HUMID_BONUS_C : 0f);
        if (seal == RoomScan.Seal.SEALED) {
            return Math.max(outsideC, desired);
        }
        return Math.min(desired, outsideC + 8.0f);
    }

    /** Smoothly approaches {@code targetC} per 1-second thermal step. */
    public static float stepRoomC(float currentC, float targetC) {
        if (Float.isNaN(currentC)) return targetC;
        float next = currentC + (targetC - currentC) * 0.35f;
        return Math.abs(targetC - next) < 0.1f ? targetC : next;
    }
}

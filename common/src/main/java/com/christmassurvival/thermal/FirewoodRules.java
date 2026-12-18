package com.christmassurvival.thermal;

import com.christmassurvival.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.RotatedPillarBlock;

/**
 * Pure firewood splitting, seasoning, burn duration, and Black Banya smoke-reduction rules.
 */
public final class FirewoodRules {
    public static final int SPLIT_PER_LOG = 4;
    public static final int RHYTHM_BONUS_FIREWOOD = 1;
    public static final int SPLIT_FUEL_TICKS = 350;
    public static final int SEASONED_FUEL_TICKS = 550;
    public static final int DRY_WOOD_TICKS = 450;
    public static final float SEASONED_SMOKE_MULT = 0.45f;
    public static final float SEASONING_RANDOM_TICK_CHANCE = 0.20f;

    private FirewoodRules() {}

    public static int requiredChops(ItemStack axe) {
        if (axe != null && axe.getItem() instanceof TieredItem ti) {
            return ti.getTier().getSpeed() >= 6.0f ? 2 : 3;
        }
        return 2;
    }

    public static boolean isRhythmWindow(long elapsedTicks) {
        return elapsedTicks >= 4L && elapsedTicks <= 20L;
    }

    public static boolean isChoppableLog(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(ItemTags.LOGS_THAT_BURN) || stack.is(ItemTags.LOGS)) return true;
        if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof RotatedPillarBlock) {
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            return path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_stem") || path.endsWith("_hyphae");
        }
        return false;
    }

    public static boolean canChopWith(ItemStack log, ItemStack tool) {
        return isChoppableLog(log) && tool != null && !tool.isEmpty()
                && (tool.getItem() instanceof AxeItem || tool.is(ItemTags.AXES));
    }

    public static boolean isSplitFirewood(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && ModItems.SPLIT_FIREWOOD != null && stack.is(ModItems.SPLIT_FIREWOOD.get());
    }

    public static boolean isSeasonedFirewood(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && ModItems.SEASONED_FIREWOOD != null && stack.is(ModItems.SEASONED_FIREWOOD.get());
    }

    public static int firewoodFuelTicks(ItemStack stack) {
        if (isSeasonedFirewood(stack)) return SEASONED_FUEL_TICKS;
        if (isSplitFirewood(stack)) return SPLIT_FUEL_TICKS;
        return 0;
    }

    public static float blackSmokeRate(float baseRate, boolean seasonedBurn) {
        return seasonedBurn ? baseRate * SEASONED_SMOKE_MULT : baseRate;
    }
}

package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Felt gets wet: valenki and mittens soak through when you are soaked (and valenki when you wade), and wet felt keeps
 * no warmth. They dry slowly on you by a fire, or quickly in a Russian stove's niche (pechurka).
 *
 * <p>The flag only flips at wet/dry transitions: every change to a worn stack counts as re-equipping it. Mittens pinned
 * to a garment live in its pinned-trinkets data, so that data is rewritten with the changed mittens.
 */
public final class WetClothes {
    private WetClothes() {}

    public static boolean canGetWet(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ModWearables.VALENKI.get()) || stack.is(ModWearables.MITTENS.get()));
    }

    public static boolean isWet(ItemStack stack) {
        return !stack.isEmpty() && ModDataComponents.WET != null && Boolean.TRUE.equals(stack.get(ModDataComponents.WET.get()));
    }

    public static void setWet(ItemStack stack, boolean wet) {
        if (ModDataComponents.WET == null || stack.isEmpty()) return;
        if (wet) stack.set(ModDataComponents.WET.get(), true);
        else stack.remove(ModDataComponents.WET.get());
    }

    public static void appendTooltip(ItemStack stack, List<Component> tooltip) {
        if (isWet(stack)) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.wet").withStyle(ChatFormatting.AQUA));
        }
    }

    /** Soaks the worn felt: everything when {@code all}, else only the valenki (wading). Returns true if anything changed. */
    public static boolean wetWorn(ServerPlayer player, boolean all) {
        return change(player, true, all);
    }

    /** By a fire or in a warm house, worn wet felt dries now and then (about once in two minutes). */
    public static boolean dryWornSlowly(ServerPlayer player, RandomSource random) {
        return random.nextInt(240) == 0 && change(player, false, true);
    }

    private static boolean change(ServerPlayer player, boolean wet, boolean all) {
        boolean changed = false;
        for (EquipmentSlot slot : WearableQuery.ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            if (canGetWet(stack) && (all || stack.is(ModWearables.VALENKI.get())) && isWet(stack) != wet) {
                setWet(stack, wet);
                changed = true;
            }
            PinnedTrinkets pins = stack.get(ModDataComponents.PINNED_TRINKETS.get());
            if (pins == null || pins.isEmpty() || !all) continue;
            Map<TrinketSlot, ItemStack> map = new EnumMap<>(TrinketSlot.class);
            boolean pinChanged = false;
            for (Map.Entry<TrinketSlot, ItemStack> e : pins.asMap().entrySet()) {
                ItemStack pin = e.getValue();
                if (canGetWet(pin) && isWet(pin) != wet) {
                    pin = pin.copy();
                    setWet(pin, wet);
                    pinChanged = true;
                }
                map.put(e.getKey(), pin);
            }
            if (pinChanged) {
                stack.set(ModDataComponents.PINNED_TRINKETS.get(), new PinnedTrinkets(map));
                changed = true;
            }
        }
        if (all) {
            for (ItemStack acc : WearableQuery.bridge().equipped(player)) {
                if (canGetWet(acc) && isWet(acc) != wet) {
                    setWet(acc, wet);
                    changed = true;
                }
            }
        }
        return changed;
    }
}

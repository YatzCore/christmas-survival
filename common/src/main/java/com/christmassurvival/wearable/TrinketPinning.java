package com.christmassurvival.wearable;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Predicate;

/** Pure rules for pinning trinkets onto armor: one per category, on the right armor, cursed pins stay put. */
public final class TrinketPinning {
    public record PinResult(PinnedTrinkets pins, ItemStack displaced) {}

    public record UnpinResult(PinnedTrinkets remaining, ItemStack removed) {}

    /** Curse of Binding (vanilla's "prevent armor change") locks a pinned trinket onto its armor. */
    public static final Predicate<ItemStack> CURSED =
            s -> EnchantmentHelper.has(s, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);

    private TrinketPinning() {}

    @Nullable
    public static PinResult pin(PinnedTrinkets existing, EquipmentSlot armorSlot, TrinketSlot slot, ItemStack trinket) {
        return pin(existing, armorSlot, slot, trinket, s -> false);
    }

    /** Null if the trinket cannot go on this armor, or a locked trinket already holds its category. */
    @Nullable
    public static PinResult pin(PinnedTrinkets existing, EquipmentSlot armorSlot, TrinketSlot slot, ItemStack trinket,
                                Predicate<ItemStack> locked) {
        if (trinket.isEmpty() || !slot.canPinOnto(armorSlot)) return null;
        ItemStack displaced = existing.asMap().getOrDefault(slot, ItemStack.EMPTY);
        if (!displaced.isEmpty() && locked.test(displaced)) return null;
        return new PinResult(existing.with(slot, trinket.copyWithCount(1)), displaced.copy());
    }

    /** Takes off the first unlocked pin (in category order); null if nothing can come off. */
    @Nullable
    public static UnpinResult unpinOne(PinnedTrinkets existing, Predicate<ItemStack> locked) {
        for (Map.Entry<TrinketSlot, ItemStack> e : existing.asMap().entrySet()) {
            if (locked.test(e.getValue())) continue;
            return new UnpinResult(existing.with(e.getKey(), ItemStack.EMPTY), e.getValue().copy());
        }
        return null;
    }

    /** The armor slot this stack can carry pins for, or null if it is not pinnable armor. */
    @Nullable
    public static EquipmentSlot pinnableSlot(ItemStack armor) {
        if (armor.isEmpty() || !armor.is(WearableTags.PINNABLE_ARMOR)) return null;
        Equipable equipable = Equipable.get(armor);
        return equipable == null ? null : equipable.getEquipmentSlot();
    }

    /** Writes {@code pins} onto {@code armor}, dropping the component when nothing is pinned. */
    public static void store(ItemStack armor, PinnedTrinkets pins) {
        if (pins.isEmpty()) armor.remove(ModDataComponents.PINNED_TRINKETS.get());
        else armor.set(ModDataComponents.PINNED_TRINKETS.get(), pins);
    }

}

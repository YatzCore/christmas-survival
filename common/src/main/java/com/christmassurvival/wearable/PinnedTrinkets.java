package com.christmassurvival.wearable;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Trinkets pinned onto an armor piece (the fallback when Accessories is not installed): at most one
 * per {@link TrinketSlot} category. Equality compares the stacks by item + components so the
 * component behaves like vanilla's container contents.
 */
public final class PinnedTrinkets {
    public static final PinnedTrinkets EMPTY = new PinnedTrinkets(Map.of());

    public static final Codec<PinnedTrinkets> CODEC = Codec.unboundedMap(TrinketSlot.CODEC, ItemStack.CODEC)
            .xmap(PinnedTrinkets::new, p -> p.pins);
    public static final StreamCodec<RegistryFriendlyByteBuf, PinnedTrinkets> STREAM_CODEC =
            ByteBufCodecs.<RegistryFriendlyByteBuf, TrinketSlot, ItemStack, Map<TrinketSlot, ItemStack>>map(
                    n -> new EnumMap<>(TrinketSlot.class), TrinketSlot.STREAM_CODEC, ItemStack.STREAM_CODEC)
                    .map(PinnedTrinkets::new, p -> p.pins);

    private final Map<TrinketSlot, ItemStack> pins;

    public PinnedTrinkets(Map<TrinketSlot, ItemStack> pins) {
        EnumMap<TrinketSlot, ItemStack> copy = new EnumMap<>(TrinketSlot.class);
        pins.forEach((slot, stack) -> {
            if (!stack.isEmpty()) copy.put(slot, stack.copyWithCount(1));
        });
        this.pins = Collections.unmodifiableMap(copy);
    }

    public static PinnedTrinkets of(ItemStack armor) {
        PinnedTrinkets p = armor.get(ModDataComponents.PINNED_TRINKETS.get());
        return p == null ? EMPTY : p;
    }

    public Map<TrinketSlot, ItemStack> asMap() {
        return pins;
    }

    public Collection<ItemStack> stacks() {
        return pins.values();
    }

    public boolean isEmpty() {
        return pins.isEmpty();
    }

    public boolean contains(Item item) {
        for (ItemStack stack : pins.values()) {
            if (stack.is(item)) return true;
        }
        return false;
    }

    /** A copy with {@code trinket} in {@code slot}, replacing whatever was pinned there. */
    public PinnedTrinkets with(TrinketSlot slot, ItemStack trinket) {
        EnumMap<TrinketSlot, ItemStack> next = new EnumMap<>(TrinketSlot.class);
        next.putAll(pins);
        next.put(slot, trinket);
        return new PinnedTrinkets(next);
    }

    public void appendTooltip(List<Component> tooltip) {
        for (ItemStack stack : pins.values()) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.pinned", stack.getHoverName())
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PinnedTrinkets other) || other.pins.size() != pins.size()) return false;
        for (Map.Entry<TrinketSlot, ItemStack> e : pins.entrySet()) {
            ItemStack theirs = other.pins.get(e.getKey());
            if (theirs == null || !ItemStack.matches(e.getValue(), theirs)) return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int h = 1;
        for (Map.Entry<TrinketSlot, ItemStack> e : pins.entrySet()) {
            h = 31 * h + e.getKey().hashCode() * 17 + ItemStack.hashItemAndComponents(e.getValue());
        }
        return h;
    }
}

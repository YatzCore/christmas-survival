package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.List;

/** Effect lines under a wearable's name: {@code <descriptionId>.tooltip.0 .. n-1}. */
public final class WearableTooltips {
    private WearableTooltips() {}

    public static void appendEffects(Item item, int lines, List<Component> tooltip) {
        for (int i = 0; i < lines; i++) {
            tooltip.add(Component.translatable(item.getDescriptionId() + ".tooltip." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}

package com.christmassurvival.fishing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Passive Ice Fishing Tip-Up (Zherlitsa). Placed directly onto an open Ice Hole; when a fish strikes,
 * its bright red spring-flag snaps upright with an audible twang.
 */
public class TipUpItem extends Item {
    public TipUpItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.tip_up.0").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.christmassurvival.tip_up.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

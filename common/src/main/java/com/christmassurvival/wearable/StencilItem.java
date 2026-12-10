package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A reusable Ugly Sweater stencil: sweater + stencil + dye adds a pattern layer. */
public class StencilItem extends Item {
    private final StencilPattern pattern;

    public StencilItem(Properties properties, StencilPattern pattern) {
        super(properties);
        this.pattern = pattern;
    }

    public StencilPattern getPattern() {
        return pattern;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.christmassurvival.stencil").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.christmassurvival.stencil.bonus." + pattern.getSerializedName())
                .withStyle(ChatFormatting.DARK_GREEN));
    }
}

package com.christmassurvival.gift;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Festive wrapping paper used to disguise any sealed Gift Box (cosmetic + hides box tier for trolling).
 * Can be applied in a crafting grid (2x2 or 3x3) or by right-clicking a placed gift box.
 */
public class WrappingPaperItem extends Item {
    private final GiftWrapStyle wrapStyle;

    public WrappingPaperItem(GiftWrapStyle wrapStyle, Properties properties) {
        super(properties);
        this.wrapStyle = wrapStyle;
    }

    public GiftWrapStyle getWrapStyle() {
        return wrapStyle;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.christmassurvival.wrapping_paper")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}

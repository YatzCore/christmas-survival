package com.christmassurvival.food;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Something raw that bakes only in a Russian stove (raw pirozhki, a pot of borscht to stew, karavai dough). */
public class PechRawItem extends Item {
    public PechRawItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.bake_in_pech").withStyle(ChatFormatting.GRAY));
    }
}

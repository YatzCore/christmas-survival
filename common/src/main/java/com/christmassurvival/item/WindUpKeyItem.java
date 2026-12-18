package com.christmassurvival.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Brass wind-up key used to wind Nutcracker Guardians and toggle Guard Post / Tree Patrol mode.
 */
public class WindUpKeyItem extends Item {
    public WindUpKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.wind_up_key").withStyle(ChatFormatting.GOLD));
    }
}

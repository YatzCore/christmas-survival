package com.christmassurvival.food;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Warm festive treat used via entity interaction (handled in {@link FoodEntityInteraction}) to safely
 * thaw crystal-frozen mobs/villagers/pets or warm &amp; heal friendly animals.
 */
public class WarmPetTreatItem extends Item {
    public WarmPetTreatItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.warm_pet_treat").withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

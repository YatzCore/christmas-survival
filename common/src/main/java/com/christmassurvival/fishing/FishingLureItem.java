package com.christmassurvival.fishing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A lure for the ice fishing rod (mormyshka, blesna, stukalka): fitted in the rod's lure slot, it picks the fish. */
public class FishingLureItem extends Item {
    private final FishingLure lure;

    public FishingLureItem(FishingLure lure, Properties properties) {
        super(properties);
        this.lure = lure;
    }

    public FishingLure lure() {
        return lure;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival." + lure.id()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.christmassurvival.lure_hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

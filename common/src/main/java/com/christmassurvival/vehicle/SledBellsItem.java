package com.christmassurvival.vehicle;

import com.christmassurvival.wearable.WearableTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** A leather strap with three gold bells. Used on a placed sled it ties on (see {@link SledEntity#interact}). */
public class SledBellsItem extends Item {
    public static final int EFFECT_LINES = 2;

    public SledBellsItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        WearableTooltips.appendEffects(this, EFFECT_LINES, tooltip);
    }
}

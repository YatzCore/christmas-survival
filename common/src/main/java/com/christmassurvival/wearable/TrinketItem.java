package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A small wearable: worn in an Accessories slot when that mod is installed, otherwise pinned onto an
 * armor piece in a crafting grid.
 */
public class TrinketItem extends Item {
    private final TrinketSlot slot;
    private final int effectLines;

    public TrinketItem(Properties properties, TrinketSlot slot, int effectLines) {
        super(properties);
        this.slot = slot;
        this.effectLines = effectLines;
    }

    public TrinketSlot getSlot() {
        return slot;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        WetClothes.appendTooltip(stack, tooltip);
        WearableTooltips.appendEffects(this, effectLines, tooltip);
        tooltip.add(Component.translatable("tooltip.christmassurvival.trinket." + slot.getSerializedName())
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}

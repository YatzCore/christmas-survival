package com.christmassurvival.fishing;

import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Cold-water winter fish item carrying optional rolled {@link FishCatchData} (weight, trophy badge, angler name).
 */
public class WinterFishItem extends Item {
    private final WinterFishSpecies species;
    private final String flavorTooltipKey;

    public WinterFishItem(Properties properties, WinterFishSpecies species, String flavorTooltipKey) {
        super(properties);
        this.species = species;
        this.flavorTooltipKey = flavorTooltipKey;
    }

    public WinterFishSpecies getSpecies() {
        return species;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FishCatchData data = ModDataComponents.FISH_CATCH != null ? stack.get(ModDataComponents.FISH_CATCH.get()) : null;
        if (data != null) {
            if (data.trophy()) {
                tooltip.add(Component.translatable("tooltip.christmassurvival.fish_trophy", data.formattedWeight())
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else {
                tooltip.add(Component.translatable("tooltip.christmassurvival.fish_weight", data.formattedWeight())
                        .withStyle(ChatFormatting.AQUA));
            }
            if (!data.anglerName().isEmpty()) {
                tooltip.add(Component.translatable("tooltip.christmassurvival.fish_angler", data.anglerName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (flavorTooltipKey != null) {
            tooltip.add(Component.translatable(flavorTooltipKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

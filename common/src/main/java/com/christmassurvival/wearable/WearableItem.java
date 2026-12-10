package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A festive wearable worn in an armor slot. Real armor values come from its material; the look comes
 * from the 3D wearables layer (the material has no vanilla texture layers).
 */
public class WearableItem extends ArmorItem {
    private final WearableSet set;
    private final int effectLines;

    public WearableItem(Holder<ArmorMaterial> material, Type type, Properties properties, WearableSet set, int effectLines) {
        super(material, type, properties);
        this.set = set;
        this.effectLines = effectLines;
    }

    public WearableSet getSet() {
        return set;
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        net.minecraft.world.InteractionResult linked = WearableLightLink.useOn(context);
        return linked != net.minecraft.world.InteractionResult.PASS ? linked : super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        WetClothes.appendTooltip(stack, tooltip);
        WearableTooltips.appendEffects(this, effectLines, tooltip);
        if (set != WearableSet.NONE) {
            tooltip.add(Component.translatable(set.tooltipKey()).withStyle(ChatFormatting.GOLD));
        }
        PinnedTrinkets pins = stack.get(ModDataComponents.PINNED_TRINKETS.get());
        if (pins != null) {
            pins.appendTooltip(tooltip);
        }
        SweaterPattern pattern = stack.get(ModDataComponents.SWEATER_PATTERN.get());
        if (pattern != null) {
            pattern.appendTooltip(tooltip);
        }
        if (Boolean.TRUE.equals(stack.get(ModDataComponents.LIGHT_STRUNG.get()))) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.light_strung").withStyle(ChatFormatting.YELLOW));
        }
    }
}

package com.christmassurvival.tree;

import com.christmassurvival.registry.ModItems;
import net.minecraft.world.item.ItemStack;

/** Visual style of the ORNAMENTS slot on a Christmas tree. */
public enum OrnamentStyle {
    FESTIVE,
    SOVIET;

    public static OrnamentStyle fromStack(ItemStack stack) {
        if (stack != null && !stack.isEmpty() && ModItems.SOVIET_GLASS_ORNAMENTS != null
                && stack.is(ModItems.SOVIET_GLASS_ORNAMENTS.get())) {
            return SOVIET;
        }
        return FESTIVE;
    }
}

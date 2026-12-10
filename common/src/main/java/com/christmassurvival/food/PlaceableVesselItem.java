package com.christmassurvival.food;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Empty vessel item (Ceramic Mug or Clay Pot) that can be placed directly onto sturdy surfaces as decor.
 */
public class PlaceableVesselItem extends Item {
    private final @Nullable Supplier<? extends Block> blockSupplier;
    private final @Nullable MugType mugType;
    private final SoundEvent placeSound;
    private final String tooltipKey;

    public PlaceableVesselItem(Properties properties, Supplier<? extends Block> blockSupplier,
                               SoundEvent placeSound, String tooltipKey) {
        super(properties);
        this.blockSupplier = blockSupplier;
        this.mugType = null;
        this.placeSound = placeSound;
        this.tooltipKey = tooltipKey;
    }

    public PlaceableVesselItem(Properties properties, MugType mugType, SoundEvent placeSound, String tooltipKey) {
        super(properties);
        this.blockSupplier = null;
        this.mugType = mugType;
        this.placeSound = placeSound;
        this.tooltipKey = tooltipKey;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (mugType != null) {
            return FoodPlacement.tryPlaceMug(context, mugType);
        }
        return FoodPlacement.tryPlaceBlock(context, blockSupplier, placeSound);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

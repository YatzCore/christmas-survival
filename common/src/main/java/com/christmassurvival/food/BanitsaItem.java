package com.christmassurvival.food;

import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Festive Bulgarian/Balkan layered pastry with baked-in New Year fortunes (kasmeti).
 */
public class BanitsaItem extends Item {
    public BanitsaItem(Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        return FoodPlacement.tryPlaceBlock(context, com.christmassurvival.registry.ModBlocks.PLACED_BANITSA,
                net.minecraft.sounds.SoundEvents.WOOL_PLACE);
    }

    public static void applyFortune(Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer sp) {
            Fortunes.Fortune fortune = Fortunes.pick(level.random);
            sp.addEffect(fortune.createEffect());
            sp.displayClientMessage(
                    Component.translatable(fortune.translationKey()).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC),
                    false);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack out = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            ThermalManager.applyWarmth(entity, 25f, 25f, 10f);
            applyFortune(level, entity);
        }
        return out;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.banitsa").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.christmassurvival.placeable_food").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

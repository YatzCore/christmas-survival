package com.christmassurvival.item;

import com.christmassurvival.delivery.DeniedData;
import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Red-Stamped "DENIED" Notice from Santa's Compliance Department citing a Naughty player's worst offense.
 */
public class DeniedLetterItem extends Item {
    public DeniedLetterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && ModDataComponents.DENIED_DATA != null) {
            DeniedData data = stack.get(ModDataComponents.DENIED_DATA.get());
            if (data != null) {
                player.sendSystemMessage(Component.translatable("message.christmassurvival.denied_letter_header",
                        data.invoiceNumber()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.translatable("message.christmassurvival.denied_letter_body",
                        data.recipientName(),
                        Component.translatable("deed.christmassurvival." + data.worstDeedId()),
                        data.penaltyPoints(),
                        data.karmaScore()).withStyle(ChatFormatting.YELLOW));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DeniedData data = ModDataComponents.DENIED_DATA != null ? stack.get(ModDataComponents.DENIED_DATA.get()) : null;
        if (data != null) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.denied.stamp")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            tooltip.add(Component.translatable("tooltip.christmassurvival.denied.reason",
                    Component.translatable("deed.christmassurvival." + data.worstDeedId()),
                    data.penaltyPoints()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.christmassurvival.denied.invoice", data.invoiceNumber())
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

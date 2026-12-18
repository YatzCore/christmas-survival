package com.christmassurvival.item;

import com.christmassurvival.client.WishlistScreen;
import com.christmassurvival.delivery.WishlistData;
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
 * Letter to Santa / Ded Moroz: unsigned letters open a parchment UI to pick a gift theme & wish note;
 * signed letters are posted into a Festive Mailbox for overnight delivery weighting.
 */
public class WishlistLetterItem extends Item {
    public WishlistLetterItem(Properties properties) {
        super(properties);
    }

    public static boolean isSigned(ItemStack stack) {
        if (ModDataComponents.WISHLIST_DATA == null) return false;
        WishlistData data = stack.get(ModDataComponents.WISHLIST_DATA.get());
        return data != null && data.signed();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isSigned(stack)) {
            if (level.isClientSide()) {
                ClientHook.openScreen(hand);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("message.christmassurvival.wishlist_post_hint")
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        WishlistData data = ModDataComponents.WISHLIST_DATA != null ? stack.get(ModDataComponents.WISHLIST_DATA.get()) : null;
        if (data != null && data.signed()) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.wishlist.signed_by", data.authorName())
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.christmassurvival.wishlist.theme",
                    Component.translatable(data.theme().translationKey())).withStyle(ChatFormatting.AQUA));
            if (data.note() != null && !data.note().isBlank()) {
                tooltip.add(Component.literal("\"" + data.note() + "\"").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.christmassurvival.wishlist.unsigned").withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    private static final class ClientHook {
        static void openScreen(InteractionHand hand) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new WishlistScreen(hand));
        }
    }
}

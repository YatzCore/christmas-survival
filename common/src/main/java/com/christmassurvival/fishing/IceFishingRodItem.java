package com.christmassurvival.fishing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Short winter Ice Fishing Rod (Zimnyaya Udochka). Enchantable with Lure, Luck of the Sea, Unbreaking, and Mending.
 * Right-click an open Ice Hole to drop the line; Right-click while fishing to jig the lure or set the hook.
 * Right-click anywhere else (with no line out) to open the rod's tackle: one lure slot (which fish come) and one
 * bait slot (how soon they bite).
 */
public class IceFishingRodItem extends Item {
    public IceFishingRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getEnchantmentValue() {
        return 1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (IceFishingManager.handleRodAirClick(sp, stack)) {
                return InteractionResultHolder.sidedSuccess(stack, false);
            }
            if (IceFishingManager.mayOpenTackle(sp)) {
                sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new RodTackleMenu(id, inv),
                        Component.translatable("container.christmassurvival.rod_tackle")));
            }
            return InteractionResultHolder.consume(stack);
        }
        // Every rod click does something on the server (fish, jig, or open the tackle), so the client never falls
        // through to the other hand (no eating the bread left in the offhand from the old way of baiting).
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_fishing_rod.0").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_fishing_rod.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        ItemStack lure = RodTackle.lureStack(stack);
        ItemStack bait = RodTackle.baitStack(stack);
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_fishing_rod.lure",
                lure.isEmpty() ? Component.translatable("tooltip.christmassurvival.ice_fishing_rod.empty") : lure.getHoverName())
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_fishing_rod.bait",
                bait.isEmpty() ? Component.translatable("tooltip.christmassurvival.ice_fishing_rod.empty")
                        : Component.literal(bait.getCount() + " × ").append(bait.getHoverName()))
                .withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

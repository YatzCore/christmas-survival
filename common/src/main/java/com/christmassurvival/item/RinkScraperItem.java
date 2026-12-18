package com.christmassurvival.item;

import com.christmassurvival.sports.RinkZoneTracker;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Hand-held rink scraper that sweeps snow layers off a 5x5 patch of ice in one stroke.
 */
public class RinkScraperItem extends Item {

    public static final int SCRAPE_HALF_EXTENT = 2;

    public RinkScraperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level instanceof ServerLevel sl) {
            int cleared = scrapeAt(sl, context.getClickedPos(), player, context.getHand(), context.getItemInHand());
            if (cleared > 0 && player != null) {
                player.getCooldowns().addCooldown(this, 4);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            int cleared = scrapeAt(sl, player.blockPosition(), player, hand, stack);
            if (cleared > 0) {
                player.getCooldowns().addCooldown(this, 4);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    private int scrapeAt(ServerLevel level, BlockPos center, Player player, InteractionHand hand, ItemStack stack) {
        int cleared = RinkZoneTracker.resurfaceSquare(level, center, SCRAPE_HALF_EXTENT);
        if (cleared > 0 && player != null) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.RINK_RESURFACED);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return cleared;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.christmassurvival.rink_scraper.tooltip").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

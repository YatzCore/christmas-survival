package com.christmassurvival.item;

import com.christmassurvival.sports.SportsMatchManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Referee Whistle:
 * - Right-Click: Blows the whistle & triggers a Faceoff Puck Drop (Hockey) or tallies the Curling End Score!
 * - Sneak + Right-Click: Opens the live Interactive Ice Sports Scoreboard & Team GUI!
 */
public class RefereeWhistleItem extends Item {
    public static Runnable openScoreboardClient = () -> {};

    public RefereeWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                openScoreboardClient.run();
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (level instanceof ServerLevel sl) {
            SportsMatchManager.MatchState st = SportsMatchManager.state(sl);
            if (st.mode == SportsMatchManager.MODE_CURLING) {
                SportsMatchManager.scoreCurlingEnd(sl, player.blockPosition());
            } else {
                SportsMatchManager.startFaceoff(sl, player.blockPosition());
            }
            player.getCooldowns().addCooldown(this, 30);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.referee_whistle").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

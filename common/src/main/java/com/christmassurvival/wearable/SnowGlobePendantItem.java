package com.christmassurvival.wearable;

import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Snow Globe Pendant: worn, it shows the weather phase on the HUD; shaken (used), it gives a forecast. */
public class SnowGlobePendantItem extends TrinketItem {
    public SnowGlobePendantItem(Properties properties, TrinketSlot slot, int effectLines) {
        super(properties, slot, effectLines);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp && sp.getServer() != null) {
            NaughtyListSavedData data = NaughtyListSavedData.get(sp.getServer());
            WinterWeatherPhase phase = data.getWinterPhase();
            sp.displayClientMessage(Component.translatable("message.christmassurvival.forecast",
                    Component.translatable(phase.getTranslationKey()),
                    timeLeft(data.getPhaseTicksRemaining())).withStyle(ChatFormatting.AQUA), false);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.4f);
        }
        player.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** "about 3 minutes" style remainder (whole minutes, at least one). */
    static String timeLeft(int ticks) {
        int minutes = Math.max(1, Math.round(Math.max(0, ticks) / 1200f));
        return minutes == 1 ? "~1 minute" : "~" + minutes + " minutes";
    }
}

package com.christmassurvival.item;

import com.christmassurvival.music.MusicTrack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Collectible brass-stamped music roll playable on a Brass Gramophone. */
public class MusicRollItem extends Item {
    private final MusicTrack track;

    public MusicRollItem(MusicTrack track, Properties properties) {
        super(properties);
        this.track = track;
    }

    public MusicTrack track() {
        return track;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.music_roll." + track.id())
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.christmassurvival.music_roll.bpm", track.bpm())
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

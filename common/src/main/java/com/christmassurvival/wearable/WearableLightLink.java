package com.christmassurvival.wearable;

import com.christmassurvival.lights.LightLinker;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * Sneak-use the Reindeer Antlers (or a light-strung chest piece) on a garland light or a lit tree to make
 * its bulbs follow that light group's show. Using it on the same group again unlinks it.
 */
public final class WearableLightLink {
    private WearableLightLink() {}

    /** The link after clicking a light whose group is {@code clicked} (null if that light is unlinked). */
    @Nullable
    public static UUID nextLink(@Nullable UUID current, @Nullable UUID clicked) {
        if (clicked == null || Objects.equals(current, clicked)) return null;
        return clicked;
    }

    public static boolean canLink(ItemStack stack) {
        return stack.is(ModWearables.REINDEER_ANTLERS.get())
                || Boolean.TRUE.equals(stack.get(ModDataComponents.LIGHT_STRUNG.get()));
    }

    /** {@link InteractionResult#PASS} unless the player sneak-used a linkable wearable on a light. */
    public static InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        if (player == null || !player.isShiftKeyDown() || !canLink(stack)) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockEntity be = level.getBlockEntity(LightLinker.resolve(level, ctx.getClickedPos()));
        if (!(be instanceof com.christmassurvival.block.LinkableLights lights)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            UUID next = nextLink(stack.get(ModDataComponents.LIGHT_LINK.get()), lights.lightGroup());
            if (next == null) {
                stack.remove(ModDataComponents.LIGHT_LINK.get());
            } else {
                stack.set(ModDataComponents.LIGHT_LINK.get(), next);
            }
            player.displayClientMessage(Component.translatable(next == null
                    ? "message.christmassurvival.antlers_unlinked" : "message.christmassurvival.antlers_linked")
                    .withStyle(ChatFormatting.YELLOW), true);
            level.playSound(null, ctx.getClickedPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, next == null ? 0.8f : 1.5f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}

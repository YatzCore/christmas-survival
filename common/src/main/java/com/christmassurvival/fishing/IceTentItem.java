package com.christmassurvival.fishing;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Dyeable Pop-Up 3x3x3 Canvas Ice Fishing Tent. Pops up with an open floor for drilling ice holes inside,
 * shields from snow and blizzard frost, and packs cleanly back into 1 dyed item on Shift+Right-Click.
 */
public class IceTentItem extends Item {
    public IceTentItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (ctx.getClickedFace() != Direction.UP) return InteractionResult.PASS;

        Level level = ctx.getLevel();
        BlockPos center = ctx.getClickedPos().above();
        Direction facing = ctx.getHorizontalDirection().getOpposite();

        if (!IceTentBlock.canPlaceTent(level, center, facing)) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.translatable("message.christmassurvival.tent_no_room").withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            int color = DyedItemColor.getOrDefault(ctx.getItemInHand(), IceTentBlockEntity.DEFAULT_COLOR) & 0xFFFFFF;
            IceTentBlock.placeTent(level, center, facing, color);
            level.playSound(null, center, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.95f, 0.95f);
            if (!player.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_fishing_tent.0").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.christmassurvival.ice_fishing_tent.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

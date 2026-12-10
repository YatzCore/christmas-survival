package com.christmassurvival.item;

import com.christmassurvival.block.FestiveSaplingBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class FrostbloomFertilizerItem extends Item {
    public FrostbloomFertilizerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof FestiveSaplingBlock) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                ServerPlayer player = context.getPlayer() instanceof ServerPlayer sp ? sp : null;
                boolean grew = FestiveSaplingBlock.tryGrowHugeTree(serverLevel, pos, player);
                if (grew) {
                    if (player == null || !player.getAbilities().instabuild) {
                        context.getItemInHand().shrink(1);
                    }
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.CONSUME;
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.frostbloom_fertilizer.1").withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.frostbloom_fertilizer.2").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}

package com.christmassurvival.item;

import com.christmassurvival.block.ChristmasTreeBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class FestiveSaplingItem extends BlockItem {
    public FestiveSaplingItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);

        // Handles sneaking right-click on Decorated Pot or empty Flower Pot too
        if (state.is(Blocks.DECORATED_POT) || state.is(Blocks.FLOWER_POT)) {
            if (ChristmasTreeBlock.tryPlantInPot(level, pos, context.getPlayer(), context.getItemInHand())) {
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }

        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.festive_sapling.1").withStyle(ChatFormatting.GREEN));
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.festive_sapling.2").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}

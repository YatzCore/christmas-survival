package com.christmassurvival.item;

import com.christmassurvival.block.FirewoodPileBlock;
import com.christmassurvival.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Split or Seasoned Firewood: burns efficiently in Pech/Kamenka stoves and can be stacked
 * directly in-world into Firewood Piles (Поленница).
 */
public class FirewoodItem extends Item {
    private final boolean seasoned;

    public FirewoodItem(boolean seasoned, Properties properties) {
        super(properties);
        this.seasoned = seasoned;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos clicked = ctx.getClickedPos();
        BlockState existing = level.getBlockState(clicked);
        if (existing.getBlock() instanceof FirewoodPileBlock) {
            return InteractionResult.PASS; // FirewoodPileBlock.useItemOn adds to the stack directly
        }
        if (ModBlocks.FIREWOOD_PILE == null) return InteractionResult.PASS;

        BlockPlaceContext bpc = new BlockPlaceContext(ctx);
        BlockPos placePos = bpc.getClickedPos();
        if (!level.getBlockState(placePos).canBeReplaced(bpc)) return InteractionResult.PASS;

        BlockState pile = ModBlocks.FIREWOOD_PILE.get().defaultBlockState()
                .setValue(FirewoodPileBlock.FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(FirewoodPileBlock.LAYERS, 1)
                .setValue(FirewoodPileBlock.SEASONED, seasoned);
        if (!level.isClientSide()) {
            level.setBlock(placePos, pile, Block.UPDATE_ALL);
            Player p = ctx.getPlayer();
            if (p == null || !p.getAbilities().instabuild) {
                ctx.getItemInHand().shrink(1);
            }
            level.playSound(null, placePos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.75f, 1.0f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(seasoned
                ? "tooltip.christmassurvival.seasoned_firewood"
                : "tooltip.christmassurvival.split_firewood")
                .withStyle(seasoned ? ChatFormatting.GOLD : ChatFormatting.GRAY));
    }
}

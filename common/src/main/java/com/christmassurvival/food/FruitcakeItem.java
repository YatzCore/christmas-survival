package com.christmassurvival.food;

import com.christmassurvival.entity.ThrownFruitcakeEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Dense, indestructible holiday Fruitcake: takes 3x longer to eat for 1 hunger,
 * or Sneak + Right-Click to hurl it as a heavy knockback brick!
 */
public class FruitcakeItem extends Item {
    public FruitcakeItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 96;
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        return FoodPlacement.tryPlaceBlock(context, com.christmassurvival.registry.ModBlocks.PLACED_FRUITCAKE, SoundEvents.STONE_PLACE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7f, 0.65f);
            if (!level.isClientSide()) {
                ThrownFruitcakeEntity proj = new ThrownFruitcakeEntity(level, player);
                proj.setItem(stack.copyWithCount(1));
                proj.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.15f, 1.0f);
                level.addFreshEntity(proj);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.fruitcake").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.christmassurvival.placeable_food").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

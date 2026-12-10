package com.christmassurvival.food;

import com.christmassurvival.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Festive Gingerbread Man: good snack, high Santa treat value, and a playful 2% chance on bite
 * to leap out of your hand and hop away!
 */
public class GingerbreadManItem extends Item {
    public GingerbreadManItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof ServerPlayer sp && level.random.nextFloat() < 0.02f) {
            Vec3 look = sp.getLookAngle();
            ItemEntity runner = new ItemEntity(level, sp.getX(), sp.getEyeY() - 0.1, sp.getZ(),
                    new ItemStack(ModItems.GINGERBREAD_MAN.get()));
            runner.setDeltaMovement(look.x * 0.55 + (level.random.nextDouble() - 0.5) * 0.2,
                    0.42,
                    look.z * 0.55 + (level.random.nextDouble() - 0.5) * 0.2);
            runner.setPickUpDelay(35);
            level.addFreshEntity(runner);
            level.playSound(null, sp.blockPosition(), SoundEvents.RABBIT_JUMP, SoundSource.PLAYERS, 0.8f, 1.4f);
            sp.displayClientMessage(
                    Component.translatable("message.christmassurvival.gingerbread_ran_away").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC),
                    true);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.gingerbread_man").withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

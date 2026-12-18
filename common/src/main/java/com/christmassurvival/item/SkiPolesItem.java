package com.christmassurvival.item;

import com.christmassurvival.client.wearable.SkisClient;
import com.christmassurvival.wearable.WoodenSkis;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Pair of Nordic Ski Poles: automatically held in both hands and right-clicked while wearing
 * Wooden Skis on snow for synchronized double-pole strides.
 */
public class SkiPolesItem extends Item {
    public static final int COOLDOWN_TICKS = 16;

    public SkiPolesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this) || !WoodenSkis.isWearing(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!player.onGround() || !WoodenSkis.isOnSnow(level, player)) {
            return InteractionResultHolder.pass(stack);
        }

        if (level.isClientSide()) {
            SkisClient.triggerPolePush();
        } else if (level instanceof ServerLevel sl) {
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.SKI_POLE_PUSH);
            Vec3 look = player.getLookAngle();
            double len = Math.hypot(look.x, look.z);
            double fx = len > 0.01 ? look.x / len : 0.0;
            double fz = len > 0.01 ? look.z / len : 0.0;
            double rx = -fz, rz = fx; // Right perpendicular for twin pole basket snow puffs
            sl.playSound(null, player.blockPosition(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.75f, 1.15f);
            sl.playSound(null, player.blockPosition(), SoundEvents.SNOW_STEP, SoundSource.PLAYERS, 0.55f, 1.35f);
            for (int side : new int[]{-1, 1}) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE,
                        player.getX() + rx * side * 0.52 - fx * 0.25,
                        player.getY() + 0.14,
                        player.getZ() + rz * side * 0.52 - fz * 0.25,
                        5, 0.12, 0.08, 0.12, 0.03);
            }
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        // Return CONSUME instead of sidedSuccess to suppress vanilla's single-hand wand slap while our custom dual-pole sweep plays
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.christmassurvival.ski_poles").withStyle(ChatFormatting.AQUA));
    }
}

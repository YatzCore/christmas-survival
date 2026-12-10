package com.christmassurvival.item;

import com.christmassurvival.config.ModConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class CursedCoalItem extends Item {
    public CursedCoalItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator() || player.fireImmune()) return;

        boolean held = isSelected || player.getOffhandItem() == stack;
        int interval = held ? 45 : (stack.getCount() >= 4 ? 140 : 0);
        if (interval == 0) return;

        if (level.getGameTime() % interval == 0L && level.random.nextFloat() < (held ? 0.65f : 0.30f)) {
            if (player.isInWaterRainOrBubble()) {
                level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.4f);
                return;
            }
            player.igniteForSeconds(3.0f);
            if (held) {
                player.hurt(level.damageSources().inFire(), 1.0f);
            }
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 8, 0.25, 0.3, 0.25, 0.03);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.45f, 1.2f);
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.igniteForSeconds(5.0f);
        attacker.igniteForSeconds(2.0f);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.cursed_coal.1").withStyle(ChatFormatting.DARK_RED));
        tooltipComponents.add(Component.translatable("tooltip.christmassurvival.cursed_coal.2").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }

    public static void detonateFurnace(Level level, BlockPos pos) {
        if (level.isClientSide()) return;
        ModConfig cfg = ModConfig.get();
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 18, 0.4, 0.4, 0.4, 0.08);
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 15, 0.3, 0.3, 0.3, 0.05);
        }
        level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1.0f, 0.6f);

        Level.ExplosionInteraction interaction = cfg.cursedCoalBreaksBlocks
                ? Level.ExplosionInteraction.BLOCK
                : Level.ExplosionInteraction.NONE;

        level.explode(
                null,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                cfg.cursedCoalExplosionPower,
                true,
                interaction
        );
    }
}

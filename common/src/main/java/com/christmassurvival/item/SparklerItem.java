package com.christmassurvival.item;

import com.christmassurvival.block.GreenhouseHeaterBlock;
import com.christmassurvival.block.KamenkaBlock;
import com.christmassurvival.block.PechBlock;
import com.christmassurvival.thermal.HeatSources;
import com.christmassurvival.thermal.ThermalManager;
import com.christmassurvival.wearable.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Festive handheld Sparkler (Бенгальский огонь): light on a stove, campfire, torch, candle,
 * or with Flint & Steel in offhand. Burns for 30 seconds with golden sparks and gentle cheer/warmth.
 */
public class SparklerItem extends Item {
    public static final int MAX_BURN_TICKS = 600; // 30 seconds

    public SparklerItem(Properties properties) {
        super(properties);
    }

    public static boolean isLit(ItemStack stack) {
        if (ModDataComponents.SPARKLER_TICKS == null) return false;
        Integer ticks = stack.get(ModDataComponents.SPARKLER_TICKS.get());
        return ticks != null && ticks > 0;
    }

    public static int remainingTicks(ItemStack stack) {
        if (ModDataComponents.SPARKLER_TICKS == null) return 0;
        Integer ticks = stack.get(ModDataComponents.SPARKLER_TICKS.get());
        return ticks == null ? 0 : Math.max(0, ticks);
    }

    public static void ignite(ItemStack stack) {
        if (ModDataComponents.SPARKLER_TICKS != null) {
            stack.set(ModDataComponents.SPARKLER_TICKS.get(), MAX_BURN_TICKS);
        }
    }

    private static boolean isIgnitionBlock(BlockState state) {
        return HeatSources.heatOf(state) != null
                || (state.getBlock() instanceof PechBlock && state.getValue(PechBlock.LIT))
                || (state.getBlock() instanceof KamenkaBlock && state.getValue(KamenkaBlock.LIT))
                || (state.getBlock() instanceof GreenhouseHeaterBlock && state.getValue(GreenhouseHeaterBlock.LIT));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!isLit(stack) && isIgnitionBlock(level.getBlockState(pos))) {
            return triggerIgnite(level, context.getPlayer(), context.getHand(), stack)
                    ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isLit(stack)) {
            InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack otherStack = player.getItemInHand(other);
            if (otherStack.is(Items.FLINT_AND_STEEL)) {
                if (triggerIgnite(level, player, hand, stack)) {
                    if (!level.isClientSide() && !player.getAbilities().instabuild) {
                        otherStack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(other));
                    }
                    return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
                }
            }
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.christmassurvival.sparkler_how_to_light")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    private boolean triggerIgnite(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (level.isClientSide()) return true;
        if (stack.getCount() > 1 && player != null) {
            stack.shrink(1);
            ItemStack single = new ItemStack(this, 1);
            ignite(single);
            if (!player.getInventory().add(single)) {
                player.drop(single, false);
            }
        } else {
            ignite(stack);
        }
        if (player != null) {
            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.55f, 1.45f);
        }
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!isLit(stack) || !(entity instanceof Player player)) return;
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held) return;

        if (level.isClientSide()) {
            Vec3 look = player.getLookAngle();
            Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
            double side = (player.getOffhandItem() == stack && !isSelected) ? -0.35 : 0.35;
            Vec3 tip = player.getEyePosition().add(look.scale(0.65)).add(right.scale(side)).add(0, -0.18, 0);
            for (int i = 0; i < 3; i++) {
                double vx = (level.random.nextDouble() - 0.5) * 0.14;
                double vy = 0.02 + level.random.nextDouble() * 0.10;
                double vz = (level.random.nextDouble() - 0.5) * 0.14;
                level.addParticle(i == 0 ? ParticleTypes.FIREWORK : ParticleTypes.END_ROD,
                        tip.x, tip.y, tip.z, vx, vy, vz);
            }
            if (level.random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.FLAME, tip.x, tip.y, tip.z, 0, 0.01, 0);
            }
            if (player.tickCount % 7 == 0) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.35f, 1.75f, false);
            }
            return;
        }

        int left = remainingTicks(stack) - 1;
        if (player.tickCount % 20 == 0) {
            ThermalManager.applyWarmth(player, 2.5f, 4.0f, 0.5f);
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, true, false, false));
        }
        if (left <= 0) {
            stack.shrink(1);
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.3f, 1.6f);
        } else {
            stack.set(ModDataComponents.SPARKLER_TICKS.get(), left);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return isLit(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * remainingTicks(stack) / (float) MAX_BURN_TICKS);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFFCC44;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (isLit(stack)) {
            int sec = Math.max(1, remainingTicks(stack) / 20);
            tooltip.add(Component.translatable("tooltip.christmassurvival.sparkler.lit", sec).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip.christmassurvival.sparkler").withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}

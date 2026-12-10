package com.christmassurvival.food;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Shared entity right-click interactions for Warm Pet Treat (rescuing crystal-frozen mobs &amp; warming pets)
 * and Mulled Cider (sharing a warm mug with a Villager).
 */
public final class FoodEntityInteraction {
    private FoodEntityInteraction() {}

    public static InteractionResult onInteract(Player player, InteractionHand hand, Entity target) {
        if (!(target instanceof LivingEntity living)) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) return InteractionResult.PASS;

        // 1. Warm Pet Treat: rescue crystal-frozen mobs or warm/heal animals & pets
        if (ModItems.WARM_PET_TREAT != null && stack.is(ModItems.WARM_PET_TREAT.get())) {
            boolean isFrozen = ThermalManager.isCrystallized(living);
            boolean isFriendlyAnimal = living instanceof Animal || living instanceof TamableAnimal || living instanceof AbstractHorse;
            if (!isFrozen && !isFriendlyAnimal) {
                return InteractionResult.PASS;
            }
            if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
                boolean acted = ThermalManager.thawMobWithTreat(sp, living);
                if (!acted && isFriendlyAnimal) {
                    living.heal(6.0f);
                    living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 20, 0));
                    ThermalManager.applyWarmth(living, 50f, 30f, 50f);
                    KarmaManager.recordDeed(sp, DeedType.FEED_ANIMAL);
                    sp.serverLevel().sendParticles(ParticleTypes.HEART, living.getX(), living.getEyeY() + 0.2, living.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
                    sp.serverLevel().playSound(null, living.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.7f, 1.2f);
                    acted = true;
                }
                if (acted && !sp.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }

        // 2. Mulled Cider: share a warm mug with a Villager
        if (target instanceof Villager villager && stack.getItem() instanceof WarmDrinkItem drink && drink.isShareableWithVillager()) {
            if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
                ServerLevel level = sp.serverLevel();
                ThermalManager.thawMobWithTreat(sp, villager);
                villager.heal(4.0f);
                KarmaManager.recordDeed(sp, DeedType.SHARE_WARM_DRINK);
                level.playSound(null, villager.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.7f, 1.1f);
                level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getEyeY() + 0.3, villager.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
                sp.displayClientMessage(Component.translatable("message.christmassurvival.shared_warm_drink").withStyle(ChatFormatting.GREEN), true);
                if (!sp.getAbilities().instabuild) {
                    stack.shrink(1);
                    if (ModItems.CERAMIC_MUG != null) {
                        ItemStack mug = new ItemStack(ModItems.CERAMIC_MUG.get());
                        if (!sp.getInventory().add(mug)) {
                            sp.drop(mug, false);
                        }
                    }
                }
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }

        return InteractionResult.PASS;
    }
}

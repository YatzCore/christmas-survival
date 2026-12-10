package com.christmassurvival.gift;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Handles right-clicking entities with a PlayerGiftBoxItem:
 * 1. Sealed box + another Player -> hands the gift box directly to them.
 * 2. Unsealed Iron/Reinforced box + live PrimedTnt -> captures the lit TNT!
 * 3. Unsealed Wooden/Iron/Reinforced box + Mob -> captures the mob!
 */
public final class GiftEntityInteraction {
    private GiftEntityInteraction() {}

    public static InteractionResult onInteract(Player player, InteractionHand hand, Entity target) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof PlayerGiftBoxItem boxItem)) {
            return InteractionResult.PASS;
        }
        Level level = player.level();
        GiftPayload payload = PlayerGiftBoxItem.getPayload(stack);

        // 1. Handing a sealed gift box directly to another player
        if (payload.sealed() && target instanceof Player recipient && recipient != player) {
            if (!level.isClientSide() && player instanceof ServerPlayer sender && recipient instanceof ServerPlayer serverRecipient) {
                handGiftToPlayer(sender, serverRecipient, hand, stack, payload);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // Remaining interactions require an UNSEALED box
        if (payload.sealed()) {
            return InteractionResult.PASS;
        }

        // 2. Capturing a live lit PrimedTnt entity
        if (target instanceof PrimedTnt tnt && tnt.isAlive()) {
            GiftBoxTier tier = boxItem.getTier();
            if (!tier.allowsStandardHazards()) {
                if (!level.isClientSide()) {
                    notifyDeny(player, "message.christmassurvival.gift_needs_iron_hazard");
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                GiftHazardType hazard = (tier.allowsExtremeHazards() && tnt.getFuse() <= 35)
                        ? GiftHazardType.SHORT_FUSE_TNT
                        : GiftHazardType.PRIMED_TNT;
                GiftPayload sealed = GiftPayload.ofHazard(
                        hazard,
                        player.getUUID(),
                        player.getName().getString(),
                        payload.recipientName(),
                        payload.note()
                );
                PlayerGiftBoxItem.setPayload(stack, sealed);
                tnt.discard();
                playCaptureEffects(serverLevel, tnt.getX(), tnt.getY() + 0.5, tnt.getZ());
                player.displayClientMessage(Component.translatable("message.christmassurvival.gift_captured_hazard",
                        Component.translatable(hazard.getTranslationKey())).withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        // 3. Capturing a Mob
        if (target instanceof Mob mob) {
            GiftBoxTier tier = boxItem.getTier();
            GiftCaptureRules.MobCaptureCheck check = GiftCaptureRules.checkMobCapture(tier, mob);
            if (check != GiftCaptureRules.MobCaptureCheck.ALLOWED) {
                if (!level.isClientSide()) {
                    String key = switch (check) {
                        case BOSS_OR_FORBIDDEN -> "message.christmassurvival.gift_mob_forbidden";
                        case NEEDS_WOODEN -> "message.christmassurvival.gift_needs_wooden_mob";
                        case NEEDS_IRON -> "message.christmassurvival.gift_needs_iron_mob";
                        default -> "message.christmassurvival.gift_mob_forbidden";
                    };
                    notifyDeny(player, key);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                CompoundTag mobNbt = GiftCaptureRules.captureMobNbt(mob);
                String entityId = mobNbt.getString("id");
                boolean hostile = GiftCaptureRules.isHostileMob(mob);
                String soundId = GiftCaptureRules.resolveMobSoundId(mob.getType());
                GiftPayload sealed = GiftPayload.ofMob(
                        mobNbt,
                        entityId,
                        hostile,
                        soundId,
                        player.getUUID(),
                        player.getName().getString(),
                        payload.recipientName(),
                        payload.note()
                );
                PlayerGiftBoxItem.setPayload(stack, sealed);
                Component mobName = mob.getDisplayName();
                mob.discard();
                playCaptureEffects(serverLevel, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ());
                player.displayClientMessage(
                        Component.translatable("message.christmassurvival.gift_captured_mob", mobName)
                                .withStyle(ChatFormatting.GREEN),
                        true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        return InteractionResult.PASS;
    }

    private static void handGiftToPlayer(ServerPlayer sender, ServerPlayer recipient, InteractionHand hand,
                                         ItemStack stack, GiftPayload payload) {
        ItemStack gifted = stack.copyWithCount(1);
        PlayerGiftBoxItem.setPayload(gifted, payload.withRecipientIfBlank(recipient.getName().getString()));

        boolean added = recipient.getInventory().add(gifted);
        if (!added) {
            recipient.drop(gifted, false);
        }
        stack.shrink(1);
        sender.setItemInHand(hand, stack);

        ServerLevel level = sender.serverLevel();
        level.playSound(null, recipient.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.35f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                recipient.getX(), recipient.getY() + 1.1, recipient.getZ(), 8, 0.3, 0.3, 0.3, 0.04);

        sender.displayClientMessage(
                Component.translatable("message.christmassurvival.gift_handed_sender", recipient.getDisplayName())
                        .withStyle(ChatFormatting.GREEN),
                true);
        recipient.displayClientMessage(
                Component.translatable("message.christmassurvival.gift_handed_recipient", sender.getDisplayName())
                        .withStyle(ChatFormatting.GOLD),
                false);
    }

    public static void playCaptureEffects(ServerLevel level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.9f, 0.85f);
        level.sendParticles(ParticleTypes.POOF, x, y, z, 10, 0.25, 0.25, 0.25, 0.03);
    }

    public static void notifyDeny(Player player, String translationKey) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.55f, 1.0f);
        player.displayClientMessage(Component.translatable(translationKey).withStyle(ChatFormatting.RED), true);
    }
}

package com.christmassurvival.gift;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.NaughtyListSavedData;
import com.christmassurvival.karma.PlayerKarmaRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * Unwraps a placed PlayerGiftBoxBlock on the server: releases items/mobs/hazards,
 * shows any gift card note, and records Naughty/Nice Karma deeds.
 */
public final class GiftUnwrapHandler {
    private GiftUnwrapHandler() {}

    public static void unwrap(ServerLevel level, BlockPos pos, Player opener, GiftPayload payload) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;

        // Festive unwrap burst
        level.sendParticles(ParticleTypes.FIREWORK, cx, cy, cz, 18, 0.35, 0.35, 0.35, 0.08);
        if (!GiftCaptureRules.isNaughtyPayload(payload)) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy + 0.1, cz, 10, 0.3, 0.3, 0.3, 0.04);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.75f, 1.4f);
        } else {
            level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 0.85f, 0.75f);
        }

        // Release payload
        if (payload != null && payload.hasContent()) {
            switch (payload.kind()) {
                case ITEMS -> releaseItems(level, pos, payload);
                case MOB -> releaseMob(level, pos, payload);
                case HAZARD -> releaseHazard(level, pos, opener, payload.hazard().orElse(GiftHazardType.PRIMED_TNT));
                case EMPTY -> {}
            }
        }

        // Gift card message (From / Note)
        if (opener instanceof ServerPlayer sp && payload != null) {
            sendGiftCard(sp, payload);
            applyKarma(level.getServer(), sp, payload);
        }
    }

    private static void releaseItems(ServerLevel level, BlockPos pos, GiftPayload payload) {
        for (ItemStack stack : payload.items()) {
            if (!stack.isEmpty()) {
                Block.popResource(level, pos, stack.copy());
            }
        }
    }

    private static void releaseMob(ServerLevel level, BlockPos pos, GiftPayload payload) {
        if (payload.mobNbt().isEmpty()) return;
        CompoundTag nbt = payload.mobNbt().get().copy();
        GiftCaptureRules.stripTransientMobTags(nbt);
        Entity entity = EntityType.loadEntityRecursive(nbt, level, spawned -> {
            spawned.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, level.random.nextFloat() * 360f, 0f);
            return spawned;
        });
        if (entity != null) {
            level.addFreshEntityWithPassengers(entity);
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 14, 0.35, 0.35, 0.35, 0.03);
        }
    }

    private static void releaseHazard(ServerLevel level, BlockPos pos, Player opener, GiftHazardType hazard) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;

        switch (hazard) {
            case PRIMED_TNT, SHORT_FUSE_TNT -> {
                PrimedTnt tnt = new PrimedTnt(level, cx, pos.getY() + 0.1, cz, opener);
                tnt.setFuse(hazard.getTntFuseTicks());
                level.addFreshEntity(tnt);
                level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0f,
                        hazard == GiftHazardType.SHORT_FUSE_TNT ? 1.35f : 1.0f);
            }
            case FALLING_ANVIL -> {
                BlockPos targetBase = opener != null ? opener.blockPosition() : pos;
                BlockPos dropPos = findAnvilDropPos(level, targetBase);
                FallingBlockEntity anvil = FallingBlockEntity.fall(level, dropPos, Blocks.ANVIL.defaultBlockState());
                anvil.setHurtsEntities(2.0f, 40);
                level.playSound(null, dropPos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.9f, 0.9f);
            }
            case LAVA -> {
                placeIfReplaceable(level, pos, Blocks.LAVA.defaultBlockState());
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            case WATER -> {
                if (level.dimensionType().ultraWarm()) {
                    level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.8f);
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, cx, cy, cz, 12, 0.3, 0.3, 0.3, 0.03);
                } else {
                    placeIfReplaceable(level, pos, Blocks.WATER.defaultBlockState());
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
            case POWDER_SNOW -> {
                placeIfReplaceable(level, pos, Blocks.POWDER_SNOW.defaultBlockState());
                if (opener != null) {
                    placeIfReplaceable(level, opener.blockPosition(), Blocks.POWDER_SNOW.defaultBlockState());
                }
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_POWDER_SNOW, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            case COBWEB -> {
                placeIfReplaceable(level, pos, Blocks.COBWEB.defaultBlockState());
                if (opener != null) {
                    placeIfReplaceable(level, opener.blockPosition(), Blocks.COBWEB.defaultBlockState());
                }
                level.playSound(null, pos, SoundEvents.SPIDER_AMBIENT, SoundSource.BLOCKS, 0.8f, 1.1f);
            }
            case FIRE_CHARGE -> {
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
                level.sendParticles(ParticleTypes.FLAME, cx, cy, cz, 28, 0.5, 0.5, 0.5, 0.08);
                level.sendParticles(ParticleTypes.LAVA, cx, cy, cz, 12, 0.35, 0.35, 0.35, 0.05);
                if (opener != null && !opener.fireImmune()) {
                    opener.igniteForSeconds(4);
                }
                for (BlockPos around : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                    if (level.getBlockState(around).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level, around)) {
                        level.setBlock(around, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    private static BlockPos findAnvilDropPos(ServerLevel level, BlockPos base) {
        BlockPos best = base.above();
        for (int dy = 1; dy <= 5; dy++) {
            BlockPos check = base.above(dy);
            if (level.getBlockState(check).isAir()) {
                best = check;
            } else {
                break;
            }
        }
        return best;
    }

    private static void placeIfReplaceable(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState existing = level.getBlockState(pos);
        if (existing.isAir() || existing.canBeReplaced()) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }
    }

    private static void sendGiftCard(ServerPlayer opener, GiftPayload payload) {
        boolean hasSender = !payload.senderName().isEmpty();
        boolean hasNote = !payload.note().isEmpty();
        if (!hasSender && !hasNote) return;

        if (hasSender && hasNote) {
            opener.displayClientMessage(
                    Component.translatable("message.christmassurvival.gift_card_full", payload.senderName(), payload.note())
                            .withStyle(ChatFormatting.GOLD),
                    false);
        } else if (hasSender) {
            opener.displayClientMessage(
                    Component.translatable("message.christmassurvival.gift_card_from", payload.senderName())
                            .withStyle(ChatFormatting.GOLD),
                    true);
        } else {
            opener.displayClientMessage(
                    Component.translatable("message.christmassurvival.gift_card_note", payload.note())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC),
                    false);
        }
    }

    private static void applyKarma(MinecraftServer server, ServerPlayer opener, GiftPayload payload) {
        // 1. Stealing someone else's addressed gift -> Naughty deed for opener
        if (GiftCaptureRules.isStolenGift(payload, opener.getUUID(), opener.getName().getString())) {
            KarmaManager.recordDeed(opener, DeedType.STEAL_GIFT);
        }

        if (!GiftCaptureRules.isNaughtyPayload(payload)
                && !GiftCaptureRules.isStolenGift(payload, opener.getUUID(), opener.getName().getString())) {
            com.christmassurvival.advancement.WinterEventTrigger.award(opener, com.christmassurvival.registry.ModCriteriaTriggers.NICE_GIFT_OPENED);
        }
        // 2. Sender karma (only when opened by a DIFFERENT player)
        if (payload.senderUuid().isEmpty() || GiftCaptureRules.isSelfOpen(payload, opener)) {
            return;
        }
        UUID senderUuid = payload.senderUuid().get();
        boolean naughty = GiftCaptureRules.isNaughtyPayload(payload);
        DeedType deed = naughty ? DeedType.GIFT_TRAP : DeedType.GIVE_NICE_GIFT;

        ServerPlayer onlineSender = server.getPlayerList().getPlayer(senderUuid);
        if (onlineSender != null) {
            KarmaManager.recordDeed(onlineSender, deed);
        } else if (naughty) {
            // Even if the prankster logged off, Santa still sees the trap!
            NaughtyListSavedData data = NaughtyListSavedData.get(server);
            PlayerKarmaRecord record = data.getOrCreate(senderUuid);
            long now = opener.serverLevel().getGameTime();
            if (record.recordDeed(deed.getId(), deed.getDefaultDelta(), now, deed.getCooldownTicks())) {
                data.setDirty();
            }
        }
    }
}

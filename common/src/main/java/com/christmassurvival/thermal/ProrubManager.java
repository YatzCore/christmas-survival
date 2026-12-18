package com.christmassurvival.thermal;

import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.karma.PlayerKarmaRecord;
import com.christmassurvival.registry.ModEffects;
import com.christmassurvival.season.EasternCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles Kreshchenie and winter cross-shaped ice-hole plunges + 2-minute Banya combo window.
 */
public final class ProrubManager {
    public static final long BANYA_COMBO_WINDOW_TICKS = 2400L; // 2 minutes
    private static final Set<UUID> IN_PRORUB = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_PLUNGE_TICK = new ConcurrentHashMap<>();

    private ProrubManager() {}

    public static void onPlayerTick(ServerLevel level, ServerPlayer player, long gameTime) {
        if (!player.isInWater()) {
            IN_PRORUB.remove(player.getUUID());
            return;
        }
        if (IN_PRORUB.contains(player.getUUID())) return;
        if (!ProrubShape.isCrossProrub(level, player.blockPosition())) return;

        IN_PRORUB.add(player.getUUID());
        LAST_PLUNGE_TICK.put(player.getUUID(), gameTime);

        LocalDate today = EasternCalendar.today(level.getServer());
        com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.PRORUB_PLUNGE);
        if (EasternCalendar.isKreshchenie(today)) {
            List<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> toRemove = new ArrayList<>();
            for (MobEffectInstance inst : player.getActiveEffects()) {
                if (!inst.getEffect().value().isBeneficial()) {
                    toRemove.add(inst.getEffect());
                }
            }
            toRemove.forEach(player::removeEffect);

            if (ModEffects.HARDENED != null) {
                player.addEffect(new MobEffectInstance(ModEffects.HARDENED.get(), 20 * 600, 0));
            }
            PlayerKarmaRecord record = KarmaManager.getRecord(player);
            if (record.getLastEpiphanyYear() != today.getYear()) {
                record.setLastEpiphanyYear(today.getYear());
                KarmaManager.recordDeed(player, DeedType.EPIPHANY_PLUNGE);
            }
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.KRESHCHENIE_PLUNGE);
            KarmaManager.markDirty(player);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.35f);
            level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY(0.5), player.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
            player.displayClientMessage(Component.translatable("message.christmassurvival.prorub_kreshchenie").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
        } else {
            if (ModEffects.HARDENED != null) {
                player.addEffect(new MobEffectInstance(ModEffects.HARDENED.get(), 20 * 120, 0));
            }
            ThermalManager.addSoaked(player, 65f);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.8f, 1.1f);
            player.displayClientMessage(Component.translatable("message.christmassurvival.prorub_cold").withStyle(ChatFormatting.AQUA), true);
        }
    }

    public static boolean hasRecentPlunge(ServerPlayer player, long gameTime) {
        if (player == null) return false;
        Long tick = LAST_PLUNGE_TICK.get(player.getUUID());
        return tick != null && (gameTime - tick) <= BANYA_COMBO_WINDOW_TICKS;
    }

    public static boolean consumePlungeForBanyaCombo(ServerPlayer player, long gameTime) {
        if (player == null) return false;
        Long tick = LAST_PLUNGE_TICK.get(player.getUUID());
        if (tick != null && (gameTime - tick) <= BANYA_COMBO_WINDOW_TICKS) {
            LAST_PLUNGE_TICK.remove(player.getUUID());
            return true;
        }
        return false;
    }

    public static void onLeave(ServerPlayer player) {
        if (player != null) {
            IN_PRORUB.remove(player.getUUID());
            LAST_PLUNGE_TICK.remove(player.getUUID());
        }
    }

    public static void clear() {
        IN_PRORUB.clear();
        LAST_PLUNGE_TICK.clear();
    }
}

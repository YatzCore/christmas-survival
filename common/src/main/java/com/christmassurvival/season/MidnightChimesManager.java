package com.christmassurvival.season;

import com.christmassurvival.food.SamovarTeaItem;
import com.christmassurvival.food.WarmDrinkItem;
import com.christmassurvival.item.SparklerItem;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightGroupsSavedData;
import com.christmassurvival.lights.LightShowOverride;
import com.christmassurvival.lights.YolkaShowSequence;
import com.christmassurvival.network.SyncCelebrationPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.thermal.ThermalManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

import java.time.LocalDate;

/**
 * Coordinates the 12-strike New Year's Midnight Chimes (Куранты) on Dec 31–Jan 1 / Old New Year
 * or manual /christmas celebrate newyear triggers.
 */
public final class MidnightChimesManager {
    public static final int CHIME_INTERVAL = 25; // 1.25s between strikes
    public static final int TOTAL_CHIMES = 12;

    private static boolean active = false;
    private static int strikeIndex = 0;
    private static int ticksToNext = 0;
    private static long lastAutoDay = -1L;

    private MidnightChimesManager() {}

    public static void clear() {
        active = false;
        strikeIndex = 0;
        ticksToNext = 0;
        lastAutoDay = -1L;
    }

    public static boolean isRunning() {
        return active;
    }

    /** True if player is holding a warm winter drink or a lit Sparkler ready for the New Year's Toast. */
    public static boolean isHoldingToastItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (SparklerItem.isLit(stack)) return true;
        if (stack.getItem() instanceof WarmDrinkItem || stack.getItem() instanceof SamovarTeaItem) return true;
        return ModItems.UZVAR != null && stack.is(ModItems.UZVAR.get());
    }

    public static void trigger(MinecraftServer server) {
        if (active) return;
        active = true;
        strikeIndex = 0;
        ticksToNext = 1;

        SyncCelebrationPayload boost = new SyncCelebrationPayload(20 * 90);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            Services.PLATFORM.sendToPlayer(sp, boost);
        }

        // Launch celebratory Kremlin light shows across loaded garland groups
        ServerLevel overworld = server.overworld();
        if (overworld != null) {
            LightGroupsSavedData data = LightGroupsSavedData.get(server);
            for (LightGroup g : data.all()) {
                BlockPos center = overworld.getSharedSpawnPos();
                LightShowOverride.startShow(overworld, g.id, center, YolkaShowSequence.Kind.SHOW_KREMLIN);
            }
        }
    }

    public static void tick(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (overworld == null) return;

        if (!active) {
            long dayTime = overworld.getDayTime();
            long day = Math.floorDiv(dayTime, 24000L);
            long timeOfDay = Math.floorMod(dayTime, 24000L);
            LocalDate date = EasternCalendar.today(server);
            if ((EasternCalendar.isNewYearsEve(date) || EasternCalendar.isOldNewYear(date))
                    && timeOfDay >= 17990L && timeOfDay <= 18020L
                    && day != lastAutoDay) {
                lastAutoDay = day;
                trigger(server);
            }
            return;
        }

        ticksToNext--;
        if (ticksToNext > 0) return;

        strikeIndex++;
        ticksToNext = CHIME_INTERVAL;
        performStrike(server, overworld, strikeIndex);

        if (strikeIndex >= TOTAL_CHIMES) {
            active = false;
            finishMidnight(server, overworld);
        }
    }

    private static void performStrike(MinecraftServer server, ServerLevel overworld, int strike) {
        Component chimeText = Component.translatable("message.christmassurvival.midnight_chime", strike, TOTAL_CHIMES)
                .withStyle(ChatFormatting.GOLD);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 0.9f, 0.62f);
            sp.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.AMBIENT, 0.55f, 0.78f);
            sp.displayClientMessage(chimeText, true);
        }
    }

    private static void finishMidnight(MinecraftServer server, ServerLevel overworld) {
        Component banner = Component.translatable("message.christmassurvival.happy_new_year")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.sendSystemMessage(banner);
            sp.displayClientMessage(banner, true);
            ServerLevel sl = sp.serverLevel();
            sl.sendParticles(ParticleTypes.FIREWORK,
                    sp.getX(), sp.getY() + 3.5, sp.getZ(),
                    28, 1.8, 1.2, 1.8, 0.14);
            sp.playNotifySound(SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 0.8f, 1.1f);

            boolean holdingToast = isHoldingToastItem(sp.getItemInHand(InteractionHand.MAIN_HAND))
                    || isHoldingToastItem(sp.getItemInHand(InteractionHand.OFF_HAND));
            if (holdingToast) {
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 120, 1));
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 300, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 300, 0));
                ThermalManager.applyWarmth(sp, 100f, 100f, 100f);
                KarmaManager.recordDeed(sp, DeedType.NEW_YEAR_TOAST, DeedType.NEW_YEAR_TOAST.getDefaultDelta());
                sp.sendSystemMessage(Component.translatable("message.christmassurvival.new_year_blessing")
                        .withStyle(ChatFormatting.AQUA));
            }
        }
    }
}

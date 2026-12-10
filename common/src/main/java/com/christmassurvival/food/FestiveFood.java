package com.christmassurvival.food;

import com.christmassurvival.season.EasternCalendar;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.time.LocalDate;

/** The holiday dishes do more on their own holiday (by the server's calendar, or /christmas season date). */
public final class FestiveFood {
    private FestiveFood() {}

    private static LocalDate today(ServerPlayer sp) {
        return EasternCalendar.today(sp.getServer());
    }

    private static void announce(ServerPlayer sp, String key) {
        sp.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.6f);
    }

    /** Maslenitsa week: a blin is a little sun. Speed and strength for the snow fights and the sledging. */
    public static void bliny(ServerPlayer sp) {
        if (!EasternCalendar.isMaslenitsa(today(sp))) return;
        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 90, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60, 0));
        sp.getFoodData().eat(2, 0.5f);
        announce(sp, "message.christmassurvival.maslenitsa_bliny");
    }

    /** Bright Week: kulich shared at Easter heals and shields. */
    public static void kulich(ServerPlayer sp) {
        if (!EasternCalendar.isEasterWeek(today(sp))) return;
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 15, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 120, 1));
        announce(sp, "message.christmassurvival.easter_kulich");
    }

    /** Christmas Eve (Dec 24 or Jan 6): uzvar ends the holy supper. */
    public static void uzvar(ServerPlayer sp) {
        if (!EasternCalendar.isAnyChristmasEve(today(sp))) return;
        sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 10, 0));
        sp.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 300, 0));
        announce(sp, "message.christmassurvival.christmas_eve_uzvar");
    }
}

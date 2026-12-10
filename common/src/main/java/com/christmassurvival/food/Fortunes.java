package com.christmassurvival.food;

import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Pure table of 12 traditional Bulgarian/Balkan New Year banitsa fortunes (kasmeti).
 */
public final class Fortunes {
    public record Fortune(String id, Holder<MobEffect> effect, int durationTicks, int amplifier) {
        public String translationKey() {
            return "message.christmassurvival.fortune." + id;
        }

        public MobEffectInstance createEffect() {
            return new MobEffectInstance(effect, durationTicks, amplifier);
        }
    }

    public static final Fortune[] ALL = {
            new Fortune("health", MobEffects.REGENERATION, 20 * 25, 0),
            new Fortune("luck", MobEffects.LUCK, 20 * 180, 0),
            new Fortune("travel", MobEffects.MOVEMENT_SPEED, 20 * 60, 0),
            new Fortune("craft", MobEffects.DIG_SPEED, 20 * 60, 0),
            new Fortune("courage", MobEffects.DAMAGE_BOOST, 20 * 45, 0),
            new Fortune("wisdom", MobEffects.NIGHT_VISION, 20 * 90, 0),
            new Fortune("warmth", MobEffects.FIRE_RESISTANCE, 20 * 60, 0),
            new Fortune("joy", MobEffects.JUMP, 20 * 45, 0),
            new Fortune("vitality", MobEffects.ABSORPTION, 20 * 60, 0),
            new Fortune("harvest", MobEffects.SATURATION, 20 * 4, 0),
            new Fortune("prosperity", MobEffects.HERO_OF_THE_VILLAGE, 20 * 120, 0),
            new Fortune("resilience", MobEffects.DAMAGE_RESISTANCE, 20 * 45, 0)
    };

    private Fortunes() {}

    public static Fortune pick(int index) {
        return ALL[Math.floorMod(index, ALL.length)];
    }

    public static Fortune pick(RandomSource random) {
        return pick(random.nextInt(ALL.length));
    }
}

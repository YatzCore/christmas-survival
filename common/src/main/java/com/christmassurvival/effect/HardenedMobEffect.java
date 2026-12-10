package com.christmassurvival.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Ice-tempered resilience from a Prorub plunge: cuts incoming frost buildup by 75%.
 */
public class HardenedMobEffect extends MobEffect {
    public HardenedMobEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7CE8FF);
    }
}

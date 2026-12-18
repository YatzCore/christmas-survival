package com.christmassurvival.mixin;

import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.thermal.AirTemperature;
import com.christmassurvival.thermal.GreenhouseManager;
import com.christmassurvival.thermal.GreenhouseRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Winter farming loop: open-air crops slow down in freezing winter cold unless tended inside
 * a glass-roofed, stove-warmed Greenhouse, where growth accelerates cleanly.
 */
@Mixin({CropBlock.class, SweetBerryBushBlock.class})
public abstract class WinterCropMixin {
    @Unique
    private static final ThreadLocal<Boolean> CHRISTMASSURVIVAL_BONUS_TICK = ThreadLocal.withInitial(() -> false);

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$winterCropGate(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (CHRISTMASSURVIVAL_BONUS_TICK.get() || !ChristmasSeason.isSnowAndIceActive()) return;

        boolean greenhouse = GreenhouseManager.isInGreenhouse(level, pos);
        float airC = AirTemperature.at(level, pos).c();
        if (GreenhouseRules.shouldSkipOutdoorGrowth(true, ChristmasSeason.isHardMode(), greenhouse, airC, random.nextFloat())) {
            ci.cancel();
        }
    }

    @Inject(method = "randomTick", at = @At("TAIL"))
    private void christmassurvival$greenhouseBoost(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (CHRISTMASSURVIVAL_BONUS_TICK.get() || !ChristmasSeason.isSnowAndIceActive()) return;
        if (GreenhouseManager.isInGreenhouse(level, pos) && random.nextFloat() < GreenhouseRules.BONUS_GREENHOUSE_GROWTH) {
            BlockState updated = level.getBlockState(pos);
            if (updated.getBlock() == state.getBlock()) {
                CHRISTMASSURVIVAL_BONUS_TICK.set(true);
                try {
                    updated.randomTick(level, pos, random);
                } finally {
                    CHRISTMASSURVIVAL_BONUS_TICK.set(false);
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.25, 0.2, 0.25, 0.01);
            }
        }
    }
}

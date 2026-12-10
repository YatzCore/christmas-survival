package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CarvedPumpkinBlock.class)
public abstract class CarvedPumpkinBlockMixin {
    @Inject(method = "spawnGolemInWorld", at = @At("TAIL"))
    private static void christmassurvival$onGolemBuilt(Level level, BlockPattern.BlockPatternMatch patternMatch, Entity golem, BlockPos pos, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && (golem instanceof IronGolem || golem instanceof SnowGolem)) {
            SurveillanceTracker.onGolemBuilt(serverLevel, pos);
        }
    }
}

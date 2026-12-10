package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PrimedTnt.class)
public abstract class PrimedTntMixin {
    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)V", at = @At("TAIL"))
    private void christmassurvival$onTntPrimed(Level level, double x, double y, double z, @Nullable LivingEntity owner, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel && owner instanceof ServerPlayer serverPlayer) {
            SurveillanceTracker.onTntIgnited(serverPlayer, serverLevel, BlockPos.containing(x, y, z));
        }
    }
}

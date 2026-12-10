package com.christmassurvival.mixin;

import com.christmassurvival.season.ChristmasSeason;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public abstract class BiomeMixin {
    @Shadow
    public abstract boolean hasPrecipitation();

    @Inject(method = "coldEnoughToSnow", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$winterSnowInRainBiomes(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ChristmasSeason.isQueryingBaseTemperature()) return;
        if (!this.hasPrecipitation()) return; // Keep Deserts, Savannas, Badlands, Nether & End dry!
        if (ChristmasSeason.isSnowAndIceActive() || ChristmasSeason.isClientSnowAndIceActive()) {
            cir.setReturnValue(true);
        }
    }
}

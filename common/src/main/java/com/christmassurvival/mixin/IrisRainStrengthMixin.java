package com.christmassurvival.mixin;

import com.christmassurvival.client.BlizzardFog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shader packs build their storm look (overcast sky, dense snow fog in cold biomes) from Iris's
 * {@code rainStrength} uniform. Our blizzards keep vanilla rain off (so the wind-driven snow isn't
 * mixed with vanilla's vertical snow curtains), which made packs see a clear night. Feed the blizzard
 * into that uniform only, so packs such as Complementary switch to their snowstorm atmosphere while
 * vanilla weather, sounds and gameplay stay untouched. Skipped silently when Iris isn't installed.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CommonUniforms", remap = false)
public abstract class IrisRainStrengthMixin {
    @Inject(method = "getRainStrength", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void christmassurvival$blizzardAsRain(CallbackInfoReturnable<Float> cir) {
        float storm = BlizzardFog.shaderStormStrength();
        if (storm > cir.getReturnValueF()) {
            cir.setReturnValue(storm);
        }
    }
}

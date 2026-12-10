package com.christmassurvival.mixin;

import com.christmassurvival.client.shader.ShaderPackLights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Before Iris reads a shader pack's settings, a supported pack gets its coloured-light options switched on the
 * first time it is seen (see {@link ShaderPackLights#beforeIrisReadsSettings}). Skipped when Iris isn't installed.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public abstract class IrisPackSettingsMixin {
    @Inject(method = "tryReadConfigProperties", at = @At("HEAD"), require = 0, remap = false)
    private static void christmassurvival$lightOptions(Path settingsTxt, CallbackInfoReturnable<Optional<Properties>> cir) {
        ShaderPackLights.beforeIrisReadsSettings(settingsTxt);
    }
}

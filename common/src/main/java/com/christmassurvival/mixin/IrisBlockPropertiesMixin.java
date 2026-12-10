package com.christmassurvival.mixin;

import com.christmassurvival.client.shader.ShaderPackLights;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

/**
 * As Iris reads a shader pack's block.properties, the mod's lights are added to the pack's coloured-light IDs
 * (see {@link ShaderPackLights}). In memory only; skipped silently when Iris isn't installed.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shaderpack.IdMap", remap = false)
public abstract class IrisBlockPropertiesMixin {
    @Inject(method = "readProperties", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void christmassurvival$addLights(Path shaderPath, String name, CallbackInfoReturnable<String> cir) {
        try {
            String text = cir.getReturnValue();
            String out = ShaderPackLights.onIrisReadProperties(name, text);
            if (out != text) cir.setReturnValue(out);
        } catch (Throwable ignored) {
            // never break shader loading
        }
    }
}

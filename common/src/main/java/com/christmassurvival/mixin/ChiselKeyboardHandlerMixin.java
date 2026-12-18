package com.christmassurvival.mixin;

import com.christmassurvival.client.sculpt.ChiselPreviewRenderer;
import com.christmassurvival.network.CarveVoxelPayload;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class ChiselKeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$shortcut(long window, int key, int scan, int action, int mods, CallbackInfo ci) {
        if (key == GLFW.GLFW_KEY_Z && action == GLFW.GLFW_PRESS && Screen.hasControlDown()
                && ChiselPreviewRenderer.shortcut(CarveVoxelPayload.Action.UNDO)) ci.cancel();
    }
}

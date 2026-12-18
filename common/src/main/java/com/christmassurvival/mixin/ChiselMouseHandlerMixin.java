package com.christmassurvival.mixin;

import com.christmassurvival.client.sculpt.ChiselPreviewRenderer;
import com.christmassurvival.network.CarveVoxelPayload;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class ChiselMouseHandlerMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$shortcut(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (vertical != 0 && Screen.hasControlDown() && ChiselPreviewRenderer.shortcut(vertical > 0
                ? CarveVoxelPayload.Action.LARGER : CarveVoxelPayload.Action.SMALLER)) ci.cancel();
    }
}

package com.christmassurvival.fabric.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.christmassurvival.client.vehicle.VehicleKeys;
import com.christmassurvival.mixin.KeyMappingAccessor;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Vanilla/Fabric maps one KeyMapping per key in {@code KeyMapping.MAP}. Because {@link VehicleKeys} are contextual
 * (active only while riding a sled or sleigh) and default to Left Shift / Left Ctrl, re-assert non-vehicle bindings
 * in {@code MAP} after reset so on-foot Sneak and Sprint are never displaced.
 */
@Mixin(KeyMapping.class)
public abstract class FabricKeyMappingMixin {
    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;

    @Shadow
    @Final
    private static Map<InputConstants.Key, KeyMapping> MAP;

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void christmassurvival$preserveNonVehicleKeys(CallbackInfo ci) {
        for (KeyMapping mapping : ALL.values()) {
            if (!VehicleKeys.isVehicleKey(mapping)) {
                MAP.put(((KeyMappingAccessor) mapping).christmassurvival$getKey(), mapping);
            }
        }
    }
}

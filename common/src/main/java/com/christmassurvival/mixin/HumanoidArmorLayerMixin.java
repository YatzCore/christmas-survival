package com.christmassurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.christmassurvival.wearable.WearableItem;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Wearables have no vanilla armor texture (the 3D wearables layer draws them), so vanilla must not draw
 * its enchantment glint on the invisible vanilla armor shape; the wearables layer glints the real model.
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @WrapOperation(method = "renderArmorPiece*", // NeoForge adds a 12-arg overload; the 6-arg one only delegates
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"))
    private boolean christmassurvival$noVanillaGlintOnWearables(ItemStack stack, Operation<Boolean> original) {
        return !(stack.getItem() instanceof WearableItem) && original.call(stack);
    }
}

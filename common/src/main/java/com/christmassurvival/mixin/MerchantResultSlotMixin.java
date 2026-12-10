package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantResultSlot.class)
public abstract class MerchantResultSlotMixin {
    @Inject(method = "onTake", at = @At("TAIL"))
    private void christmassurvival$onTradeTaken(Player player, ItemStack stack, CallbackInfo ci) {
        if (!player.level().isClientSide()) {
            SurveillanceTracker.onVillagerTrade(player, stack);
        }
    }
}

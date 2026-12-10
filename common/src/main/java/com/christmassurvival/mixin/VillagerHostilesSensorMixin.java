package com.christmassurvival.mixin;

import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Villagers treat a player in full Krampus Regalia like a hostile mob within 8 blocks, so they panic. */
@Mixin(VillagerHostilesSensor.class)
public abstract class VillagerHostilesSensorMixin {
    @Inject(method = "isMatchingEntity", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$fearKrampusRegalia(LivingEntity villager, LivingEntity other, CallbackInfoReturnable<Boolean> cir) {
        if (other instanceof Player player && !player.isSpectator() && !player.isCreative()
                && player.distanceToSqr(villager) <= 8.0 * 8.0 && WearableEffects.krampusAllies(player)) {
            cir.setReturnValue(true);
        }
    }
}

package com.christmassurvival.mixin;

import com.christmassurvival.surveillance.SurveillanceTracker;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class AnimalMixin {
    @Inject(method = "setInLove", at = @At("TAIL"))
    private void christmassurvival$onAnimalFed(@Nullable Player player, CallbackInfo ci) {
        Animal self = (Animal) (Object) this;
        if (player != null && !self.level().isClientSide()) {
            SurveillanceTracker.onAnimalFed(player, self);
        }
    }
}

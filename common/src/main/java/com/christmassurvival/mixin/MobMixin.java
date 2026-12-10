package com.christmassurvival.mixin;

import com.christmassurvival.thermal.ThermalManager;
import com.christmassurvival.vehicle.SledHitch;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An animal hitched to a sled or sleigh (a dog, or a horse, donkey or mule) runs where the vehicle puts it: its AI
 * (goals, pathing, sitting, attacking) pauses. Crystal-frozen mobs are also locked in place until thawed or shattered.
 */
@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$pauseWhenHitched(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (SledHitch.isHitched(self) || ThermalManager.isCrystallized(self)) {
            self.xxa = 0;
            self.zza = 0;
            self.setJumping(false);
            self.getNavigation().stop();
            ci.cancel();
        }
    }

    /**
     * A horse, donkey or mule on a sleigh's lead cannot be ridden or opened: an empty main hand unhitches it into the
     * hand, anything else does nothing. Only the main hand acts (the client retries a failed main-hand click with
     * the off hand), and a rider of that sleigh cannot unhitch from the seat. Injected at the top of {@code Mob.interact} (final, runs for every mob) because
     * Horse and AbstractChestedHorse override mobInteract, and it must run before vanilla's lead handling.
     */
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void christmassurvival$hitchedAnimalClick(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!((Object) this instanceof AbstractHorse horse) || !(horse.getLeashHolder() instanceof SledEntity sled)) return;
        boolean riderOfThatVehicle = player.getRootVehicle() == sled;
        switch (SledHitch.hitchedAnimalInteraction(true, player.getItemInHand(hand).isEmpty(),
                hand == InteractionHand.MAIN_HAND, riderOfThatVehicle)) {
            case UNHITCH -> {
                if (!horse.level().isClientSide) sled.unhitchToHand(horse, player);
                cir.setReturnValue(InteractionResult.sidedSuccess(horse.level().isClientSide));
            }
            case BLOCK -> cir.setReturnValue(InteractionResult.FAIL);
            case NORMAL -> { }
        }
    }
}

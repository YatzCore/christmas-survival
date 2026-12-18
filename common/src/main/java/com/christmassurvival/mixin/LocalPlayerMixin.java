package com.christmassurvival.mixin;

import com.christmassurvival.client.vehicle.VehicleKeys;
import com.christmassurvival.client.wearable.IceSkatesClient;
import com.christmassurvival.client.wearable.SkisClient;
import com.christmassurvival.network.SledInputPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.vehicle.SledControls;
import com.christmassurvival.vehicle.SledEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds vehicle keys to the sled/sleigh (Left Shift = Boost, Space = Handbrake/Drift, Left Ctrl = Jump, X = Dismount),
 * suppresses vanilla Shift-dismount and Space-jump while riding, updates the mount hint overlay, and runs Ice Skates
 * client skating physics.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Unique
    private int christmassurvival$lastSledInput = -1;

    @Unique
    private boolean christmassurvival$wasRidingSled = false;

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/Input;tick(ZF)V", shift = At.Shift.AFTER))
    private void christmassurvival$remapVehicleControlsAfterInput(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        boolean ridingSled = self.getVehicle() instanceof SledEntity;
        if (ridingSled) {
            self.input.shiftKeyDown = VehicleKeys.isDismountDown();
            self.input.jumping = false;
            if (!christmassurvival$wasRidingSled) {
                Minecraft.getInstance().gui.setOverlayMessage(
                        Component.translatable("mount.onboard", VehicleKeys.DISMOUNT.getTranslatedKeyMessage()),
                        false
                );
            }
        } else {
            IceSkatesClient.beforeTravel(self);
            SkisClient.beforeTravel(self);
        }
        christmassurvival$wasRidingSled = ridingSled;
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void christmassurvival$afterIceSkatesTravel(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        IceSkatesClient.afterTravel(self);
        SkisClient.afterTravel(self);
        com.christmassurvival.client.sports.HockeyAnimation.clientTick();
        if (com.christmassurvival.client.sports.HockeyAnimation.isHockeyStick(self.getMainHandItem())
                && self.swinging && self.swingTime == 1) {
            if (com.christmassurvival.client.sports.HockeyAnimation.shouldSendSwingPacket()) {
                com.christmassurvival.client.sports.HockeyAnimation.triggerShotFollowThrough(false);
                Services.PLATFORM.sendToServer(new com.christmassurvival.network.HockeyStickSwingPayload(self.isShiftKeyDown()));
            }
        }
    }

    @Inject(method = "rideTick", at = @At("HEAD"))
    private void christmassurvival$remapVehicleDismountOnRideTick(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (self.getVehicle() instanceof SledEntity) {
            self.input.shiftKeyDown = VehicleKeys.isDismountDown();
            self.input.jumping = false;
        }
    }

    @Inject(method = "rideTick", at = @At("TAIL"))
    private void christmassurvival$driveSled(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (self.getControlledVehicle() instanceof SledEntity sled) {
            SledControls c = new SledControls(
                    self.input.up,
                    self.input.down,
                    self.input.left,
                    self.input.right,
                    VehicleKeys.isBoostDown(),
                    VehicleKeys.isBrakeDown(),
                    VehicleKeys.isJumpDown()
            );
            sled.setInput(c);
            byte packed = c.pack();
            if (packed != christmassurvival$lastSledInput) {
                christmassurvival$lastSledInput = packed;
                Services.PLATFORM.sendToServer(new SledInputPayload(packed));
            }
        } else {
            christmassurvival$lastSledInput = -1;
        }
    }
}

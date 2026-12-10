package com.christmassurvival.mixin;

import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.SnowballItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Mittens throw snowballs 1.5x faster. */
@Mixin(SnowballItem.class)
public abstract class SnowballItemMixin {
    @ModifyArg(method = "use", index = 4, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/Snowball;shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private float christmassurvival$mittensVelocity(Entity shooter, float xRot, float yRot, float roll, float velocity, float inaccuracy) {
        return WearableEffects.throwsWithMittens(shooter) ? velocity * 1.5f : velocity;
    }
}

package com.christmassurvival.mixin;

import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Snow golems pelt anyone wearing the Evil Snowman disguise. */
@Mixin(SnowGolem.class)
public abstract class SnowGolemMixin extends AbstractGolem {
    protected SnowGolemMixin(EntityType<? extends AbstractGolem> type, Level level) {
        super(type, level);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void christmassurvival$hateDisguisedPlayers(CallbackInfo ci) {
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                WearableEffects::snowGolemsHate));
    }
}

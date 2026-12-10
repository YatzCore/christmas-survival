package com.christmassurvival.entity.ai;

import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

/** Evil Snowmen defend a nearby player in full Krampus Regalia: they go after whatever last hurt that player. */
public class KrampusAllyDefendGoal extends TargetGoal {
    private static final double RANGE = 16.0;
    private LivingEntity attacker;

    public KrampusAllyDefendGoal(Mob mob) {
        super(mob, false);
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (this.mob.tickCount % 10 != 0) return false;
        for (Player player : this.mob.level().getEntitiesOfClass(Player.class, this.mob.getBoundingBox().inflate(RANGE),
                p -> !p.isSpectator() && WearableEffects.krampusAllies(p))) {
            LivingEntity threat = WearableEffects.allyTarget(player);
            if (threat != null && threat != this.mob && this.canAttack(threat, TargetingConditions.DEFAULT)) {
                this.attacker = threat;
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        this.mob.setTarget(this.attacker);
        super.start();
    }
}

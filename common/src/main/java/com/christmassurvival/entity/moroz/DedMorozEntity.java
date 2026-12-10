package com.christmassurvival.entity.moroz;

import com.christmassurvival.season.MorozVisitManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * Ded Moroz — the Slavic New Year bringer of winter and gifts.
 * Invulnerable to normal damage (strikes trigger his Morozko wrath instead),
 * and transient to the active visit (never persisted across saves).
 */
public class DedMorozEntity extends PathfinderMob {
    private UUID visitTargetUuid;

    public DedMorozEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 16.0f));
    }

    public void setVisitTargetUuid(UUID uuid) {
        this.visitTargetUuid = uuid;
    }

    public UUID getVisitTargetUuid() {
        return visitTargetUuid;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.2, getZ(), 16, 0.4, 0.5, 0.4, 0.04);
            this.playSound(SoundEvents.GLASS_HIT, 0.9f, 0.8f);
            if (source.getEntity() instanceof ServerPlayer attacker) {
                MorozVisitManager.onMorozAttacked(this, attacker);
            }
        }
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level() instanceof ServerLevel && player instanceof ServerPlayer sp && hand == InteractionHand.MAIN_HAND) {
            MorozVisitManager.onMorozInteract(this, sp);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide());
    }
}

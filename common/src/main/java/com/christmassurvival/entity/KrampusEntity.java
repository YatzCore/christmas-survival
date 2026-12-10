package com.christmassurvival.entity;

import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class KrampusEntity extends Monster {
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.christmassurvival.krampus"),
            BossEvent.BossBarColor.RED,
            BossEvent.BossBarOverlay.NOTCHED_6
    );
    private int novaCooldown = 100;
    private boolean summonedMinions = false;

    public KrampusEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 140.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0f));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // Cozy Slippers: Krampus cannot pick out a slipper wearer beyond 12 blocks
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> !com.christmassurvival.wearable.WearableEffects.hiddenFromKrampus(p, this)));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        // ...and loses track of one who slips away beyond 12 blocks
        if (this.getTarget() != null && this.tickCount % 10 == 0
                && com.christmassurvival.wearable.WearableEffects.hiddenFromKrampus(this.getTarget(), this)) {
            this.setTarget(null);
        }

        // Summon 2 Evil Snowmen once at <= 50% HP
        if (!summonedMinions && this.getHealth() <= this.getMaxHealth() * 0.5f && this.getTarget() != null) {
            summonedMinions = true;
            this.playSound(SoundEvents.RAVAGER_ROAR, 1.3f, 0.6f);
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.5, this.getZ(), 32, 1.0, 1.0, 1.0, 0.08);
            for (int i = 0; i < 2; i++) {
                EvilSnowmanEntity minion = ModEntities.EVIL_SNOWMAN.get().create(serverLevel);
                if (minion != null) {
                    double ox = (i == 0 ? 2.2 : -2.2);
                    minion.moveTo(this.getX() + ox, this.getY(), this.getZ() + 1.0, this.getYRot(), 0);
                    minion.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(this.blockPosition()), MobSpawnType.REINFORCEMENT, null);
                    minion.setTarget(this.getTarget());
                    serverLevel.addFreshEntity(minion);
                }
            }
        }

        // Periodic Frost-Chain Nova every 8 seconds when target is close
        if (novaCooldown > 0) {
            novaCooldown--;
        } else if (this.getTarget() != null && this.distanceToSqr(this.getTarget()) < 49.0) {
            novaCooldown = 160;
            unleashFrostChainNova(serverLevel);
        }
    }

    private void unleashFrostChainNova(ServerLevel level) {
        this.playSound(SoundEvents.CHAIN_BREAK, 1.4f, 0.5f);
        this.playSound(SoundEvents.WITHER_AMBIENT, 0.9f, 0.6f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0, this.getZ(), 45, 3.0, 0.6, 3.0, 0.12);
        level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.8, this.getZ(), 20, 2.0, 0.5, 2.0, 0.06);

        AABB area = this.getBoundingBox().inflate(5.0);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, e -> e != this && !(e instanceof EvilSnowmanEntity) && e.isAlive());
        for (LivingEntity victim : victims) {
            victim.hurt(this.damageSources().mobAttack(this), 5.0f);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
            victim.setTicksFrozen(Math.min(victim.getTicksFrozen() + 120, 300));
            Vec3 push = victim.position().subtract(this.position()).normalize().scale(0.8);
            victim.push(push.x, 0.35, push.z);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
            this.playSound(SoundEvents.CHAIN_HIT, 1.0f, 0.7f);
        }
        return hit;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer serverPlayer) {
        super.startSeenByPlayer(serverPlayer);
        this.bossEvent.addPlayer(serverPlayer);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer serverPlayer) {
        super.stopSeenByPlayer(serverPlayer);
        this.bossEvent.removePlayer(serverPlayer);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.KRAMPUS_HORN.get(), 1));
        this.spawnAtLocation(new ItemStack(ModItems.CURSED_COAL.get(), 3 + this.random.nextInt(4)));
        this.spawnAtLocation(new ItemStack(com.christmassurvival.wearable.ModWearables.KRAMPUS_FUR.get(), 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.EMERALD, 2 + this.random.nextInt(3)));
        this.spawnAtLocation(new ItemStack(Items.DIAMOND, 1 + this.random.nextInt(2)));
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240; // Once every ~12 seconds instead of spamming
    }

    @Override
    protected float getSoundVolume() {
        return 0.7f;
    }

    @Override
    public float getVoicePitch() {
        return (this.random.nextFloat() - this.random.nextFloat()) * 0.15f + 0.65f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }
}

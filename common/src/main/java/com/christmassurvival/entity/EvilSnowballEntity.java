package com.christmassurvival.entity;

import com.christmassurvival.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class EvilSnowballEntity extends ThrowableItemProjectile {
    public EvilSnowballEntity(EntityType<? extends EvilSnowballEntity> entityType, Level level) {
        super(entityType, level);
    }

    public EvilSnowballEntity(Level level, LivingEntity shooter) {
        super(ModEntities.EVIL_SNOWBALL.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        // Mittens halve the ice-laced effect; a full evil-snowman sweater shrugs it off entirely
        float factor = com.christmassurvival.wearable.WearableEffects.evilSnowballFactor(target);
        target.hurt(this.damageSources().thrown(this, this.getOwner()), 3.0f * factor);
        if (target instanceof LivingEntity living && factor > 0.0f) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.round(60 * factor), 0));
            living.setTicksFrozen(Math.min(living.getTicksFrozen() + Math.round(70 * factor), 260));
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, (byte) 3);
            this.discard();
        }
    }
}

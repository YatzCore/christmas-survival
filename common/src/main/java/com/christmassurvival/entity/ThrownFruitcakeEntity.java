package com.christmassurvival.entity;

import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Heavy thrown Fruitcake projectile: knocks targets back and drops intact because fruitcake cannot be destroyed.
 */
public class ThrownFruitcakeEntity extends ThrowableItemProjectile {
    public ThrownFruitcakeEntity(EntityType<? extends ThrownFruitcakeEntity> entityType, Level level) {
        super(entityType, level);
    }

    public ThrownFruitcakeEntity(Level level, LivingEntity shooter) {
        super(ModEntities.THROWN_FRUITCAKE.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.FRUITCAKE.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        target.hurt(this.damageSources().thrown(this, this.getOwner()), 3.0f);
        if (target instanceof LivingEntity living) {
            Vec3 push = this.getDeltaMovement().multiply(1.0, 0.0, 1.0);
            if (push.lengthSqr() > 1e-4) {
                push = push.normalize();
                living.knockback(0.9f, -push.x, -push.z);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35f, 1.55f);
            ItemEntity drop = new ItemEntity(this.level(), this.getX(), this.getY() + 0.1, this.getZ(),
                    new ItemStack(ModItems.FRUITCAKE.get()));
            drop.setPickUpDelay(20);
            this.level().addFreshEntity(drop);
            this.discard();
        }
    }
}

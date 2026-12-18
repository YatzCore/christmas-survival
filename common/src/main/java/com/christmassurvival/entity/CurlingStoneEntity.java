package com.christmassurvival.entity;

import com.christmassurvival.item.HockeyStickItem;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.sports.IceSportsPhysics;
import com.christmassurvival.wearable.WearableEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Frozen-lake Curling Stone (Red or Blue team):
 * - Smooth curved curl on Lake Ice with realistic board rebound and stone-to-stone elastic takeouts
 * - Sweeping ahead with a Shovel (or Hockey Stick) polishes the ice, lowers friction, and holds a straighter line!
 * - Left-Click gives a small adjustment nudge (or picks up when sneaking); Right-Click picks up cleanly.
 */
public class CurlingStoneEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_TEAM =
            SynchedEntityData.defineId(CurlingStoneEntity.class, EntityDataSerializers.INT);
    public static final double RADIUS = 0.34;

    private int curlSign = 1;
    private int sweptTicks = 0;

    public CurlingStoneEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TEAM, 0);
    }

    public int team() {
        return entityData.get(DATA_TEAM);
    }

    public void setTeam(int team) {
        entityData.set(DATA_TEAM, team == 1 ? 1 : 0);
    }

    public void launch(double vx, double vz, int curlSign) {
        this.curlSign = curlSign >= 0 ? 1 : -1;
        setDeltaMovement(vx, 0.0, vz);
        this.hurtMarked = true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getEntity() instanceof Player player) {
            if (!level().isClientSide()) {
                if (player.isShiftKeyDown()) {
                    return pickUp(player);
                }
                Vec3 look = player.getLookAngle();
                Vec3 dir = new Vec3(look.x, 0.0, look.z);
                if (dir.lengthSqr() > 1e-4) dir = dir.normalize();
                launch(dir.x * 0.34, dir.z * 0.34, curlSign);
                level().playSound(null, blockPosition(), SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.65f, 1.05f);
            }
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        pickUp(player);
        return InteractionResult.CONSUME;
    }

    private boolean pickUp(Player player) {
        ItemStack stack = team() == 1 && ModItems.CURLING_STONE_BLUE != null
                ? new ItemStack(ModItems.CURLING_STONE_BLUE.get())
                : (ModItems.CURLING_STONE_RED != null ? new ItemStack(ModItems.CURLING_STONE_RED.get()) : ItemStack.EMPTY);
        if (!stack.isEmpty() && !player.getAbilities().instabuild && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        discard();
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (sweptTicks > 0) sweptTicks--;

        Vec3 prev = getDeltaMovement();
        double vy = onGround() ? 0.0 : prev.y - 0.06;
        if (isInWater()) vy += 0.04;

        double preX = getX();
        double preZ = getZ();
        move(MoverType.SELF, new Vec3(prev.x, vy, prev.z));

        boolean hitX = horizontalCollision && Math.abs(prev.x) > 1e-4 && Math.abs((getX() - preX) - prev.x) > Math.abs(prev.x) * 0.35;
        boolean hitZ = horizontalCollision && Math.abs(prev.z) > 1e-4 && Math.abs((getZ() - preZ) - prev.z) > Math.abs(prev.z) * 0.35;

        if (level().isClientSide()) return;

        double speed = Math.hypot(prev.x, prev.z);
        if ((hitX || hitZ) && speed > 0.12) {
            level().playSound(null, blockPosition(), SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.7f, 0.9f);
        }

        if (speed > 0.03) {
            checkSweeping();
            collideWithOtherStones();
        }

        Vec3 after = getDeltaMovement();
        boolean onIce = isOnIceSurface();
        IceSportsPhysics.Step2D next = IceSportsPhysics.stepCurlingWithRebound(
                after.x, after.z, onIce, sweptTicks > 0, curlSign, hitX, hitZ);
        setDeltaMovement(next.vx(), onGround() ? 0.0 : after.y, next.vz());
    }

    private void checkSweeping() {
        AABB area = getBoundingBox().inflate(2.6, 1.2, 2.6);
        for (Player p : level().getEntitiesOfClass(Player.class, area)) {
            ItemStack main = p.getMainHandItem();
            boolean hasSweeper = main.getItem() instanceof ShovelItem
                    || main.is(ItemTags.SHOVELS)
                    || main.getItem() instanceof HockeyStickItem;
            if (!hasSweeper) continue;
            if (p.swinging || p.isShiftKeyDown()) {
                sweptTicks = 14;
                if (level() instanceof ServerLevel sl && random.nextInt(2) == 0) {
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.07, getZ(), 3, 0.28, 0.02, 0.28, 0.015);
                    sl.playSound(null, blockPosition(), SoundEvents.SNOW_STEP, SoundSource.PLAYERS, 0.38f, 1.55f);
                }
                break;
            }
        }
    }

    private void collideWithOtherStones() {
        List<CurlingStoneEntity> others = level().getEntitiesOfClass(CurlingStoneEntity.class,
                getBoundingBox().inflate(RADIUS * 2.4), o -> o != this && !o.isRemoved());
        for (CurlingStoneEntity other : others) {
            Vec3 av = getDeltaMovement();
            Vec3 bv = other.getDeltaMovement();
            double otherSpd = Math.hypot(bv.x, bv.z);
            // Resolve pair once: if both moving, lower ID handles; if only 'this' is moving, always resolve!
            if (otherSpd > 0.03 && other.getId() < this.getId()) continue;

            double dist = Math.hypot(other.getX() - getX(), other.getZ() - getZ());
            if (dist >= RADIUS * 2.0) continue;

            IceSportsPhysics.Collision2D res = IceSportsPhysics.collideStones(
                    getX(), getZ(), av.x, av.z,
                    other.getX(), other.getZ(), bv.x, bv.z, RADIUS);
            setPos(res.ax(), getY(), res.az());
            other.setPos(res.bx(), other.getY(), res.bz());
            setDeltaMovement(res.avx(), av.y, res.avz());
            other.setDeltaMovement(res.bvx(), bv.y, res.bvz());
            this.hurtMarked = true;
            other.hurtMarked = true;
            level().playSound(null, blockPosition(), SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.92f, 1.05f);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE,
                        (getX() + other.getX()) * 0.5, getY() + 0.14, (getZ() + other.getZ()) * 0.5,
                        8, 0.12, 0.05, 0.12, 0.04);
            }
        }
    }

    private boolean isOnIceSurface() {
        BlockPos onPos = getOnPos();
        BlockState onState = level().getBlockState(onPos);
        if (WearableEffects.isIce(onState)) return true;
        if (onState.getBlock() instanceof SnowLayerBlock && onState.getValue(SnowLayerBlock.LAYERS) <= 2) {
            return WearableEffects.isIce(level().getBlockState(onPos.below()));
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setTeam(tag.getInt("Team"));
        curlSign = tag.getInt("CurlSign") < 0 ? -1 : 1;
        sweptTicks = tag.getInt("SweptTicks");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Team", team());
        tag.putInt("CurlSign", curlSign);
        tag.putInt("SweptTicks", sweptTicks);
    }
}

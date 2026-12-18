package com.christmassurvival.entity.wildlife;

import com.christmassurvival.block.ChristmasTreeBlock;
import com.christmassurvival.block.ChristmasTreeBlockEntity;
import com.christmassurvival.block.ChristmasTreePartBlock;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.tree.TreeStage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

/**
 * Wind-Up Nutcracker Guardian (Щелкунчик): wooden toy soldier you wind with a key, station near
 * your Christmas Tree or doorway, dye in 6 uniform colours, and deploy to defend against Evil Snowmen,
 * Krampus, Blizz-Wisps, and nighttime monsters. Freezes into a crisp statue when unwound.
 */
public class NutcrackerEntity extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(NutcrackerEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> WIND_TICKS =
            SynchedEntityData.defineId(NutcrackerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PATROL_MODE =
            SynchedEntityData.defineId(NutcrackerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> UNIFORM_COLOR =
            SynchedEntityData.defineId(NutcrackerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> HOME_POS =
            SynchedEntityData.defineId(NutcrackerEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Integer> ATTACK_TICKS =
            SynchedEntityData.defineId(NutcrackerEntity.class, EntityDataSerializers.INT);

    public NutcrackerEntity(EntityType<? extends NutcrackerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 36.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 18.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(WIND_TICKS, NutcrackerRules.WIND_PER_TURN);
        builder.define(PATROL_MODE, NutcrackerRules.Mode.GUARD_POST.id);
        builder.define(UNIFORM_COLOR, 0);
        builder.define(HOME_POS, Optional.empty());
        builder.define(ATTACK_TICKS, 0);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return this.entityData.get(OWNER_UUID).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(OWNER_UUID, Optional.ofNullable(uuid));
    }

    public int getWindTicks() {
        return this.entityData.get(WIND_TICKS);
    }

    public void setWindTicks(int ticks) {
        this.entityData.set(WIND_TICKS, Math.max(0, Math.min(NutcrackerRules.MAX_WIND_TICKS, ticks)));
    }

    public boolean isWound() {
        return NutcrackerRules.isWound(getWindTicks());
    }

    public NutcrackerRules.Mode getPatrolMode() {
        return NutcrackerRules.Mode.byId(this.entityData.get(PATROL_MODE));
    }

    public void setPatrolMode(NutcrackerRules.Mode mode) {
        this.entityData.set(PATROL_MODE, mode.id);
    }

    public int getUniformColor() {
        return this.entityData.get(UNIFORM_COLOR);
    }

    public void setUniformColor(int color) {
        this.entityData.set(UNIFORM_COLOR, Math.max(0, Math.min(5, color)));
    }

    @Nullable
    public BlockPos getHomePos() {
        return this.entityData.get(HOME_POS).orElse(null);
    }

    public void setHomePos(@Nullable BlockPos pos) {
        this.entityData.set(HOME_POS, Optional.ofNullable(pos == null ? null : pos.immutable()));
    }

    public int getAttackTicks() {
        return this.entityData.get(ATTACK_TICKS);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new WoundMeleeGoal(this));
        this.goalSelector.addGoal(2, new PatrolPostGoal(this));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0f) {
            @Override
            public boolean canUse() {
                return isWound() && super.canUse();
            }
        });

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isWound() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                target -> isWound() && NutcrackerRules.isAutoTarget(target)));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            int atk = this.entityData.get(ATTACK_TICKS);
            if (atk > 0) this.entityData.set(ATTACK_TICKS, atk - 1);

            if (getHomePos() == null) {
                setHomePos(this.blockPosition());
            }

            int wind = getWindTicks();
            if (wind > 0) {
                boolean active = getTarget() != null || this.getDeltaMovement().horizontalDistanceSqr() > 0.002;
                if (active || this.tickCount % 2 == 0) {
                    setWindTicks(wind - 1);
                }
                if (this.getDeltaMovement().horizontalDistanceSqr() > 0.003 && this.tickCount % 18 == 0) {
                    this.level().playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(),
                            SoundSource.NEUTRAL, 0.25f, 1.35f + this.random.nextFloat() * 0.1f);
                }
            } else {
                this.getNavigation().stop();
                this.setTarget(null);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!isWound()) return false;
        float base = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float dmg = target instanceof LivingEntity le ? NutcrackerRules.bonusDamageVs(le, base) : base;
        boolean hit = target.hurt(this.damageSources().mobAttack(this), dmg);
        if (hit) {
            this.entityData.set(ATTACK_TICKS, 10);
            this.level().playSound(null, blockPosition(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.85f, 1.15f);
            this.level().playSound(null, blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 0.6f, 1.6f);
        }
        return hit;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Wind-Up Key: wind + toggle mode on sneak
        if (ModItems.WIND_UP_KEY != null && stack.is(ModItems.WIND_UP_KEY.get())) {
            if (!this.level().isClientSide() && this.level() instanceof ServerLevel sl) {
                if (player.isSecondaryUseActive()) {
                    NutcrackerRules.Mode next = NutcrackerRules.nextMode(getPatrolMode());
                    setPatrolMode(next);
                    if (next == NutcrackerRules.Mode.TREE_PATROL) {
                        BlockPos tree = findNearestTree(sl, blockPosition(), 14);
                        if (tree != null) setHomePos(tree);
                    } else {
                        setHomePos(blockPosition());
                    }
                    sl.playSound(null, blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.7f, 1.3f);
                    if (player instanceof ServerPlayer sp) {
                        String key = next == NutcrackerRules.Mode.TREE_PATROL
                                ? "message.christmassurvival.nutcracker_tree_patrol"
                                : "message.christmassurvival.nutcracker_guard_post";
                        sp.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
                    }
                } else {
                    int nextWind = NutcrackerRules.windUp(getWindTicks(), NutcrackerRules.WIND_PER_TURN);
                    setWindTicks(nextWind);
                    com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.NUTCRACKER_WOUND);
                    float ratio = nextWind / (float) NutcrackerRules.MAX_WIND_TICKS;
                    sl.playSound(null, blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.7f, 0.9f + ratio * 0.6f);
                    sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.4f, 1.2f + ratio * 0.4f);
                    sl.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.9, getZ(), 5, 0.25, 0.25, 0.25, 0.04);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // Paint uniform with dye
        if (stack.getItem() instanceof DyeItem dye) {
            int colorIdx = NutcrackerRules.uniformFromDye(dye.getDyeColor());
            if (!this.level().isClientSide()) {
                setUniformColor(colorIdx);
                stack.consume(1, player);
                this.level().playSound(null, blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 0.8f, 1.1f);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // Repair with planks or gold nuggets
        if ((stack.is(ItemTags.PLANKS) || stack.is(Items.GOLD_NUGGET)) && getHealth() < getMaxHealth()) {
            if (!this.level().isClientSide()) {
                heal(8.0f);
                stack.consume(1, player);
                this.level().playSound(null, blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.7f, 1.2f);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        // Sneak + empty hand: pack up back into NutcrackerItem
        boolean ownerOrFree = getOwnerUUID() == null || player.getUUID().equals(getOwnerUUID()) || player.getAbilities().instabuild;
        if (player.isSecondaryUseActive() && stack.isEmpty() && ownerOrFree && ModItems.NUTCRACKER != null) {
            if (!this.level().isClientSide()) {
                ItemStack drop = new ItemStack(ModItems.NUTCRACKER.get());
                CompoundTag tag = new CompoundTag();
                tag.putInt("UniformColor", getUniformColor());
                tag.putInt("WindTicks", getWindTicks());
                tag.putFloat("Health", getHealth());
                drop.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                if (!player.getInventory().add(drop)) {
                    this.spawnAtLocation(drop, 0.3f);
                }
                this.level().playSound(null, blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 0.7f, 1.2f);
                this.discard();
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        return super.mobInteract(player, hand);
    }

    @Nullable
    public static BlockPos findNearestTree(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -4; dy <= 4; dy++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).getBlock() instanceof ChristmasTreeBlock) {
                        double d2 = cursor.distSqr(center);
                        if (d2 < bestDistSq) {
                            bestDistSq = d2;
                            best = cursor.immutable();
                        }
                    }
                }
            }
        }
        return best;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (getOwnerUUID() != null) tag.putUUID("Owner", getOwnerUUID());
        tag.putInt("WindTicks", getWindTicks());
        tag.putInt("PatrolMode", getPatrolMode().id);
        tag.putInt("UniformColor", getUniformColor());
        BlockPos home = getHomePos();
        if (home != null) {
            tag.putInt("HomeX", home.getX());
            tag.putInt("HomeY", home.getY());
            tag.putInt("HomeZ", home.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) setOwnerUUID(tag.getUUID("Owner"));
        if (tag.contains("WindTicks")) setWindTicks(tag.getInt("WindTicks"));
        if (tag.contains("PatrolMode")) setPatrolMode(NutcrackerRules.Mode.byId(tag.getInt("PatrolMode")));
        if (tag.contains("UniformColor")) setUniformColor(tag.getInt("UniformColor"));
        if (tag.contains("HomeX") && tag.contains("HomeY") && tag.contains("HomeZ")) {
            setHomePos(new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ")));
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    // ==================== GOALS ====================

    private static final class WoundMeleeGoal extends MeleeAttackGoal {
        private final NutcrackerEntity nutcracker;

        WoundMeleeGoal(NutcrackerEntity nutcracker) {
            super(nutcracker, 1.25, true);
            this.nutcracker = nutcracker;
        }

        @Override
        public boolean canUse() {
            return nutcracker.isWound() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return nutcracker.isWound() && super.canContinueToUse();
        }
    }

    private static final class PatrolPostGoal extends Goal {
        private final NutcrackerEntity nutcracker;
        private int stepIndex = 0;
        private int pauseTicks = 0;
        private int travelTicks = 0;
        private BlockPos activeTarget;

        PatrolPostGoal(NutcrackerEntity nutcracker) {
            this.nutcracker = nutcracker;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!nutcracker.isWound() || nutcracker.getTarget() != null) return false;
            BlockPos home = nutcracker.getHomePos();
            if (home == null) return false;
            if (nutcracker.getPatrolMode() == NutcrackerRules.Mode.GUARD_POST) {
                return nutcracker.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 2.8;
            }
            TreeStage stage = treeStageAt(nutcracker.level(), home);
            double innerClear = stage != null ? stage.getCanopyRadius() + 0.85 : 1.5;
            double dx = nutcracker.getX() - (home.getX() + 0.5);
            double dz = nutcracker.getZ() - (home.getZ() + 0.5);
            // If accidentally pushed inside the tree canopy, step right back out without pausing
            if (dx * dx + dz * dz < innerClear * innerClear) {
                activeTarget = pickPerimeterWaypoint(nutcracker.level(), home, stage, true);
                return activeTarget != null;
            }
            if (pauseTicks > 0) {
                pauseTicks--;
                // Keep crisp outward facing at the post
                nutcracker.getLookControl().setLookAt(
                        nutcracker.getX() + dx, nutcracker.getEyeY(), nutcracker.getZ() + dz);
                return false;
            }
            activeTarget = pickPerimeterWaypoint(nutcracker.level(), home, stage, false);
            return activeTarget != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (!nutcracker.isWound() || nutcracker.getTarget() != null || activeTarget == null) return false;
            if (nutcracker.distanceToSqr(activeTarget.getX() + 0.5, activeTarget.getY(), activeTarget.getZ() + 0.5) <= 0.65) {
                return false;
            }
            return travelTicks < 110 && !nutcracker.getNavigation().isDone();
        }

        @Override
        public void start() {
            travelTicks = 0;
            BlockPos home = nutcracker.getHomePos();
            if (home == null) return;
            if (nutcracker.getPatrolMode() == NutcrackerRules.Mode.GUARD_POST) {
                activeTarget = home;
                nutcracker.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
                return;
            }
            if (activeTarget != null) {
                nutcracker.getNavigation().moveTo(activeTarget.getX() + 0.5, activeTarget.getY(), activeTarget.getZ() + 0.5, 0.96);
            }
        }

        @Override
        public void tick() {
            travelTicks++;
            if (activeTarget != null && travelTicks % 20 == 0) {
                nutcracker.getNavigation().moveTo(activeTarget.getX() + 0.5, activeTarget.getY(), activeTarget.getZ() + 0.5, 0.96);
            }
        }

        @Override
        public void stop() {
            activeTarget = null;
            pauseTicks = 22 + nutcracker.random.nextInt(18);
        }

        @Nullable
        private static TreeStage treeStageAt(Level level, BlockPos home) {
            if (level.getBlockEntity(home) instanceof ChristmasTreeBlockEntity be) {
                return be.getStage();
            }
            return null;
        }

        @Nullable
        private BlockPos pickPerimeterWaypoint(Level level, BlockPos home, @Nullable TreeStage stage, boolean emergencyExit) {
            double radius = NutcrackerRules.patrolRadiusFor(stage);
            double minDist = stage != null ? stage.getCanopyRadius() + 0.85 : 1.5;

            if (emergencyExit) {
                double dx = nutcracker.getX() - (home.getX() + 0.5);
                double dz = nutcracker.getZ() - (home.getZ() + 0.5);
                if (dx * dx + dz * dz > 0.01) {
                    int bestIdx = (int) Math.round(Math.atan2(dz, dx) / (Math.PI * 2.0) * NutcrackerRules.PATROL_STEPS);
                    stepIndex = Math.floorMod(bestIdx, NutcrackerRules.PATROL_STEPS);
                }
            }

            for (int tries = 0; tries < NutcrackerRules.PATROL_STEPS; tries++) {
                int idx = Math.floorMod(stepIndex + tries, NutcrackerRules.PATROL_STEPS);
                int[] off = NutcrackerRules.perimeterOffset(idx, NutcrackerRules.PATROL_STEPS, radius);
                BlockPos candidate = resolveOutsideSpot(level, home, home.offset(off[0], 0, off[1]), minDist);
                if (candidate != null) {
                    stepIndex = (idx + 1) % NutcrackerRules.PATROL_STEPS;
                    return candidate;
                }
            }
            return null;
        }

        @Nullable
        private static BlockPos resolveOutsideSpot(Level level, BlockPos home, BlockPos base, double minDist) {
            double dx = base.getX() - home.getX();
            double dz = base.getZ() - home.getZ();
            if (dx * dx + dz * dz < minDist * minDist) return null;

            for (int dy : new int[]{0, 1, -1, 2, -2}) {
                BlockPos feet = base.offset(0, dy, 0);
                BlockState st = level.getBlockState(feet);
                BlockState head = level.getBlockState(feet.above());
                BlockState ground = level.getBlockState(feet.below());
                if (isTreeBlock(st) || isTreeBlock(head) || isTreeBlock(ground)) continue;
                if (st.getCollisionShape(level, feet).isEmpty()
                        && head.getCollisionShape(level, feet.above()).isEmpty()
                        && !ground.getCollisionShape(level, feet.below()).isEmpty()) {
                    return feet;
                }
            }
            return null;
        }

        private static boolean isTreeBlock(BlockState st) {
            return st.getBlock() instanceof ChristmasTreeBlock || st.getBlock() instanceof ChristmasTreePartBlock;
        }
    }
}

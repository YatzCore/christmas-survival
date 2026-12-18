package com.christmassurvival.entity.wildlife;

import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.SnowIcePhysics;
import com.christmassurvival.vehicle.SledHitch;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.PetGear;
import com.christmassurvival.wearable.PetGearHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Wild Reindeer (Олень): roams snowy biomes in small herds, paws through snow to forage,
 * tames with glow lichen/carrots/apples, hitches to Sleighs & Troikas with a deep-snow speed bonus,
 * sheds renewable antlers in winter, and prances with aurora hoof sparkles at night.
 */
public class WildReindeerEntity extends Animal implements OwnableEntity, PetGearHolder, Saddleable {
    private static final EntityDataAccessor<Boolean> TAMED =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HAS_ANTLERS =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PAW_TICKS =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PRANCE_TICKS =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> PET_GEAR =
            SynchedEntityData.defineId(WildReindeerEntity.class, EntityDataSerializers.ITEM_STACK);

    private int antlerTimer = ReindeerRules.ANTLER_SHED_INTERVAL_TICKS;

    public WildReindeerEntity(EntityType<? extends WildReindeerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.195)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TAMED, false);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(SADDLED, false);
        builder.define(VARIANT, 0);
        builder.define(HAS_ANTLERS, true);
        builder.define(PAW_TICKS, 0);
        builder.define(PRANCE_TICKS, 0);
        builder.define(PET_GEAR, ItemStack.EMPTY);
    }

    public boolean isTamed() {
        return this.entityData.get(TAMED);
    }

    public void setTamed(boolean tamed) {
        this.entityData.set(TAMED, tamed);
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return this.entityData.get(OWNER_UUID).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(OWNER_UUID, Optional.ofNullable(uuid));
    }

    public int getVariant() {
        return this.entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, Math.max(0, Math.min(2, variant)));
    }

    public boolean hasAntlers() {
        return this.entityData.get(HAS_ANTLERS);
    }

    public void setHasAntlers(boolean antlers) {
        this.entityData.set(HAS_ANTLERS, antlers);
    }

    public int getPawTicks() {
        return this.entityData.get(PAW_TICKS);
    }

    public void setPawTicks(int ticks) {
        this.entityData.set(PAW_TICKS, Math.max(0, ticks));
    }

    public int getPranceTicks() {
        return this.entityData.get(PRANCE_TICKS);
    }

    public void setPranceTicks(int ticks) {
        this.entityData.set(PRANCE_TICKS, Math.max(0, ticks));
    }

    @Override
    public ItemStack christmassurvival$getPetGear() {
        return this.entityData.get(PET_GEAR);
    }

    @Override
    public void christmassurvival$setPetGear(ItemStack stack) {
        this.entityData.set(PET_GEAR, stack == null ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    @Override
    public boolean isSaddleable() {
        return isAlive() && !isBaby() && isTamed();
    }

    @Override
    public void equipSaddle(ItemStack stack, @Nullable SoundSource soundSource) {
        this.entityData.set(SADDLED, true);
        if (soundSource != null) {
            this.level().playSound(null, this, getSaddleSoundEvent(), soundSource, 0.5f, 1.0f);
        }
    }

    @Override
    public boolean isSaddled() {
        return this.entityData.get(SADDLED)
                || (ModWearables.REINDEER_TACK != null
                && christmassurvival$getPetGear().is(ModWearables.REINDEER_TACK.get()));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.55));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.05));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.15, ReindeerRules::isReindeerFood, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new HerdFollowGoal(this));
        this.goalSelector.addGoal(6, new PawSnowForageGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0f));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) {
            PetGear.tick(this);

            int paw = getPawTicks();
            if (paw > 0) setPawTicks(paw - 1);

            int prance = getPranceTicks();
            if (prance > 0) {
                setPranceTicks(prance - 1);
                if (prance % 4 == 0 && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.GLOW,
                            getX(), getY() + 0.12, getZ(), 2, 0.35, 0.08, 0.35, 0.01);
                }
            }

            // Antler shedding & regrowth
            if (!isBaby()) {
                if (--antlerTimer <= 0) {
                    if (hasAntlers() && ReindeerRules.canShedAntler(true, true, ChristmasSeason.isSnowAndIceActive())) {
                        setHasAntlers(false);
                        antlerTimer = ReindeerRules.ANTLER_REGROW_TICKS + this.random.nextInt(1200);
                        if (ModItems.SHED_ANTLER != null) {
                            this.spawnAtLocation(new ItemStack(ModItems.SHED_ANTLER.get()), 0.9f);
                        }
                        this.level().playSound(null, this.blockPosition(), SoundEvents.BONE_BLOCK_BREAK,
                                SoundSource.NEUTRAL, 0.55f, 1.25f);
                    } else if (!hasAntlers()) {
                        setHasAntlers(true);
                        antlerTimer = ReindeerRules.ANTLER_SHED_INTERVAL_TICKS + this.random.nextInt(2400);
                    } else {
                        antlerTimer = 1200;
                    }
                }
            }

            // Aurora hoof prancing
            if (this.tickCount % 40 == 0
                    && getPranceTicks() == 0
                    && !isVehicle()
                    && !SledHitch.isHitched(this)
                    && ReindeerRules.shouldPranceUnderAurora(isTamed(),
                    ChristmasSeason.isAuroraAndSleighActive(),
                    this.level().isNight(),
                    this.level().canSeeSky(this.blockPosition()))
                    && this.random.nextFloat() < 0.16f) {
                setPranceTicks(44);
                this.level().playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.NEUTRAL, 0.28f, 1.55f + this.random.nextFloat() * 0.25f);
            }
        }
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return ReindeerRules.isReindeerFood(stack);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Saddle placement / removal
        if (isTamed() && player.getUUID().equals(getOwnerUUID()) && !isBaby()) {
            if (stack.is(Items.SADDLE) && !this.entityData.get(SADDLED)) {
                if (!this.level().isClientSide()) {
                    equipSaddle(stack, SoundSource.NEUTRAL);
                    stack.consume(1, player);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
            if (stack.is(Items.SHEARS) && player.isSecondaryUseActive() && this.entityData.get(SADDLED)) {
                if (!this.level().isClientSide()) {
                    this.entityData.set(SADDLED, false);
                    this.spawnAtLocation(new ItemStack(Items.SADDLE), 0.5f);
                    stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                    this.level().playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.8f, 1.0f);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
        }

        // Taming / Healing / Breeding
        if (isFood(stack)) {
            if (!isTamed()) {
                if (!this.level().isClientSide()) {
                    float chance = ReindeerRules.tameChance(stack);
                    stack.consume(1, player);
                    if (this.random.nextFloat() < chance) {
                        setTamed(true);
                        setOwnerUUID(player.getUUID());
            com.christmassurvival.advancement.WinterEventTrigger.award(player, com.christmassurvival.registry.ModCriteriaTriggers.REINDEER_TAMED);
                        this.navigation.stop();
                        this.level().broadcastEntityEvent(this, (byte) 7);
                        this.level().playSound(null, this, SoundEvents.EXPERIENCE_ORB_PICKUP,
                                SoundSource.NEUTRAL, 0.6f, 1.3f);
                    } else {
                        this.level().broadcastEntityEvent(this, (byte) 6);
                    }
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
            if (getHealth() < getMaxHealth()) {
                if (!this.level().isClientSide()) {
                    heal(4.0f);
                    stack.consume(1, player);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide());
            }
        }

        // Ride saddled reindeer (empty hand or non-lead/non-food)
        if (isTamed() && isSaddled() && !isBaby() && !player.isSecondaryUseActive()
                && !stack.is(Items.LEAD) && !isFood(stack) && !isVehicle()) {
            if (!this.level().isClientSide()) {
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }

        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (isSaddled() && getFirstPassenger() instanceof Player driver) {
            return driver;
        }
        return super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        float turnLead = Mth.clamp(Mth.wrapDegrees(player.getYRot() - this.getYRot()) * 2.2f, -22.0f, 22.0f);
        setRot(player.getYRot(), player.getXRot() * 0.35f);
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot() + turnLead;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        float strafe = player.xxa * 0.5f;
        float forward = player.zza <= 0.0f ? player.zza * 0.3f : player.zza;
        return new Vec3(strafe, 0.0, forward);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // Sit on top of the saddle with a clear view over the swaying neck & antlers in first-person
        return new Vec3(0.0, 1.12 * scale, -0.10 * scale).yRot(-this.yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        float base = (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.18f;
        BlockState feet = this.level().getBlockState(this.blockPosition());
        BlockState below = this.level().getBlockState(this.blockPosition().below());
        boolean snowy = feet.is(BlockTags.SNOW) || below.is(BlockTags.SNOW)
                || feet.getBlock() instanceof SnowloggedBlock;
        return snowy ? base * 1.12f : base;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (SledHitch.ignoresDamage(this, source)) {
            return false;
        }
        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide()) {
            SledHitch.afterHurt(this);
        }
        return result;
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (this.entityData.get(SADDLED)) {
            this.spawnAtLocation(Items.SADDLE);
        }
        ItemStack gear = christmassurvival$getPetGear();
        if (!gear.isEmpty()) {
            this.spawnAtLocation(gear);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!isBaby() && hasAntlers() && ModItems.SHED_ANTLER != null && this.random.nextFloat() < 0.65f) {
            this.spawnAtLocation(new ItemStack(ModItems.SHED_ANTLER.get()));
        }
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        WildReindeerEntity calf = ModEntities.REINDEER.get().create(level);
        if (calf != null) {
            int v = this.random.nextBoolean() ? this.getVariant()
                    : (otherParent instanceof WildReindeerEntity r ? r.getVariant() : 0);
            if (this.random.nextFloat() < 0.08f) v = 2;
            calf.setVariant(v);
            calf.setHasAntlers(false);
            if (isTamed()) {
                calf.setTamed(true);
                calf.setOwnerUUID(getOwnerUUID());
            }
        }
        return calf;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        float roll = level.getRandom().nextFloat();
        setVariant(roll < 0.08f ? 2 : (roll < 0.42f ? 1 : 0));
        setHasAntlers(true);
        this.antlerTimer = 1800 + level.getRandom().nextInt(ReindeerRules.ANTLER_SHED_INTERVAL_TICKS);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnData);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Tamed", isTamed());
        if (getOwnerUUID() != null) {
            tag.putUUID("Owner", getOwnerUUID());
        }
        tag.putBoolean("Saddled", this.entityData.get(SADDLED));
        tag.putInt("Variant", getVariant());
        tag.putBoolean("HasAntlers", hasAntlers());
        tag.putInt("AntlerTimer", antlerTimer);
        ItemStack gear = christmassurvival$getPetGear();
        if (!gear.isEmpty()) {
            tag.put("PetGear", gear.save(this.registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTamed(tag.getBoolean("Tamed"));
        if (tag.hasUUID("Owner")) {
            setOwnerUUID(tag.getUUID("Owner"));
        }
        this.entityData.set(SADDLED, tag.getBoolean("Saddled"));
        if (tag.contains("Variant")) setVariant(tag.getInt("Variant"));
        if (tag.contains("HasAntlers")) setHasAntlers(tag.getBoolean("HasAntlers"));
        if (tag.contains("AntlerTimer")) antlerTimer = Math.max(60, tag.getInt("AntlerTimer"));
        if (tag.contains("PetGear")) {
            ItemStack.parse(this.registryAccess(), tag.getCompound("PetGear"))
                    .ifPresent(this::christmassurvival$setPetGear);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HORSE_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.25f;
    }

    public static boolean checkReindeerSpawnRules(EntityType<WildReindeerEntity> type, ServerLevelAccessor level,
                                                  MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.SNOW) || below.is(Blocks.SNOW_BLOCK))
                && level.getRawBrightness(pos, 0) > 8;
    }

    // ==================== GOALS ====================

    private static final class PawSnowForageGoal extends Goal {
        private final WildReindeerEntity reindeer;
        private int timer;
        private int cooldown = 100;

        PawSnowForageGoal(WildReindeerEntity reindeer) {
            this.reindeer = reindeer;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--cooldown > 0 || reindeer.isVehicle() || SledHitch.isHitched(reindeer)) return false;
            if (reindeer.random.nextFloat() >= 0.06f) return false;
            BlockPos pos = reindeer.blockPosition();
            BlockState here = reindeer.level().getBlockState(pos);
            BlockState below = reindeer.level().getBlockState(pos.below());
            return here.is(Blocks.SNOW) || here.getBlock() instanceof SnowloggedBlock
                    || below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.SNOW_BLOCK);
        }

        @Override
        public boolean canContinueToUse() {
            return timer > 0 && !reindeer.isVehicle() && !SledHitch.isHitched(reindeer);
        }

        @Override
        public void start() {
            timer = 36;
            reindeer.setPawTicks(36);
            reindeer.getNavigation().stop();
        }

        @Override
        public void stop() {
            cooldown = 160 + reindeer.random.nextInt(160);
        }

        @Override
        public void tick() {
            timer--;
            if (timer % 10 == 0 && reindeer.level() instanceof ServerLevel sl) {
                BlockPos pos = reindeer.blockPosition();
                BlockState here = sl.getBlockState(pos);
                sl.playSound(null, pos, SoundEvents.SNOW_STEP, SoundSource.NEUTRAL, 0.45f, 0.9f);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW.defaultBlockState()),
                        reindeer.getX(), reindeer.getY() + 0.15, reindeer.getZ(),
                        5, 0.25, 0.08, 0.25, 0.04);
                if (timer == 10 && here.is(Blocks.SNOW)) {
                    int layers = here.getValue(SnowLayerBlock.LAYERS);
                    if (layers > 1) {
                        SnowIcePhysics.setSnowLayers(sl, pos, here, layers - 1);
                    }
                }
            }
        }
    }

    private static final class HerdFollowGoal extends Goal {
        private final WildReindeerEntity reindeer;
        private WildReindeerEntity leader;
        private int recalcTicks;

        HerdFollowGoal(WildReindeerEntity reindeer) {
            this.reindeer = reindeer;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (reindeer.isTamed() || reindeer.isVehicle() || SledHitch.isHitched(reindeer)) return false;
            List<WildReindeerEntity> mates = reindeer.level().getEntitiesOfClass(
                    WildReindeerEntity.class, reindeer.getBoundingBox().inflate(18.0, 5.0, 18.0));
            WildReindeerEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (WildReindeerEntity other : mates) {
                if (other == reindeer || other.isBaby()) continue;
                double d = reindeer.distanceToSqr(other);
                if (d > 36.0 && d < bestDist) {
                    bestDist = d;
                    best = other;
                }
            }
            leader = best;
            return leader != null;
        }

        @Override
        public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && !reindeer.isTamed() && !SledHitch.isHitched(reindeer)
                    && reindeer.distanceToSqr(leader) > 16.0 && reindeer.distanceToSqr(leader) < 324.0;
        }

        @Override
        public void tick() {
            if (--recalcTicks <= 0 && leader != null) {
                recalcTicks = 15;
                reindeer.getNavigation().moveTo(leader, 1.05);
            }
        }
    }
}

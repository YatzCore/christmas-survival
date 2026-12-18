package com.christmassurvival.entity.wildlife;

import com.christmassurvival.block.BirdFeederBlock;
import com.christmassurvival.block.BirdFeederBlockEntity;
import com.christmassurvival.block.SnowloggedBlock;
import com.christmassurvival.karma.DeedType;
import com.christmassurvival.karma.KarmaManager;
import com.christmassurvival.registry.ModEntities;
import com.christmassurvival.registry.ModItems;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Plump winter Bullfinch (Снегирь): perches on frosted branches, snowlogged fences, eaves, and
 * bird feeders; chirps softly in Crisp Winter & After-Blizzard Calm; shelters under canopies in Blizzards.
 */
public class BullfinchEntity extends Animal implements FlyingAnimal {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(BullfinchEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PERCHED =
            SynchedEntityData.defineId(BullfinchEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHELTERED =
            SynchedEntityData.defineId(BullfinchEntity.class, EntityDataSerializers.BOOLEAN);

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    private float flapping = 1.0f;

    public BullfinchEntity(EntityType<? extends BullfinchEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0f);
        this.setPathfindingMalus(PathType.WATER, -1.0f);
        this.setPathfindingMalus(PathType.LEAVES, 0.0f);
        this.setPathfindingMalus(PathType.FENCE, 0.0f);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.FLYING_SPEED, 0.72)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 18.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VARIANT, 0);
        builder.define(PERCHED, false);
        builder.define(SHELTERED, false);
    }

    public int getVariant() {
        return this.entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, variant == 1 ? 1 : 0);
    }

    public boolean isPerched() {
        return this.entityData.get(PERCHED);
    }

    public void setPerched(boolean perched) {
        this.entityData.set(PERCHED, perched);
    }

    public boolean isSheltered() {
        return this.entityData.get(SHELTERED);
    }

    public void setSheltered(boolean sheltered) {
        this.entityData.set(SHELTERED, sheltered);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.1));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.15, WildlifeRules::isBirdFeederFood, false));
        this.goalSelector.addGoal(4, new SeekBlizzardShelterGoal(this));
        this.goalSelector.addGoal(5, new VisitBirdFeederGoal(this));
        this.goalSelector.addGoal(6, new PerchOnWinterBranchGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0f));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        calculateFlapping();
        if (!this.level().isClientSide()) {
            boolean perchedNow = this.onGround() && this.getDeltaMovement().horizontalDistanceSqr() < 0.002;
            if (perchedNow != isPerched()) {
                setPerched(perchedNow);
            }
            if (this.tickCount % 20 == 0) {
                WinterWeatherPhase phase = ChristmasSeason.getServerPhase();
                boolean storm = WildlifeRules.shouldShelter(phase);
                boolean shelteredSpot = isUnderCanopyOrRoof(this.level(), this.blockPosition());
                setSheltered(storm && shelteredSpot);
            }
        }
    }

    private void calculateFlapping() {
        this.oFlap = this.flap;
        this.oFlapSpeed = this.flapSpeed;
        this.flapSpeed += (!this.onGround() && !this.isPassenger() ? 4 : -1) * 0.3f;
        this.flapSpeed = Math.max(0.0f, Math.min(1.0f, this.flapSpeed));
        if (!this.onGround() && this.flapping < 1.0f) {
            this.flapping = 1.0f;
        }
        this.flapping *= 0.9f;
        Vec3 mov = this.getDeltaMovement();
        if (!this.onGround() && !this.isNoGravity() && mov.y < 0.0) {
            this.setDeltaMovement(mov.multiply(1.0, 0.68, 1.0));
        }
        this.flap += this.flapping * 2.0f;
    }

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return WildlifeRules.isBirdFeederFood(stack);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            if (!this.level().isClientSide() && player instanceof ServerPlayer sp
                    && ChristmasSeason.isSnowAndIceActive()) {
                KarmaManager.recordDeed(sp, DeedType.FEED_WINTER_BIRDS);
            }
        }
        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BullfinchEntity child = ModEntities.BULLFINCH.get().create(level);
        if (child != null) {
            child.setVariant(level.random.nextInt(2));
        }
        return child;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnData) {
        this.setVariant(level.getRandom().nextFloat() < 0.55f ? 0 : 1);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnData);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(tag.getInt("Variant"));
        }
    }

    @Override
    public void playAmbientSound() {
        WinterWeatherPhase phase = this.level().isClientSide()
                ? ChristmasSeason.getClientPhase()
                : ChristmasSeason.getServerPhase();
        if (!WildlifeRules.shouldChirp(phase) || isSheltered()) return;
        SoundEvent sound = getAmbientSound();
        if (sound != null) {
            this.playSound(sound, 0.35f, 1.55f + this.random.nextFloat() * 0.25f);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    public static boolean checkBullfinchSpawnRules(EntityType<BullfinchEntity> type, ServerLevelAccessor level,
                                                   MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.LEAVES) || below.is(BlockTags.DIRT) || below.is(BlockTags.SNOW)
                || below.is(BlockTags.LOGS)) && level.getRawBrightness(pos, 0) > 8;
    }

    private static boolean isUnderCanopyOrRoof(Level level, BlockPos pos) {
        for (int dy = 1; dy <= 8; dy++) {
            BlockState up = level.getBlockState(pos.above(dy));
            if (up.is(BlockTags.LEAVES) || up.isFaceSturdy(level, pos.above(dy), Direction.DOWN)) {
                return true;
            }
        }
        return false;
    }

    // ==================== GOALS ====================

    private static final class SeekBlizzardShelterGoal extends Goal {
        private final BullfinchEntity bird;
        private BlockPos target;
        private int repathTimer;

        SeekBlizzardShelterGoal(BullfinchEntity bird) {
            this.bird = bird;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!WildlifeRules.shouldShelter(ChristmasSeason.getServerPhase())) return false;
            if (isUnderCanopyOrRoof(bird.level(), bird.blockPosition())) return false;
            target = findShelterSpot();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null
                    && WildlifeRules.shouldShelter(ChristmasSeason.getServerPhase())
                    && !isUnderCanopyOrRoof(bird.level(), bird.blockPosition())
                    && !bird.getNavigation().isDone();
        }

        @Override
        public void start() {
            repathTimer = 0;
            if (target != null) {
                bird.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 0.1, target.getZ() + 0.5, 1.25);
            }
        }

        @Override
        public void tick() {
            if (--repathTimer <= 0 && target != null) {
                repathTimer = 20;
                bird.getNavigation().moveTo(target.getX() + 0.5, target.getY() + 0.1, target.getZ() + 0.5, 1.25);
            }
        }

        @Nullable
        private BlockPos findShelterSpot() {
            Level level = bird.level();
            BlockPos origin = bird.blockPosition();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int tries = 0; tries < 24; tries++) {
                int x = origin.getX() + bird.random.nextInt(15) - 7;
                int y = origin.getY() + bird.random.nextInt(7) - 3;
                int z = origin.getZ() + bird.random.nextInt(15) - 7;
                cursor.set(x, y, z);
                if (!level.getBlockState(cursor).isAir()) continue;
                BlockState below = level.getBlockState(cursor.below());
                if ((below.isFaceSturdy(level, cursor.below(), Direction.UP) || below.is(BlockTags.LEAVES) || below.is(BlockTags.FENCES))
                        && isUnderCanopyOrRoof(level, cursor)) {
                    return cursor.immutable();
                }
            }
            return null;
        }
    }

    private static final class VisitBirdFeederGoal extends Goal {
        private final BullfinchEntity bird;
        private BlockPos feederPos;
        private Vec3 perchTarget;
        private int peckTicks;
        private int cooldown;
        private int searchCooldown;

        VisitBirdFeederGoal(BullfinchEntity bird) {
            this.bird = bird;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (searchCooldown > 0) {
                searchCooldown--;
                return false;
            }
            if (WildlifeRules.shouldShelter(ChristmasSeason.getServerPhase())) return false;
            searchCooldown = 25;
            feederPos = findStockedFeeder();
            if (feederPos != null) {
                perchTarget = computePerchTarget(feederPos);
            }
            return feederPos != null && perchTarget != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (feederPos == null || perchTarget == null || WildlifeRules.shouldShelter(ChristmasSeason.getServerPhase())) return false;
            BlockState st = bird.level().getBlockState(feederPos);
            return st.getBlock() instanceof BirdFeederBlock && st.getValue(BirdFeederBlock.FEED_LEVEL) > 0 && peckTicks < 75;
        }

        @Override
        public void start() {
            peckTicks = 0;
            moveToFeeder();
        }

        @Override
        public void stop() {
            feederPos = null;
            perchTarget = null;
            bird.setNoGravity(false);
            cooldown = 140 + bird.random.nextInt(140);
        }

        @Override
        public void tick() {
            if (feederPos == null || perchTarget == null) return;
            BlockState feederState = bird.level().getBlockState(feederPos);
            if (!(feederState.getBlock() instanceof BirdFeederBlock)) {
                feederPos = null;
                return;
            }
            boolean hanging = feederState.getValue(BirdFeederBlock.HANGING);
            Vec3 trayCenter = Vec3.atCenterOf(feederPos).add(0.0, hanging ? -0.15 : 0.05, 0.0);
            bird.getLookControl().setLookAt(trayCenter.x, trayCenter.y, trayCenter.z);

            double distSq = bird.position().distanceToSqr(perchTarget);
            if (distSq > 0.45) {
                // Within 3.5 blocks switch to direct MoveControl so partial feeder boxes don't trip PathFinder
                if (distSq < 12.25) {
                    bird.setNoGravity(true);
                    bird.getMoveControl().setWantedPosition(perchTarget.x, perchTarget.y, perchTarget.z, 1.2);
                } else if (bird.tickCount % 12 == 0) {
                    moveToFeeder();
                }
                return;
            }

            // Hover / perch steadily at the feeder tray edge while nibbling
            bird.getNavigation().stop();
            bird.setNoGravity(true);
            Vec3 hold = perchTarget.subtract(bird.position());
            bird.setDeltaMovement(hold.x * 0.25, hold.y * 0.25, hold.z * 0.25);

            peckTicks++;
            if (peckTicks % 24 == 0 && bird.level() instanceof ServerLevel sl) {
                if (BirdFeederBlockEntity.nibble(sl, feederPos)) {
                    sl.playSound(null, feederPos, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.45f, 1.5f);
                    sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,
                                    new ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS)),
                            trayCenter.x, trayCenter.y + 0.15, trayCenter.z, 5, 0.14, 0.1, 0.14, 0.03);
                    if (ModItems.FESTIVE_FEATHER != null && bird.random.nextFloat() < 0.22f) {
                        bird.spawnAtLocation(new ItemStack(ModItems.FESTIVE_FEATHER.get()), 0.2f);
                    }
                }
            }
        }

        private void moveToFeeder() {
            if (perchTarget != null) {
                bird.setNoGravity(true);
                bird.getNavigation().moveTo(perchTarget.x, perchTarget.y, perchTarget.z, 1.25);
            }
        }

        @Nullable
        private Vec3 computePerchTarget(BlockPos pos) {
            Level level = bird.level();
            BlockState st = level.getBlockState(pos);
            boolean hanging = st.getBlock() instanceof BirdFeederBlock && st.getValue(BirdFeederBlock.HANGING);
            double trayY = pos.getY() + (hanging ? 0.12 : 0.24);
            Direction[] dirs = {st.hasProperty(BirdFeederBlock.FACING) ? st.getValue(BirdFeederBlock.FACING) : Direction.NORTH,
                    Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
            for (Direction d : dirs) {
                BlockPos side = pos.relative(d);
                if (level.getBlockState(side).isAir()) {
                    // Hover/perch right at the open side rim of the feeder tray
                    return new Vec3(pos.getX() + 0.5 + d.getStepX() * 0.42, trayY, pos.getZ() + 0.5 + d.getStepZ() * 0.42);
                }
            }
            if (level.getBlockState(pos.above()).isAir()) {
                return new Vec3(pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5);
            }
            return null;
        }

        @Nullable
        private BlockPos findStockedFeeder() {
            Level level = bird.level();
            BlockPos origin = bird.blockPosition();
            BlockPos best = null;
            double bestDistSq = Double.MAX_VALUE;
            int r = 14;
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dy = -6; dy <= 8; dy++) {
                        cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                        BlockState st = level.getBlockState(cursor);
                        if (st.getBlock() instanceof BirdFeederBlock && st.getValue(BirdFeederBlock.FEED_LEVEL) > 0) {
                            double d2 = cursor.distSqr(origin);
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
    }

    private static final class PerchOnWinterBranchGoal extends Goal {
        private final BullfinchEntity bird;
        private BlockPos perchPos;
        private int restTicks;
        private int cooldown;

        PerchOnWinterBranchGoal(BullfinchEntity bird) {
            this.bird = bird;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--cooldown > 0 || WildlifeRules.shouldShelter(ChristmasSeason.getServerPhase())) return false;
            if (bird.random.nextFloat() >= 0.25f) return false;
            perchPos = findPerch();
            return perchPos != null;
        }

        @Override
        public boolean canContinueToUse() {
            return perchPos != null && restTicks < 100 && !WildlifeRules.shouldShelter(ChristmasSeason.getServerPhase());
        }

        @Override
        public void start() {
            restTicks = 0;
            if (perchPos != null) {
                bird.getNavigation().moveTo(perchPos.getX() + 0.5, perchPos.getY() + 0.05, perchPos.getZ() + 0.5, 1.05);
            }
        }

        @Override
        public void stop() {
            perchPos = null;
            cooldown = 80 + bird.random.nextInt(100);
        }

        @Override
        public void tick() {
            if (perchPos != null && bird.distanceToSqr(perchPos.getX() + 0.5, perchPos.getY(), perchPos.getZ() + 0.5) < 1.6) {
                restTicks++;
            }
        }

        @Nullable
        private BlockPos findPerch() {
            Level level = bird.level();
            BlockPos origin = bird.blockPosition();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (int tries = 0; tries < 20; tries++) {
                int x = origin.getX() + bird.random.nextInt(13) - 6;
                int y = origin.getY() + bird.random.nextInt(9) - 2;
                int z = origin.getZ() + bird.random.nextInt(13) - 6;
                cursor.set(x, y, z);
                if (!level.getBlockState(cursor).isAir()) continue;
                BlockState below = level.getBlockState(cursor.below());
                if (below.is(BlockTags.LEAVES) || below.is(BlockTags.FENCES)
                        || below.getBlock() instanceof SnowloggedBlock
                        || below.isFaceSturdy(level, cursor.below(), Direction.UP)) {
                    return cursor.immutable();
                }
            }
            return null;
        }
    }
}
